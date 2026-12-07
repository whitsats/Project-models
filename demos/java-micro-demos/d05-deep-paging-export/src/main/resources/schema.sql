-- 非破坏性建表（不使用 DROP TABLE）
-- 报表/日志大表：主键 id 自增，created_at 与 action 各建索引，用来对比「走索引」与「索引失效」
CREATE TABLE IF NOT EXISTS log_record (
  id         BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT      NOT NULL,
  action     VARCHAR(24) NOT NULL,
  amount     INT         NOT NULL,
  created_at TIMESTAMP   NOT NULL,
  INDEX idx_log_created (created_at),
  INDEX idx_log_action (action)
);
