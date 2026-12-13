# 20 课授课总表（Java + AI 全栈简历项目通用模块）

> **对齐基线**：Gate 1 v5.1 冻结口径（`M0–M16` 共 **20 课**，不按周切分；11 个核心母型场景；`D1–D10` 共 10 个可启动微 Demo：8 个 Java [JDK 21] + 2 个 Python [Python 3.12]，端口 `18081–18090`）。
> **受众定位**：编程与系统设计基础薄弱、目标求职 **Java + AI 全栈** 的学生。
> **教学红线**：全程遵循 **T1/T2 讲透、T3 源码不展开并给体面收口**；以图解逻辑 + 微 Demo 现象 + 同屏关键代码锚点为主，不讲框架源码与语法背诵。

---

## 1. 20 课四段演进路线与课时配比

```mermaid
flowchart LR
    S1["一、总纲地图（1 课）<br/>第 1 课：M0<br/>岗位口径 · 选型边界 · 11 母型"] -->     S2["二、Java 后端主线（9 课）<br/>第 2–10 课：M1–M7<br/>订单主线：分层/契约 · 权限 · 状态机 · 并发 · 幂等/MQ · 缓存 · 深分页与数据演进<br/>Demo: D1-D5 (18081-18085)"]
    S2 --> S3["三、AI 与 Agent 主线（8 课）<br/>第 11–18 课：M8–M14<br/>模型接入 · 记忆/SSE · 企业 RAG · Tool/MCP · Agent · 评测<br/>Demo: D6-D10 (18086-18090)"]
    S3 --> S4["四、上线排错与面试（2 课）<br/>第 19–20 课：M15–M16<br/>Docker/Nginx/三类故障 · 简历防穿帮与三层追问<br/>底座: demos/infra"]
```

| 阶段 | 课次 | 占比 | 覆盖讲义 | 关联微 Demo / 底座 |
| --- | --- | --- | --- | --- |
| 一、总纲与选型地图 | 第 1 课（1 课） | 5% | `M0` | —（串起 `D1–D10`） |
| 二、传统 Java 后端主线 | 第 2–10 课（9 课） | 45% | `M1`、`M2`(2)、`M3`、`M4`、`M5`(2)、`M6`、`M7` | `D1`–`D5`（5 个 Java，JDK 21） |
| 三、AI / Agent / RAG / MCP 主线 | 第 11–18 课（8 课） | 40% | `M8`、`M9`、`M10`(2)、`M11`、`M12`、`M13`、`M14` | `D6`–`D10`（3 个 Java + 2 个 Python 3.12） |
| 四、工程上线与面试防穿帮 | 第 19–20 课（2 课） | 10% | `M15`、`M16` | `demos/infra/` |
| **合计** | **共 20 课** | **100%** | **17 篇讲义**（`M2/M5/M10` 各占 2 课） | **10 个微 Demo + 1 套共享底座** |

---

## 2. 第 1 课 – 第 20 课完整清单

### 一、总纲地图（第 1 课）

| 课次 | 模块 | 讲义文件 | 课堂核心逻辑 | Demo 必点演示动作 | 课后 1~2 分钟口述验收题 |
| --- | --- | --- | --- | --- | --- |
| 第 1 课 | `M0` | [`M0-career-map-architecture.md`](./M0-career-map-architecture.md) | 2026 一手 JD 口径（278/82 截面）、20 课全景架构图与**订单主线导读图（§2.1.1）**、11 母型换皮、P0/P1/P2 与 T1/T2/T3 红线 | 浏览网页文档站与 `D1–D10` 清单，沿订单导读图认领自己简历上的 3 个核心模块 | 用 1 分钟说清你的简历项目准备讲哪 3 个核心模块，哪些技术坚决不写进项目经历？ |

---

### 二、传统 Java 后端主线（第 2–10 课，共 9 课）

> **阶段目标**：打通高频后端底座，从“只会写 CRUD 接口”升级到能画清分层/权限/状态机，并讲透并发防超卖、幂等与 MQ 对账、缓存一致性、深分页导出四件套。

