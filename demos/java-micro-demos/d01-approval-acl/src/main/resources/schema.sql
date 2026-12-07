-- 演示用最小三表（H2 MySQL 兼容模式与 demos/infra 的真 MySQL 均可直接执行）
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS app_user;

-- 账号表：role 决定「能做什么动作」，dept_id 决定「能看哪些行」——两件事别混成一个字段
CREATE TABLE app_user (
  id      BIGINT      NOT NULL PRIMARY KEY,
  name    VARCHAR(32) NOT NULL,
  role    VARCHAR(16) NOT NULL,   -- EMPLOYEE / MANAGER / FINANCE
  dept_id BIGINT      NOT NULL
);

-- 业务表：status 是状态机字段，version 用于「旧状态写进 WHERE」的条件更新兜底
CREATE TABLE ticket (
  id       BIGINT      NOT NULL PRIMARY KEY,
  code     VARCHAR(32) NOT NULL,
  title    VARCHAR(64) NOT NULL,
  owner_id BIGINT      NOT NULL,  -- 提交人：普通员工的行级口径
  dept_id  BIGINT      NOT NULL,  -- 归属部门：主管的行级口径
  amount   INT         NOT NULL,
  status   VARCHAR(16) NOT NULL,  -- PENDING / APPROVED / REJECTED
  version  INT         NOT NULL DEFAULT 0
);

-- 审计表：只增不改（append-only），denied 的越权尝试同样要落一条
CREATE TABLE audit_log (
  id         BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
  trace_id   VARCHAR(32)  NOT NULL,  -- 和后台日志同一个号，用于「报错截图 → 日志」对号入座
  user_id    BIGINT       NOT NULL,
  user_name  VARCHAR(32)  NOT NULL,
  action     VARCHAR(32)  NOT NULL,  -- APPROVE / REJECT / RESET
  target_id  BIGINT       NOT NULL,  -- 单据 id
  result     VARCHAR(16)  NOT NULL,  -- SUCCESS / DENIED
  detail     VARCHAR(255) NOT NULL,
  created_at TIMESTAMP    NOT NULL
);
