#!/usr/bin/env bash
# =============================================================================
# M15 §5.2 最小复现脚本：误删后「备份恢复 + 停在误删事务之前 + 补放合法事务」
#
# 场景（订单三表中的两张）：
#   order_main     订单主表
#   payment_record 支付流水表
#
#   时间线： 备份点 --T1 合法下单(3)--> 误删订单2 --T3 合法下单(4)--> 停写
#
# 需要两个 MySQL 实例：
#   源库  demos-mysql         （demos/infra 的 compose 实例，binlog=ON）
#   新实例 demos-mysql-restore（第二个实例，--skip-log-bin，只做恢复）
#
# 准备：
#   cd demos/infra && docker compose up -d mysql
#   docker run -d --name demos-mysql-restore -e MYSQL_ROOT_PASSWORD=demo123456 \
#     mysql:8.4 --skip-log-bin
#   # mysqlbinlog 不在 mysql:8.4 镜像里，用本机 MySQL 自带的
#   export MYSQLBINLOG="/c/Program Files/MySQL/MySQL Server 9.2/bin/mysqlbinlog.exe"
#
# 运行：
#   bash demos/infra/scripts/replay_restore_check.sh
#
# 只动本脚本自建的 replay_demo / replay_naive 两个库，结束即删。
# =============================================================================
set -uo pipefail

SRC=${SRC:-demos-mysql}
DST=${DST:-demos-mysql-restore}
PW=${MYSQL_ROOT_PASSWORD:-demo123456}
DB=replay_demo
NAIVE=replay_naive

if [ -z "${MYSQLBINLOG:-}" ]; then
  if command -v mysqlbinlog >/dev/null 2>&1; then
    MYSQLBINLOG=$(command -v mysqlbinlog)
  else
    for c in /c/Program\ Files/MySQL/MySQL\ Server\ */bin/mysqlbinlog.exe; do
      [ -x "$c" ] && MYSQLBINLOG="$c" && break
    done
  fi
fi
if [ -z "${MYSQLBINLOG:-}" ] || [ ! -x "$MYSQLBINLOG" ]; then
  echo "FATAL: mysqlbinlog not found. Set MYSQLBINLOG=/path/to/mysqlbinlog" >&2
  exit 2
fi

TMP=$(mktemp -d)
PASS=0
FAIL=0

src() { docker exec -e MYSQL_PWD="$PW" -i "$SRC" mysql -uroot -N -B -e "$1"; }
dst() { docker exec -e MYSQL_PWD="$PW" -i "$DST" mysql -uroot -N -B -e "$1"; }
ok()  { PASS=$((PASS + 1)); echo "PASS  $1"; }
bad() { FAIL=$((FAIL + 1)); echo "FAIL  $1  expected=[$2] actual=[$3]"; }
eq()  { if [ "$2" = "$3" ]; then ok "$1"; else bad "$1" "$2" "$3"; fi; }

cleanup() {
  dst "DROP DATABASE IF EXISTS $DB; DROP DATABASE IF EXISTS $NAIVE;" >/dev/null 2>&1
  src "DROP DATABASE IF EXISTS $DB;" >/dev/null 2>&1
  rm -rf "$TMP"
}
trap cleanup EXIT

echo "== 0. 两个实例就绪 =="
docker inspect -f '{{.State.Running}}' "$SRC" >/dev/null 2>&1 \
  || { echo "FATAL: container $SRC not running" >&2; exit 2; }
docker inspect -f '{{.State.Running}}' "$DST" >/dev/null 2>&1 \
  || { echo "FATAL: container $DST not running" >&2; exit 2; }
SRC_UUID=$(src "SELECT @@server_uuid;")
DST_UUID=$(dst "SELECT @@server_uuid;")
[ "$SRC_UUID" != "$DST_UUID" ] && ok "两个实例确实不同（server_uuid 不同）" \
  || bad "两个实例 server_uuid 应不同" "different" "$DST_UUID"
eq "源库 binlog 已开启" "1" "$(src "SELECT @@log_bin;")"
eq "新实例 binlog 关闭（只做恢复）" "0" "$(dst "SELECT @@log_bin;")"

echo "== 1. 建表 + 种子数据（订单 1、2）=="
src "SET SESSION binlog_format='STATEMENT';
DROP DATABASE IF EXISTS $DB;
CREATE DATABASE $DB;
CREATE TABLE $DB.order_main (
  id BIGINT PRIMARY KEY,
  order_no VARCHAR(32) NOT NULL UNIQUE,
  amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(16) NOT NULL
);
CREATE TABLE $DB.payment_record (
  id BIGINT PRIMARY KEY,
  order_no VARCHAR(32) NOT NULL,
  amount DECIMAL(10,2) NOT NULL
);
INSERT INTO $DB.order_main VALUES (1,'ORD-1',10.00,'PAID'),(2,'ORD-2',20.00,'PAID');
INSERT INTO $DB.payment_record VALUES (101,'ORD-1',10.00),(102,'ORD-2',20.00);" >/dev/null
eq "种子：订单行数" "2" "$(src "SELECT COUNT(*) FROM $DB.order_main;")"

