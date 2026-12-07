# demos/infra —— 微 Demo 共享中间件底座

一次 `docker compose up -d`，给全部 10 个微 Demo 备齐 MySQL / Redis / RabbitMQ / PGVector。
**端口全部与常见本机默认端口错开**（3306→3307、6379→6380、5672→5673、5432→5433），
本机已经装过 MySQL/Redis 也不会打架。

## 1. 服务清单

| 服务 | 容器名 | 镜像 | 宿主机端口 | 账号（教学弱口令） | 用途 |
| --- | --- | --- | --- | --- | --- |
| `mysql` | `demos-mysql` | `mysql:8.4` | `3307` | `root` / `demo123456`；业务账号 `demo` / `demo123456`，库 `demo` | 业务主库：订单、库存、审批单、幂等表 |
| `redis` | `demos-redis` | `redis:7.4-alpine` | `6380` | 无密码 | 缓存、分布式锁、库存预扣 |
| `rabbitmq` | `demos-rabbitmq` | `rabbitmq:4-management-alpine` | `5673`（AMQP）、`15673`（管理台） | `demo` / `demo123456` | 异步任务、消息可靠投递 |
| `pgvector` | `demos-pgvector` | `pgvector/pgvector:pg16` | `5433` | `demo` / `demo123456`，库 `demo_rag` | 向量检索（RAG 模块） |

四个服务都带 `healthcheck`，`docker compose ps` 里看到 `healthy` 才算真正可用。

## 2. 常用命令

```bash
cd demos/infra

docker compose up -d              # 全部拉起（首次会拉镜像，约 1~2 分钟）
docker compose up -d redis        # 只起 Redis（D2 库存 Demo 只需它）
docker compose ps                 # 看状态与健康检查结果
docker compose logs -f mysql      # 追某个服务的日志
docker compose down               # 停止并删除容器（数据卷保留）
docker compose down -v            # 连数据卷一起删（彻底回到初始态，初始化脚本会重新执行）
```

> 容器只会在数据卷首次创建时自动执行初始化脚本。已有 MySQL 数据卷可以手动运行下方的 Batch B 建库脚本，保留已有数据。

## 3. 初始化脚本挂点

| 路径 | 作用 |
| --- | --- |
| `mysql/init/01-init.sql` | 建 `demo` / `demo_order` / `demo_approval` / `demo_inventory`，并初始化 D2 库存 |
| `mysql/init/02-batch-b.sql` | 为 D3、D4、D5 建立并授权 `demo_pay` / `demo_cache` / `demo_report` |
| `pgvector/init/01-init.sql` | 开启 `vector` 扩展，建 RAG 用的 `rag_chunk` 表与 HNSW 索引 |

新增 Demo 需要的表，**优先由 Demo 自己启动时建**（如 D2 用内嵌 H2 的 `schema.sql`），
共享脚本只放跨 Demo 的公共库，避免互相覆盖。

### 在已有 MySQL 数据卷上启用 Batch B

从 `demos/infra` 运行 `docker compose exec mysql mysql -uroot -p`，按提示输入本机 root 密码。
进入 MySQL 客户端后运行 `SOURCE /docker-entrypoint-initdb.d/02-batch-b.sql;`。脚本只建库和授权，可重复执行。
再按各 Demo 的 `application.yml` 注释配置业务账号和独立库。非 H2 启动会建缺失的表。需要种子数据时，在对应演示页点击「重置演示数据」，该操作会覆盖其独立库内的演示数据。

## 4. 连接信息速查

```text
MySQL      jdbc:mysql://127.0.0.1:3307/demo?useSSL=false&serverTimezone=Asia/Shanghai
Redis      redis://127.0.0.1:6380
RabbitMQ   amqp://demo:demo123456@127.0.0.1:5673/   管理台 http://127.0.0.1:15673
PGVector   postgresql://demo:demo123456@127.0.0.1:5433/demo_rag
```

Java 侧用 `application.yml` 的 `${REDIS_HOST:127.0.0.1}` / `${REDIS_PORT:6380}` 占位写法读取；
Python 侧读 `demos/.env`。统一模板见 `demos/.env.example`（复制成 `demos/.env` 后按需改）。

## 5. 本机实测记录（2026-12-07）

```text
$ cd demos/infra && docker compose config
compose_config_exit=0     # 语法与变量插值校验通过，4 个服务端口解析正常

$ docker compose up -d redis mysql
 Container demos-redis  Started
 Container demos-mysql  Started
compose_up_exit=0

$ docker exec demos-mysql mysql -uroot -p*** -N -e "select id,name,qty from demo_inventory.stock;"
1       SKU-1001 无线耳机      10        # 初始化脚本已执行

$ docker exec demos-redis redis-cli ping
PONG
```

## 6. 常见问题

- **`docker compose up` 报连接不上 Docker API**：Docker Desktop 没启动，先打开 Docker Desktop 等鲸鱼图标变绿。
- **端口被占用**：把 `demos/.env.example` 复制到 `demos/.env` 修改 `MYSQL_PORT` / `REDIS_PORT` 等变量后，执行 `docker compose --env-file ../.env up -d`（或在 `demos/infra/` 同级放 `.env`）即可用新端口，不用改 yml。
- **MySQL 起来后连不上**：等 `docker compose ps` 显示 `healthy`（首次初始化数据目录要约 20~30 秒）。
- **想重置所有数据**：`docker compose down -v && docker compose up -d`。
