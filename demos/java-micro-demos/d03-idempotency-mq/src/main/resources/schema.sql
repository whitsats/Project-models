-- 非破坏性建表（不使用 DROP TABLE），切外接 MySQL 时不会误删已有表
-- 订单表：idem_key 上建唯一索引 = 幂等的「物理闸门」，不是靠 if 判断
CREATE TABLE IF NOT EXISTS biz_order (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_no   VARCHAR(32) NOT NULL,
  amount     INT         NOT NULL,
  status     VARCHAR(16) NOT NULL,   -- CREATED / PAID / HELD
  idem_key   VARCHAR(64) NOT NULL,
  source     VARCHAR(8)  NOT NULL,   -- SEED 种子账单 / DEMO 课堂新建 / RECON 对账补单
  created_at TIMESTAMP   NOT NULL,
  CONSTRAINT uk_order_no UNIQUE (order_no),
  CONSTRAINT uk_order_idem UNIQUE (idem_key)
);

-- 支付回调去重表：渠道可能把同一条回调推 3 次，靠它只记账一次
CREATE TABLE IF NOT EXISTS pay_callback (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_no   VARCHAR(32) NOT NULL,
  idem_key   VARCHAR(64) NOT NULL,
  created_at TIMESTAMP   NOT NULL,
  CONSTRAINT uk_callback_idem UNIQUE (idem_key)
);

-- MQ 消费去重表：msg_id 唯一；apply_count 永远只 +1 次，recv_count 记录真实重投次数
CREATE TABLE IF NOT EXISTS consume_log (
  id          BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  msg_id      VARCHAR(64) NOT NULL,
  recv_count  INT         NOT NULL DEFAULT 1,
  apply_count INT         NOT NULL DEFAULT 1,
  last_at     TIMESTAMP   NOT NULL,
  CONSTRAINT uk_msg_id UNIQUE (msg_id)
);

-- 异步任务表：status 是状态机字段，重复提交靠 idem_key 唯一索引挡住
CREATE TABLE IF NOT EXISTS async_task (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  task_no    VARCHAR(32) NOT NULL,
  status     VARCHAR(16) NOT NULL,   -- CREATED / RUNNING / DONE
  progress   INT         NOT NULL DEFAULT 0,
  idem_key   VARCHAR(64) NOT NULL,
  updated_at TIMESTAMP   NOT NULL,
  CONSTRAINT uk_task_no UNIQUE (task_no),
  CONSTRAINT uk_task_idem UNIQUE (idem_key)
);

-- 渠道账单（T+1 对账的「对方账本」）
CREATE TABLE IF NOT EXISTS channel_bill (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  order_no   VARCHAR(32) NOT NULL,
  amount     INT         NOT NULL,
  status     VARCHAR(16) NOT NULL,   -- PAID / REFUND
  bill_date  VARCHAR(10) NOT NULL,
  CONSTRAINT uk_bill_order UNIQUE (order_no)
);

-- 差异处理痕迹：处理过的单不再进差异列表，形成「对账 → 处理 → 闭环」
CREATE TABLE IF NOT EXISTS recon_handle (
  order_no   VARCHAR(32) NOT NULL PRIMARY KEY,
  action     VARCHAR(32) NOT NULL,
  handled_at TIMESTAMP   NOT NULL
);

-- 演示用事件时间线（只增不改）
CREATE TABLE IF NOT EXISTS event_log (
  id     BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  at     TIMESTAMP    NOT NULL,
  kind   VARCHAR(24)  NOT NULL,   -- ORDER / PAY / MQ / TASK / RECON
  result VARCHAR(24)  NOT NULL,   -- APPLIED / DUPLICATE / OK / ...
  detail VARCHAR(200) NOT NULL
);
