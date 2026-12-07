-- 为 D3、D4、D5 分配独立演示库。可在已有数据卷上重复执行。
CREATE DATABASE IF NOT EXISTS `demo_pay` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `demo_cache` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE IF NOT EXISTS `demo_report` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

GRANT ALL PRIVILEGES ON `demo_pay`.* TO 'demo'@'%';
GRANT ALL PRIVILEGES ON `demo_cache`.* TO 'demo'@'%';
GRANT ALL PRIVILEGES ON `demo_report`.* TO 'demo'@'%';