echo "== 2. 记下备份点（FLUSH BINARY LOGS + SHOW BINARY LOG STATUS）=="
# MySQL 8.4 已移除 SHOW MASTER STATUS，必须用 SHOW BINARY LOG STATUS。
BK_LINE=$(src "FLUSH BINARY LOGS; SHOW BINARY LOG STATUS;" | tail -1)
BK_FILE=$(echo "$BK_LINE" | cut -f1)
BK_POS=$(echo "$BK_LINE" | cut -f2)
echo "     备份点：$BK_FILE:$BK_POS"
[ -n "$BK_FILE" ] && [ -n "$BK_POS" ] && ok "备份点已记录（$BK_FILE:$BK_POS）" \
  || bad "备份点应可读到 file:pos" "file:pos" "$BK_LINE"
docker exec -e MYSQL_PWD="$PW" "$SRC" \
  mysqldump -uroot --single-transaction --no-tablespaces --skip-add-locks \
  --set-gtid-purged=OFF "$DB" > "$TMP/backup.sql" 2>"$TMP/dump.err"
grep -q "CREATE TABLE" "$TMP/backup.sql" && ok "备份文件含表结构（$(wc -l < "$TMP/backup.sql") 行）" \
  || bad "备份文件应含 CREATE TABLE" "has CREATE TABLE" "$(cat "$TMP/dump.err")"

echo "== 3. 误删之前的合法事务 T1（订单 3 + 支付 103，同一事务）=="
src "SET SESSION binlog_format='STATEMENT';
START TRANSACTION;
INSERT INTO $DB.order_main VALUES (3,'ORD-3',30.00,'PAID');
INSERT INTO $DB.payment_record VALUES (103,'ORD-3',30.00);
COMMIT;" >/dev/null
eq "T1 后源库订单" "1,2,3" "$(src "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")"
# T1 落在备份点所在的 binlog 文件里；再 FLUSH 一次，让误删事务从新文件开始。
src "FLUSH BINARY LOGS;" >/dev/null

echo "== 4. 误删事务 T2（删订单 2 + 支付 102）=="
src "SET SESSION binlog_format='STATEMENT';
START TRANSACTION;
DELETE FROM $DB.payment_record WHERE order_no='ORD-2';
DELETE FROM $DB.order_main WHERE id=2;
COMMIT;" >/dev/null
DEL_FILE=$(src "SHOW BINARY LOG STATUS;" | tail -1 | cut -f1)
src "FLUSH BINARY LOGS;" >/dev/null
eq "误删后源库订单" "1,3" "$(src "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")"
eq "误删后源库订单金额（分）" "4000" "$(src "SELECT CAST(SUM(amount)*100 AS UNSIGNED) FROM $DB.order_main;")"

echo "== 5. 误删之后的合法事务 T3（订单 4 + 支付 104）=="
src "SET SESSION binlog_format='STATEMENT';
START TRANSACTION;
INSERT INTO $DB.order_main VALUES (4,'ORD-4',40.00,'PAID');
INSERT INTO $DB.payment_record VALUES (104,'ORD-4',40.00);
COMMIT;" >/dev/null
POST_FILE=$(src "SHOW BINARY LOG STATUS;" | tail -1 | cut -f1)
src "FLUSH BINARY LOGS;" >/dev/null
SRC_IDS=$(src "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")
SRC_SUM_CENTS=$(src "SELECT CAST(SUM(amount)*100 AS UNSIGNED) FROM $DB.order_main;")
eq "停写后源库订单（订单 2 已丢）" "1,3,4" "$SRC_IDS"
eq "停写后源库金额（分）" "8000" "$SRC_SUM_CENTS"
echo "     三个 binlog 文件：$BK_FILE(备份点+T1) / 误删→$DEL_FILE / 补放→$POST_FILE"

echo "== 6. 把 binlog 拷出来，定位误删事务的 # at =="
for f in "$BK_FILE" "$DEL_FILE" "$POST_FILE"; do
  docker cp "$SRC:/var/lib/mysql/$f" "$TMP/$f" >/dev/null
done
"$MYSQLBINLOG" --no-defaults "$TMP/$DEL_FILE" > "$TMP/$DEL_FILE.txt" 2>/dev/null
# 取 DELETE 事件位置，和它所在事务的 BEGIN 位置。
read -r DEL_AT TXN_AT <<<"$("$MYSQLBINLOG" --no-defaults "$TMP/$DEL_FILE" 2>/dev/null | awk '
  /^# at / { p = $3 }
  /^BEGIN$/ { tx = p }
  /^DELETE FROM / { print p, tx; exit }
