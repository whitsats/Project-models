-- =============================================================================
-- MySQL 首次初始化脚本（容器首次创建数据卷时执行一次）
-- 只建库与通用表，具体业务表由各微 Demo 自己维护，互不干扰。
-- =============================================================================
CREATE DATABASE IF NOT EXISTS `demo` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `demo_order` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `demo_approval` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `demo_inventory` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- D2《库存扣减防超卖》最小表结构（与讲义 M4 完全对应）
CREATE TABLE IF NOT EXISTS `demo_inventory`.`stock` (
  `id`         BIGINT       NOT NULL COMMENT '商品/SKU 主键',
  `name`       VARCHAR(64)  NOT NULL COMMENT '商品名称',
  `qty`        INT          NOT NULL COMMENT '可售库存，业务上永不允许为负',
  `version`    INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号（方案二用）',
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `chk_stock_qty_non_negative` CHECK (`qty` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表（教学最小版）';

INSERT INTO `demo_inventory`.`stock` (`id`, `name`, `qty`)
VALUES (1, 'SKU-1001 无线耳机', 10)
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`);

-- 显式授权业务账号 demo 访问跨库（MySQL 官方镜像默认仅授权 MYSQL_DATABASE=demo）
GRANT ALL PRIVILEGES ON `demo_order`.* TO 'demo'@'%';
GRANT ALL PRIVILEGES ON `demo_approval`.* TO 'demo'@'%';
GRANT ALL PRIVILEGES ON `demo_inventory`.* TO 'demo'@'%';
FLUSH PRIVILEGES;
