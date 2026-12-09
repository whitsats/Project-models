#!/usr/bin/env python3
"""按 M5 §5 / M7 §2.4 的讲义条件，用 SQLite 内存库做样例核对。

这是“讲义推演可复现”的检查，不是生产 MySQL 实测：
  A. 任务租约：只有 FAILED 或租约已过期的 CLAIMED / RUNNING 能被接手，
     DONE 永久排除；重复领取与旧租约版本回写都必须失败。
  B. 归档切换：暂存副本 → 条件删除 → 归档生效同事务；删 0 行作废副本；
     生效失败整体回滚；查询按订单只出现一次。

运行：python 00-roadmap/scripts/check_task_lease.py
全部通过退出 0。
"""

import sqlite3
import sys

NOW = "2026-12-09T12:00:00"
results = []


def check(name, got, want):
    ok = got == want
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name:24s} got={got!r} want={want!r}")


# ---------------------------------------------------------------- A. 租约
CLAIM_SQL = """
UPDATE task
   SET status = 'CLAIMED', lease_until = ?, lease_version = lease_version + 1
 WHERE task_key = ?
   AND (status = 'FAILED'
        OR (status IN ('CLAIMED', 'RUNNING') AND lease_until <= ?))
"""


def make_db():
    conn = sqlite3.connect(":memory:")
    conn.execute("CREATE TABLE task (task_key TEXT PRIMARY KEY, status TEXT, "
                 "lease_until TEXT, lease_version INT, result TEXT)")
    return conn


def seed(conn, key, status, lease_until, version=1):
    conn.execute("INSERT OR REPLACE INTO task VALUES (?,?,?,?,NULL)",
                 (key, status, lease_until, version))


def try_claim(conn, key, until="2026-12-09T12:01:00"):
    cur = conn.execute(CLAIM_SQL, (until, key, NOW))
    return cur.rowcount


conn = make_db()
seed(conn, "fresh-claimed", "CLAIMED", "2026-12-09T12:05:00")
check("claim.fresh_claimed", try_claim(conn, "fresh-claimed"), 0)

seed(conn, "expired-claimed", "CLAIMED", "2026-12-09T11:55:00")
check("claim.expired_claimed", try_claim(conn, "expired-claimed"), 1)

seed(conn, "fresh-running", "RUNNING", "2026-12-09T12:05:00")
check("claim.fresh_running", try_claim(conn, "fresh-running"), 0)

seed(conn, "expired-running", "RUNNING", "2026-12-09T11:55:00")
check("claim.expired_running", try_claim(conn, "expired-running"), 1)

seed(conn, "done-old", "DONE", "2026-01-01T00:00:00")
check("claim.done_never", try_claim(conn, "done-old"), 0)

seed(conn, "failed", "FAILED", "2026-12-09T12:05:00")
check("claim.failed", try_claim(conn, "failed"), 1)

# 同一租约被重复领取：第一次成功，第二次必须抢不到
seed(conn, "dup", "FAILED", "2026-12-09T11:00:00")
first = try_claim(conn, "dup")
second = try_claim(conn, "dup")
check("claim.duplicate", (first, second), (1, 0))

# 旧租约版本回写结果：必须被拒；当前版本可写
cur = conn.execute("UPDATE task SET result = 'stale' WHERE task_key = ? AND lease_version = ?",
                   ("dup", 1))
check("publish.old_version", cur.rowcount, 0)
ver = conn.execute("SELECT lease_version FROM task WHERE task_key='dup'").fetchone()[0]
cur = conn.execute("UPDATE task SET result = 'new' WHERE task_key = ? AND lease_version = ?",
                   ("dup", ver))
check("publish.current_version", cur.rowcount, 1)
conn.close()