| 课次 | 模块 | 讲义文件 | 课堂核心逻辑 | Demo 必点演示动作 | 课后 1~2 分钟口述验收题 |
| --- | --- | --- | --- | --- | --- |
| 第 2 课 | `M1` | [`M1-engineering-foundation.md`](../01-java-backend/M1-engineering-foundation.md) | Controller/Service/Repository 分层边界、DTO/VO/Entity 不混用、统一响应壳 `ApiResult`、全局异常 4xx/5xx、MDC `traceId`；**接口契约四要素与可重跑回归用例**；字段变更的前后兼容 | 启动 `D1`（`18081`）：先 `POST /api/reset`，再按 §4「接口契约与回归」跑 7 条用例（脚本开局自动重置）：`401`、`403 ROLE_DENIED`、`403 SCOPE_DENIED`、`200`、再点一次的 `409 STATE_ILLEGAL`、坏 JSON `400 BAD_JSON`、缺 `Content-Type` 的 `415`；核对 `bizCode`、单据状态、审计行与同一 `traceId`；重置后再跑一轮，两轮结果逐行一致 | 为什么不能直接把数据库 Entity 返回给前端？同一接口“成功、越权、重复提交”三条用例分别该返回什么，改一个 VO 字段怎么判断会不会弄坏前端？ |
| 第 3 课 | `M2`（上） | [`M2-auth-data-permission.md`](../01-java-backend/M2-auth-data-permission.md) | 认证（JWT/Session）vs 角色鉴权（RBAC）vs 行级数据权限三层拆解；水平/垂直越权事故根因 | `D1` 切换普通员工 / 部门主管 / 财务角色，观察可见列表 2/3/4 张单的变化；演练越权触发 `403 ROLE_DENIED` | 认证、RBAC 鉴权和行级数据权限有什么区别？为什么不能只靠前端藏按钮？ |
| 第 4 课 | `M2`（下） | [`M2-auth-data-permission.md`](../01-java-backend/M2-auth-data-permission.md) | 行级权限 Fail-Closed 默认拒绝原则；操作审计留痕的事务边界（成功随主事务、越权拦截用 `REQUIRES_NEW` 独立落库） | `D1` 演示越权审批被 403 `SCOPE_DENIED` 拦截后，审计日志表仍留下 `DENIED` 记录；切右侧锚点看 `REQUIRES_NEW` | 业务方法回滚了，为什么安全审计日志不能跟着回滚？怎么实现？ |
| 第 5 课 | `M3` | [`M3-state-machine-workflow.md`](../01-java-backend/M3-state-machine-workflow.md) | 状态转移表驱动、非法流转拦截、重复提交与并发竞态处理、何时自建状态表 vs 引入 BPMN 引擎 | `D1` 点「通过/驳回」流转，重复点击触发 `409 STATE_ILLEGAL`；查看状态转移表锚点代码 | 为什么不能用一堆 `if/else` 改订单/审批状态？并发两个人同时点“通过”怎么保证只生效一次？ |
| 第 6 课 | `M4` | [`M4-inventory-concurrency.md`](../01-java-backend/M4-inventory-concurrency.md) | 超卖的并发读-改-写根因；DB 条件更新 `stock >= n`、乐观锁、Redis 预扣 + 失败回补对账；分布式锁边界；**双事务读可见性与写冲突**；**应用线程排队 / 连接池耗尽 / 热点行锁等待三种“慢”** | 启动 `D2`（`18082`），用 100 并发抢 10 件。无锁版超卖，SQL 条件更新只成功 10 次，两者仍各发起 100 次数据库写请求。接上 Redis 后，预扣版只让 10 个请求写库。`dbWrites` 统计发起写请求的次数 | 扣库存为什么 `先查再改` 会超卖？只用 SQL 条件更新够不够，什么时候要加 Redis 预扣？压测 QPS 上不去，怎么判断卡在应用线程、连接池还是行锁？ |
| 第 7 课 | `M5`（上） | [`M5-idempotency-mq-async.md`](../01-java-backend/M5-idempotency-mq-async.md) | 接口幂等键与数据库唯一索引防重；支付回调重放 3 次只记 1 笔账；为什么只靠 `SELECT` 判重挡不住并发 | 启动 `D3`（`18083`）：同一回调幂等键连续重放 3 次，展示唯一索引挡住重复请求且只生成 1 条流水 | 第三方支付重复推 3 次回调怎么防重复入账？为什么必须靠唯一索引而不是先查再插？ |
| 第 8 课 | `M5`（下） | [`M5-idempotency-mq-async.md`](../01-java-backend/M5-idempotency-mq-async.md) | 订单与待发事件同事务、发布确认和退回回执、消费提交后 Ack、重投去重。区分待发积压和队列积压。T+1 对账与任务四态。失败或租约到期才按原任务键接手（生产推演）。 | `D3` 演同一消息三次投递、两次重试后进入模拟死信，以及回调事务失败回滚。对照 `M5` §2.4 的时序图和 T+1 对账图。 | 发布确认到达后还要核对什么？队列积压时何时扩消费者？原实例恢复后，怎么避免它覆盖接手者的结果？ |
| 第 9 课 | `M6` | [`M6-redis-cache-consistency.md`](../01-java-backend/M6-redis-cache-consistency.md) | 穿透 / 击穿 / 雪崩三件套与最小解法；「先删缓存后更库」vs「先更库后删缓存」脏读窗口对比、延迟双删与 TTL 兜底、热点 Key 互斥回源 | 启动 `D4`（`18084`）：并发压测复现「先删后更」脏读窗口，切换「先更后删 + 延迟双删」与热点互斥锁对比 | 为什么一般推荐“先更新数据库再删缓存”而不是反过来？删缓存失败了怎么兜底？ |
| 第 10 课 | `M7` | [`M7-sql-optimization-export.md`](../01-java-backend/M7-sql-optimization-export.md) | 执行计划、索引、游标分页、预聚合与流式导出。单库优化后按瓶颈选读写分离、归档或分片。归档时按版本条件删除，核对以唯一订单为单位。 | 启动 `D5`（`18085`），对比第 50,001 页 `OFFSET` 与 `Keyset` 的同批结果及耗时，演示异步导出。读写分离、归档、分片用 §2.4 三张图推演。 | 深分页为什么慢？支付成功后读到“待支付”怎么办？归档复制后订单被修改了，该怎么处理？ |

