-- 演示用最小库存表（H2 MySQL 兼容模式 / demos/infra 的 MySQL 均可执行）
DROP TABLE IF EXISTS stock;

CREATE TABLE stock (
  id      BIGINT      NOT NULL PRIMARY KEY,
  name    VARCHAR(64) NOT NULL,
  qty     INT         NOT NULL,
  version INT         NOT NULL DEFAULT 0
);

INSERT INTO stock (id, name, qty, version) VALUES (1, 'SKU-1001 无线耳机', 10, 0);
