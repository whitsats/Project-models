-- 非破坏性建表（不使用 DROP TABLE）
-- 商品表：缓存的所有数据都来自它，缓存失效时「回源」就是查这张表
CREATE TABLE IF NOT EXISTS product (
  id      BIGINT      NOT NULL PRIMARY KEY,
  name    VARCHAR(64) NOT NULL,
  price   INT         NOT NULL,
  version INT         NOT NULL DEFAULT 0
);