**阶段过关验收（第 10 课后）**。学生独立画出接口契约、权限、状态机、防超卖与幂等、缓存一致性和深分页导出的主线，并任选两个场景做跨行业换皮。再说明怎样验证单库优化，以及读压力、历史数据膨胀、写入或容量不足各对应哪条扩展路径。

---

### 三、AI / Agent / RAG / MCP 主线（第 11–18 课，共 8 课）

> **阶段目标**：打通 Java + AI 全栈核心工程闭环——模型网关抽象、多轮记忆与 SSE 流式、企业 RAG 混合检索/精排/引用/前置权限、Tool/MCP 白名单、LangGraph 状态机护栏与离线评测。

| 课次 | 模块 | 讲义文件 | 课堂核心逻辑 | Demo 必点演示动作 | 课后 1~2 分钟口述验收题 |
| --- | --- | --- | --- | --- | --- |
| 第 11 课 | `M8` | [`M8-ai-gateway-spring-ai.md`](../02-ai-agent/M8-ai-gateway-spring-ai.md) | OpenAI 兼容协议与 Spring AI `ChatClient` 网关抽象（换模型不改业务）；Prompt 模板、结构化 JSON 输出与 `N4` 业务规则校验 + 低置信度人工复核；超时降级 | 启动 `D6`（`18086`）：核对页头 Mock/在线标识；抽取合同（>100 万触发 `REVIEW`）、发票（通过）、简历（`0.72 LOW_CONFIDENCE`）；触发超时降级返 `HTTP 200 + AI_TIMEOUT_DEGRADED` | 为什么要包一层模型网关？结构化抽取里，模型输出了 JSON 就能直接入库吗？ |
| 第 12 课 | `M9` | [`M9-memory-context-sse.md`](../02-ai-agent/M9-memory-context-sse.md) | 会话全量持久化（Redis/MySQL）vs 发送给模型的滑动窗口 + 摘要压缩与 Token 控费；SSE 增量推送、客户端中止与“半截回答不入记忆”边界 | `D6` 演示正常 SSE 打字机推送；点「停止生成」验证 `stopped(saved=false)` 且历史不写入半截答案；切 `window=2` 点「自动聊 3 轮」观察窗口截断与 Token 对比 | 多轮对话为什么会越聊越贵？用户点“停止生成”时服务端为什么要真的取消上游流、且不把半截回答写进记忆？ |
| 第 13 课 | `M10`（上） | [`M10-rag-ingestion-hybrid.md`](../02-ai-agent/M10-rag-ingestion-hybrid.md) | 文档解析层短板（PDF 扫描件/复杂表格转键值对文本）、Chunking 标题切分 + 10%~20% 重叠、Embedding 与向量库选型对比（PGVector/Milvus/ES） | 对照 `M10` 离线摄取流程图拆解切块元数据（`docId/部门/版本`）；预览 `D7` 语料结构与 `D8` 20 篇制度文档（12 主+8 干扰） | 为什么说 RAG 效果上限很多时候卡在“文档解析和切分”，而不是模型本身？切分为什么要留重叠？ |
| 第 14 课 | `M10`（下） | [`M10-rag-ingestion-hybrid.md`](../02-ai-agent/M10-rag-ingestion-hybrid.md) | 纯向量 vs 纯 BM25 优缺点互补；为什么两路分数量纲不同不能直接相加；RRF 公式 `1/(60+rank)` 中 `k=60` 的平滑作用 | 启动 `D8`（`18088`）：点击预设 `Q07`「发布前需要完成哪些验证」三列同屏对比纯向量空 vs BM25/混合命中；切右侧锚点对照 BM25/向量/RRF 代码 | 为什么要做向量 + BM25 混合检索？RRF 公式里 `k=60` 起什么作用？ |
| 第 15 课 | `M11` | [`M11-rag-rerank-citation-acl.md`](../02-ai-agent/M11-rag-rerank-citation-acl.md) | 独立精排 Rerank（粗排看共识、精排看贴合）；原文引用 `[1][2][3]` 溯源与两类拒答；**检索前权限过滤**（先按角色裁剪再打分）；**两道生产回归题**（文档更新后仍引用旧条款 [`M10` §5]、员工撤权后索引未同步 [`M11` §5]） | 启动 `D7`（`18087`）：一镜双演——同一句财务问题，切 `研发` 角色在召回前拦截 `REFUSED_NO_ACCESS`（零泄露），切 `财务` 角色返回 Top-3 + `[1][2][3]` 流式引用作答；测访客问无关题触发 `REFUSED_NO_EVIDENCE`（**文档更新旧条款与撤权未同步按生产回归口径讲，不在 D7 静态语料页面实演**） | 为什么企业知识库不能“先检索再按权限过滤”？文档改版后还引用旧条款、员工撤权后索引没同步，分别怎么查和怎么拦？ |
| 第 16 课 | `M12` | [`M12-tool-calling-mcp.md`](../02-ai-agent/M12-tool-calling-mcp.md) | 工具注册 → JSON Schema → 模型选工具 → 服务端参数校验与只读白名单 → 执行回填；MCP 协议帧与 Stdio / Streamable HTTP 演进；**行级订单隔离（服务端从登录态取 `userId`，LLM 只给订单号，查询同时受订单号与数据范围约束）** | 启动 `D9`（`18089`）：依次点「只读查数（允许）」「改订单金额（403 `WRITE_BLOCKED`）」「删除订单（403 `TOOL_NOT_ALLOWED`）」「非法参数（400 `BAD_TOOL_ARGS`）」，展开 MCP JSON-RPC 协议帧与右侧 6 个锚点 Tab；**行级隔离按 §2.4 图讲，用 `D1` 越权实测作证，不在 D9 页面上演** | 为什么不能靠 Prompt 禁止模型改数据？只读工具已在白名单、订单号格式也对，为什么这个用户仍查不到 A1001？ |
| 第 17 课 | `M13` | [`M13-agent-orchestration-python.md`](../02-ai-agent/M13-agent-orchestration-python.md) | ReAct vs 显式状态机分工；最大步数护栏防死循环；HITL `interrupt` 挂起释放线程与 `Command(resume=...)` 恢复（副作用放在断点后）；Java 主站 + Python 轻旁路协同与 Dify 边界 | 同启 `D9`（`18089`）+ `D10`（`18090`）：在 `D10` 跑通「只读直出 / 建工单挂起→驳回与批准 / 排查循环步数熔断」；在 `D9` 页点「经 Java 发起工单」验证 `X-Trace-Id` 透传，停 `D10` 复现 `503 AGENT_DEGRADED` | HITL 审批挂起时会占着 HTTP 线程吗？为什么不能把写库操作放在 `interrupt()` 之前？Python 旁路挂了怎么不拖垮 Java 主站？ |
| 第 18 课 | `M14` | [`M14-ai-eval-cost-observability.md`](../02-ai-agent/M14-ai-eval-cost-observability.md) | 检索/答案/权限三层评测（`Recall@K` / 引用率 / 拒答率 / 误拒答率 / 越权 0 召回）；Token 预算治理；Span 级 Trace 与 `bizCode` 分桶可观测 | 在 `D8`（`18088`）Tab ② 点「一键跑 20 题」，核对纯向量 `75%` vs BM25 `100%` vs 混合 `100%`、引用率 `100%`、拒答率 `100%`、误拒答率 `0%`，对照每题详情表讲清指标口径 | 怎么向面试官证明你的 RAG 改完后“真的变好了”？引用率 100% 就说明回答完全没问题吗？ |