# ---------------------------------------------------------------- B. 归档
conn = sqlite3.connect(":memory:")
conn.isolation_level = None
conn.execute("CREATE TABLE orders (id INT PRIMARY KEY, version INT, amount INT, status TEXT)")
conn.execute("CREATE TABLE archive_staging (id INT PRIMARY KEY, version INT, amount INT)")
conn.execute("CREATE TABLE archive (id INT PRIMARY KEY, version INT, amount INT, active INT)")

for oid, ver, amt in [(1, 1, 100), (2, 1, 200), (3, 1, 300)]:
    conn.execute("INSERT INTO orders VALUES (?,?,?,'DONE')", (oid, ver, amt))
# 复制到暂存，记下 version 快照
conn.execute("INSERT INTO archive_staging SELECT id, version, amount FROM orders")

# 复制之后、切换之前，售后把 #2 改了（version 变成 2）
conn.execute("UPDATE orders SET version = 2, amount = 250 WHERE id = 2")

migrated, skipped, failed = 0, 0, 0
for oid in [1, 2, 3]:
    snap = conn.execute("SELECT version, amount FROM archive_staging WHERE id = ?",
                        (oid,)).fetchone()
    conn.execute("BEGIN")
    cur = conn.execute("DELETE FROM orders WHERE id = ? AND version = ?", (oid, snap[0]))
    if cur.rowcount == 1:
        conn.execute("INSERT INTO archive VALUES (?,?,?,1)", (oid, snap[0], snap[1]))
        conn.execute("DELETE FROM archive_staging WHERE id = ?", (oid,))
        conn.execute("COMMIT")
        migrated += 1
    else:
        conn.execute("DELETE FROM archive_staging WHERE id = ?", (oid,))
        conn.execute("COMMIT")
        skipped += 1

check("archive.migrated", migrated, 2)
check("archive.skipped", skipped, 1)
check("archive.hot_keeps_new", conn.execute(
    "SELECT version, amount FROM orders WHERE id = 2").fetchone(), (2, 250))
check("archive.staging_empty", conn.execute(
    "SELECT COUNT(*) FROM archive_staging").fetchone()[0], 0)

# 归档生效失败：暂存 #4，但归档里已有同 id 的记录 → 插入冲突 → 整笔回滚
conn.execute("INSERT INTO orders VALUES (4, 1, 400, 'DONE')")
conn.execute("INSERT INTO archive_staging VALUES (4, 1, 400)")
conn.execute("INSERT INTO archive VALUES (4, 9, 999, 0)")
conn.execute("BEGIN")
try:
    conn.execute("DELETE FROM orders WHERE id = 4 AND version = 1")
    conn.execute("INSERT INTO archive VALUES (4, 1, 400, 1)")  # 主键冲突
    conn.execute("COMMIT")
    failed += 0
except sqlite3.IntegrityError:
    conn.execute("ROLLBACK")
    failed += 1
check("archive.activation_rollback", (failed, conn.execute(
    "SELECT COUNT(*) FROM orders WHERE id = 4").fetchone()[0],
    conn.execute("SELECT COUNT(*) FROM archive WHERE id = 4 AND active = 1").fetchone()[0]),
    (1, 1, 0))

# 验收：候选数 = 成功 + 跳过 + 失败；按订单查询（热表优先，再查生效归档）每单一次
check("archive.candidates", 4, migrated + skipped + failed)


def find(oid):
    hot = conn.execute("SELECT version FROM orders WHERE id = ?", (oid,)).fetchone()
    if hot:
        return ("hot", hot[0])
    arc = conn.execute("SELECT version FROM archive WHERE id = ? AND active = 1",
                       (oid,)).fetchone()
    return ("archive", arc[0]) if arc else (None, None)


rows = [find(oid) for oid in (1, 2, 3, 4, 5)]
check("archive.one_row_per_order", [r for r in rows if r[0] is not None],
      [("archive", 1), ("hot", 2), ("archive", 1), ("hot", 1)])
conn.close()

passed = sum(1 for r in results if r)
print(f"SUMMARY passed={passed}/{len(results)}")
sys.exit(0 if passed == len(results) else 1)