')"
eq "误删事务里有 2 条 DELETE" "2" "$(grep -c '^DELETE FROM ' "$TMP/$DEL_FILE.txt")"
[ -n "${DEL_AT:-}" ] && ok "误删 DELETE 事件位置 # at $DEL_AT（事务起点 # at $TXN_AT）" \
  || bad "应能从 binlog 找到 DELETE 的 # at" "position" "$(head -3 "$TMP/$DEL_FILE.txt")"

# 把「备份 + 回放到 T1 结束」做两遍：先演错的做法，再重做对的做法。
restore_to_backup() {
  dst "DROP DATABASE IF EXISTS $DB; CREATE DATABASE $DB;" >/dev/null
  docker exec -e MYSQL_PWD="$PW" -i "$DST" mysql -uroot "$DB" < "$TMP/backup.sql" 2>"$TMP/restore.err"
  local rc=$?
  "$MYSQLBINLOG" --no-defaults --skip-gtids "$TMP/$BK_FILE" 2>/dev/null \
    | docker exec -e MYSQL_PWD="$PW" -i "$DST" mysql -uroot "$DB" 2>"$TMP/replay1.err"
  local rc2=$?
  [ "$rc" -eq 0 ] && [ "$rc2" -eq 0 ]
}

echo "== 7. 新实例恢复：备份 + 回放停在该事务起点 =="
restore_to_backup && ok "备份导入 + 回放 [备份点, T1 结束] 退出码 0" \
  || bad "备份导入/回放退出码应为 0" "0" "$(cat "$TMP/restore.err" "$TMP/replay1.err" 2>/dev/null | head -3)"
eq "回放后新实例订单（订单 2 还在）" "1,2,3" "$(dst "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")"
eq "回放后新实例订单 4 尚未补（停在误删之前）" "0" "$(dst "SELECT COUNT(*) FROM $DB.order_main WHERE id=4;")"
eq "回放后新实例支付 104 尚未补" "0" "$(dst "SELECT COUNT(*) FROM $DB.payment_record WHERE id=104;")"

echo "== 8. 反例：不定位位置、把整个误删文件也回放进去 =="
"$MYSQLBINLOG" --no-defaults --skip-gtids "$TMP/$DEL_FILE" 2>/dev/null \
  | docker exec -e MYSQL_PWD="$PW" -i "$DST" mysql -uroot "$DB" 2>"$TMP/naive.err"
eq "不定位直接回放后订单 2 又被删掉" "1,3" \
  "$(dst "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")"

# 反例作废：重做正确的恢复，再补放 T3。
restore_to_backup && ok "重做恢复：回到 T1 结束状态" \
  || bad "重做恢复应成功" "0" "$(cat "$TMP/replay1.err" 2>/dev/null | head -3)"
eq "重做恢复后订单（订单 2 仍在）" "1,2,3" \
  "$(dst "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")"

echo "== 9. 补放误删之后的合法事务 T3 =="
"$MYSQLBINLOG" --no-defaults --skip-gtids "$TMP/$POST_FILE" 2>/dev/null \
  | docker exec -e MYSQL_PWD="$PW" -i "$DST" mysql -uroot "$DB" 2>"$TMP/replay2.err"
REPLAY2_RC=$?
eq "补放 T3 退出码" "0" "$REPLAY2_RC"
DST_IDS=$(dst "SELECT GROUP_CONCAT(id ORDER BY id) FROM $DB.order_main;")
DST_SUM_CENTS=$(dst "SELECT CAST(SUM(amount)*100 AS UNSIGNED) FROM $DB.order_main;")
DST_PAY=$(dst "SELECT COUNT(*) FROM $DB.payment_record;")
eq "补放后新实例订单（误删行找回）" "1,2,3,4" "$DST_IDS"
eq "补放后新实例金额（分）" "10000" "$DST_SUM_CENTS"
eq "补放后新实例支付流水行数" "4" "$DST_PAY"

echo "== 10. 对账：新实例 = 源库 + 误删前的 1 行 =="
SRC_CNT=$(echo "$SRC_IDS" | tr ',' '\n' | wc -l | tr -d ' ')
DST_CNT=$(echo "$DST_IDS" | tr ',' '\n' | wc -l | tr -d ' ')
eq "订单行数对账（新实例 = 源库 + 1）" "$((SRC_CNT + 1))" "$DST_CNT"
eq "金额对账（分，10000 = 8000 + 2000）" "$((SRC_SUM_CENTS + 2000))" "$DST_SUM_CENTS"
eq "订单与支付逐单核对（金额不一致/缺流水 0 行）" "0" \
  "$(dst "SELECT COUNT(*) FROM $DB.order_main o LEFT JOIN $DB.payment_record p
          ON p.order_no=o.order_no WHERE p.id IS NULL OR p.amount<>o.amount;")"
eq "支付流水无孤立行" "0" \
  "$(dst "SELECT COUNT(*) FROM $DB.payment_record p LEFT JOIN $DB.order_main o
          ON o.order_no=p.order_no WHERE o.id IS NULL;")"

echo
echo "SUMMARY passed=$PASS failed=$FAIL"
[ "$FAIL" -eq 0 ] || exit 1