**阶段过关验收（第 18 课后）**：学生看图 2 分钟复述完整 RAG 链路与 Tool/Agent 护栏，能接住参数级追问（`k=60`、检索前过滤、只读白名单、最大步数、HITL 恢复重跑）。

---

### 四、工程上线与面试防穿帮（第 19–20 课，共 2 课）

> **阶段目标**：补齐容器部署、Nginx SSE 禁缓冲与三类线上故障定位入口，把全部 20 课收敛成简历 3 句话和 3 分钟项目总述。

| 课次 | 模块 | 讲义文件 | 课堂核心逻辑 | Demo 必点演示动作 | 课后 1~2 分钟口述验收题 |
| --- | --- | --- | --- | --- | --- |
| 第 19 课 | `M15` | [`M15-docker-deploy-troubleshooting.md`](../03-fullstack-integration/M15-docker-deploy-troubleshooting.md) | Docker Compose 编排（端口错开 / `healthcheck` / 命名卷 / 旧卷不重跑 init 坑）；Nginx 反代与 SSE 禁缓冲；**双实例分流、故障摘除、会话共享**；**何时拆微服务（业务数据归属 / 独立发布 / 独立扩容）**；慢查询/死锁/上游超时；**发布回滚与备份恢复流程** | 在 `demos/infra/` 演示 `docker compose ps`（4 服务 healthy）；对照 Nginx 配置演示 `D6` 流式响应头与 `X-Trace-Id` 透传；过一遍排障决策树；**§5.2 误删恢复已用双 MySQL 实例跑通 `replay_restore_check.sh`（28/28）可对照 §5.2.1 讲**；双实例拓扑与 §5.1 发布回滚仍按 §2.4/§5.1 图解推演，不冒充实测 | 本地 SSE 正常，上线过 Nginx 后变成一次性吐完是什么原因？504 和 500 排查路径有什么不同？发布后错误率上升、数据被误删，分别怎么回滚、恢复与对账？ |
| 第 20 课 | `M16` | [`M16-interview-defense-playbook.md`](../04-interview-prep/M16-interview-defense-playbook.md) | 10 类高危简历写法降维改写；3 分钟四段式项目总述模板；L1/L2/L3 追问与高频参数级追问演练；**结课答辩：架构图 + 两条实测记录 + 三分钟口述，现场变题（改一个故障条件）**；T3 源码体面收口话术 | 全班逐人交「订单架构图改写版 + 两条 Demo 实测记录 + 3 分钟总述」；讲师按 §3.4 改条件（去登录头 / 改库存为 0 / 重推回调 / D9 传错类型 / 换成写操作），学生说清请求去向、异常处理与验证方式 | 现场脱稿完成 3 分钟项目总述；抽一个变题答“哪层拦、返回什么、怎么验证”；说明哪些是样板实测、哪些是生产推演。 |

**结课验收（第 20 课后）**：每位学生交付「降维安全版简历项目 3 条 + 3 分钟口述稿 + 至少 2 个微 Demo 本机跑通演示能力」。

---

## 3. 10 个微 Demo 课堂一键启动速查表

> 所有微 Demo 均默认绑定 `127.0.0.1`、零真实 API Key 可离线完整演示、自带 `POST /api/reset` 复位按钮与同屏关键代码锚点。

| Demo | 端口 | 语言 | 关联模块 | 启动命令（仓库根目录执行） | 课前必检项 |
| --- | --- | --- | --- | --- | --- |
| `D1` | `18081` | Java | `M1/M2/M3` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d01-approval-acl spring-boot:run` | 默认 H2 零依赖可启 |
| `D2` | `18082` | Java | `M4` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d02-inventory-oversell spring-boot:run` | 零依赖可跑压测；接 Redis 需先起 `infra` |
| `D3` | `18083` | Java | `M5` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d03-idempotency-mq spring-boot:run` | 默认 H2 零依赖可启 |
| `D4` | `18084` | Java | `M6` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d04-redis-consistency spring-boot:run` | 零依赖可跑脏读对比；接 Redis 需起 `infra` |
| `D5` | `18085` | Java | `M7` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d05-deep-paging-export spring-boot:run` | 零依赖可跑深分页与异步导出 |
| `D6` | `18086` | Java | `M8/M9` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d06-spring-ai-sse-mem spring-boot:run` | 无 Key 自动离线 Mock；配 `demos/.env` 切真模型 |
| `D7` | `18087` | Java | `M10/M11` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d07-rag-citation-acl spring-boot:run` | 完全离线内置语料，无需 Key |
| `D8` | `18088` | Python | `M10/M14` | `cd demos/python-micro-demos && uv run uvicorn d08_hybrid_eval.app:app --host 127.0.0.1 --port 18088` | `uv` 锁定 Python 3.12，离线 20 题可复现 |
| `D9` | `18089` | Java | `M12` | `mvn -q -f demos/java-micro-demos/pom.xml -pl d09-tool-mcp-query spring-boot:run` | 无 Key 走规则决策 + 真 `/mcp` HTTP；联动 `D10` 需同启 `18090` |
| `D10` | `18090` | Python | `M13` | `cd demos/python-micro-demos && uv run uvicorn d10_langgraph_agent.app:app --host 127.0.0.1 --port 18090` | 真 `langgraph.StateGraph`，离线无需 Key |

---

## 4. 演示前环境检查清单

1. **课前一键打包**：提前执行一次 `mvn -q -f demos/java-micro-demos/pom.xml package -DskipTests`，课上直接 `java -jar target/<demo>.jar` 秒启，不赌现场网速。
2. **每课开演前先点「重置演示数据」**：所有 Demo 均提供真实 `POST /api/reset`，避免上一班留下的历史会话、工单或审计记录干扰演示。
3. **中间件旧数据卷提醒**：使用 `demos/infra/docker-compose.yml` 时，MySQL 初始化脚本只在首次建卷时执行；如遇缺库按 [`M15` §6.1](../03-fullstack-integration/M15-docker-deploy-troubleshooting.md#61-已实测结果) 补跑幂等 `01-init.sql` 与 `02-batch-b.sql`。
4. **讲完立即收口进程**：每课结束关闭对应 Demo 进程，避免端口占用或后台耗电。
