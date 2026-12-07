# HANDOFF.md — 跨 Harness 交接棒（新会话第一必读）

> **交接铁律**：无论你是哪个 Harness（Antigravity / Claude Code / Codex / Cursor 等），**进场先读本文件**（保持极简以省 Token），**结束本轮任务前必须更新本文件**，把进度、实测验证输出与下一棒入口写回仓库。

---

## 1. 当前状态快照

- **当前所处阶段**：**Step 3 · Batch A（`M1` + `M2` + `M3` 讲义 + `D1` 微 Demo）已通过 `Gate 3A` 全部复审及 7 项独立验收补项回修，已提交收口里程碑** -> **正式放行进入 Step 3 · Batch B**
- **当前阻塞/闸门**：`Gate 3A` 与全部补项已彻底收口（`D1` 可直接作为 Batch B 样板复用）；下一闸门为 **`⛔ Gate 3B`**（完成 Batch B 后停下验收，不提前推进 Batch C）。
- **最后更新时间**：2026-12-07

---

## 2. 已冻结硬基线（Gate 1 + Gate 2 均已定调，Step 3 严格照此复用）

1. **讲义与教学定位**：20 整讲（`M0–M16`，4 周 × 5 讲），**以讲逻辑为主 + §0 必写白话术语小抄（首次出现就近注解）+ Mermaid 架构/流转图解（须经 `mmdc` 校验零语法错）+ 15~40 行关键代码锚点 + 跨行业换皮对照 + L1/L2/L3 三层追问与 T3 源码收口**；交付形态为 **轻量网页文档站**。
2. **核心场景（11 母型 + 53 换皮，零增课时/Demo）**：`A1` 电商订单、`A2` 库存/WMS、`A4` CRM 权限、`B1` OA 审批、`B3` 费控报销、`C1` 客服工单、`D1` 报表指标、`I1` 题库考试、`K1` 支付对账、`L1` 企业知识库、`N4` 文档智能抽取（详见 [`00-roadmap/00-selection-menu.md`](./00-roadmap/00-selection-menu.md)）。
3. **技术栈与微 Demo 硬规范（详见 [`AGENTS.md`](./AGENTS.md) §2–§3）**：
   - 共享底座已实测就绪：`demos/infra/docker-compose.yml`（端口 `3307/6380/5673+15673/5433`，MySQL 已授权 `demo` 访问 `demo_inventory`/`demo_approval`/`demo_order`）、`demos/java-micro-demos/pom.xml`（JDK 21 + Spring Boot 3.4.5 + Spring AI 1.0.0 BOM + MyBatis-Plus + Redisson）、`demos/python-micro-demos/pyproject.toml`（`uv` 锁 Python 3.12.13）、`demos/.env.example`（零明文密钥）。
   - **微 Demo 样板标准（以 `D1` + `D2` 为准）**：体量小而精；一键启动（能用 H2 零依赖起基础演示、外接中间件时须实时探测 fail-fast 返回可读提示，不静默降级）；**演示网页标配「同屏关键代码锚点」（随按钮/Tab 联动切换 + 逐行大白话中文注释 + 精确源码行号 + 红/绿高亮）与核心差异指标对照，并提供真实重置接口 `POST /api/reset`**（`D1` 已把这两个硬要求的可复用骨架完整实现，后续 Demo 直接照抄）。
4. **跨 Harness 控费红线**：**严禁往 `PLAN.md` 塞教学附录**！各讲义自带 §0 小抄，跨模块公共术语统一沉淀至 [`00-roadmap/glossary.md`](./00-roadmap/glossary.md)。

---

## 3. 本机环境与可复算底稿（无需重复探测）

- **工具链**：OpenJDK `21.0.12.1 LTS` / Maven `3.9.9` / `uv 0.13.7`（锁 Python `3.12.13`）/ Node `v24.12.0` + `pnpm 10.33.2` / Docker `29.6.2` / `pandoc` / `markitdown` / `pwsh`；Mermaid 渲染校验可用 `npx -y @mermaid-js/mermaid-cli@11.4.2`。
- **调研底稿与校验脚本**：`00-roadmap/research/00~05-*.md`、`_research-log.md`（S1–S22）、`_v51-target-stats.json`；可版本化校验脚本已落盘至 `00-roadmap/scripts/verify_v51.py`（`.tmp/` 中旧 v4 脚本已退役）。
- **引用数据口径提醒**：目标工程岗按采集方向加词表筛选并剔除 48 条算法/研究岗（Java 采集方向命中严格 AI `n=278`，其中 `177` 条命中 Java 词表；AI 应用采集方向 `n=82`，其中 `65` 条命中严格 AI 词表）；低代码/工作流编排词合计 `13.7%/12.2%`（Dify 单项 `10.8%/7.3%`）；S7 Text2SQL `<40%` 须注明为 Shopee 初版内部评测。

---

## 4. 任务进度看板

- [x] **Step 0**：仓库初始化、环境探测、跨 Harness 计划与协作规范
- [x] **Step 1 & ⛔ Gate 1（2026-12-07 冻结 v5.1，两轮交叉复审通过）**：11 母型 / 20 整讲（`M0–M16`）/ 10 微 Demo（`D1–D10`）/ 轻量网页文档站
- [x] **Step 2 & ⛔ Gate 2（2026-12-07 通过）**：共享底座（`demos/infra/` + Java/Python 父工程）+ P0 样板（`M4` 讲义 + `D2` 微 Demo 含同屏注释代码与 `dbWrites` 100 vs 10 对比），全部实测通过
- [x] **Step 3 · Batch A & ⛔ Gate 3A（2026-12-07 通过）**：`M1` 工程底座 + `M2` 鉴权/行级权限/留痕（2 讲）+ `M3` 状态机 + **`D1`**（`d01-approval-acl`：审批状态机 `APPROVE/REJECT` + 越权 403 `bizCode` + 行级隔离 Fail-Closed + 独立事务留痕 + 同屏代码锚点）——已双轮交叉复审通过并提交里程碑 commit
- [x] **Batch A 独立验收补项（2026-12-07 全部回修实测通过）**：7 项已全部收口并补打收口 commit——显式传 `decision` + 坏参数 `400` / 缺 `Content-Type` `415`、`SUCCESS` 随主事务 / `DENIED` 走 `REQUIRES_NEW`、`demo_approval` 独立库 + 无 `DROP TABLE` + 非 H2 启动不自动清表 + `127.0.0.1` 绑定、`M2` 401 留痕边界与 `M3` 转移表前提收口、`00-selection-menu.md` 同步 `M1` 共用 `D1`、414px 窄屏实测文档 0 溢出。
- [ ] **Step 3 · Batch B**：`M5` 幂等/MQ 重投幂等/`K1` T+1 对账 + **`D3`**（`d03-idempotency-mq`）+ `M6` Redis 缓存双写一致性 + **`D4`**（`d04-redis-consistency`）+ `M7` SQL 深分页与异步导出 + **`D5`**（`d05-deep-paging-export`）→ **⛔ Gate 3B**
- [ ] **Step 3 · Batch C**：`M8` AI 接入与 `N4` 结构化校验 + `M9` 会话记忆与 SSE + **`D6`**（`d06-spring-ai-sse-mem`）+ `M10`/`M11` 企业 RAG 上下篇 + **`D7`**（`d07-rag-citation-acl`）+ **`D8`**（`d08_hybrid_eval`）→ **⛔ Gate 3C**
- [ ] **Step 3 · Batch D**：`M12` Tool/MCP + **`D9`**（`d09-tool-mcp-query`）+ `M13` Agent 编排与 Python 轻旁路 + **`D10`**（`d10_langgraph_agent`）+ `M14` 评测可观测 + `M0` 岗位总览（写前补 2021–2023 对照与长尾项）+ `M15` 部署排错 + `M16` 面试防穿帮总包（写前补面经原帖）→ **⛔ Gate 3D**
- [ ] **Step 4**：4 周 20 讲授课总表（`00-roadmap/teaching-schedule-4weeks.md`）+ 轻量网页文档站构建脚本（原生渲染全部 Mermaid 图解）

---

## 5. 下一棒立刻要做什么（启动 Step 3 · Batch B，完成后停 `⛔ Gate 3B`）

- **本棒交付清单（Batch B，传统 Java 主线收官：4 整讲 + 3 微 Demo）**：
  1. **`M5` 幂等、MQ 重投防重与 `K1` T+1 对账（2 讲）** + **`D3`**（`demos/java-micro-demos/d03-idempotency-mq`，端口 `18083`）：演示接口幂等键/去重表防重、模拟或接入 RabbitMQ 消息重投后消费幂等只生效一次、以及耗时异步任务状态机；讲义同时讲透 `K1` 支付回调与 T+1 差异对账闭环（含对账差异类型与补单/人工挂账处理，明确哪些在 Demo 演示、哪些用讲义案例讲）。
  2. **`M6` Redis 缓存三件套与双写一致性（1 讲）** + **`D4`**（`demos/java-micro-demos/d04-redis-consistency`，端口 `18084`）：演示缓存穿透/击穿/雪崩与「先删缓存 vs 先更新库再删缓存」脏读窗口对比。
  3. **`M7` SQL 优化、百万行深分页与异步流式导出（1 讲）** + **`D5`**（`demos/java-micro-demos/d05-deep-paging-export`，端口 `18085`）：演示执行计划/索引失效、`OFFSET` 深分页 vs 游标（Keyset）分页耗时对比、异步流式分批导出防 OOM。
- **开工前只需读**：本文件 + `AGENTS.md` + `templates/module-template.md` + 已过闸门样板 `M4`/`d01-approval-acl`（**禁止扫描无关历史底稿，控费**）。
- **硬要求（沿用 D1/D2 终版验收标准，自检必跑）**：
  - 课堂实例默认绑定 `server.address: 127.0.0.1`；统一响应壳含 `bizCode` 与 `traceId`；参数类型错/缺参/坏 JSON/缺 `Content-Type` 均返 `400/415` 绝不返 `500`；审批/写操作要求显式入参不隐式放行；
  - 事务与外接库边界：成功审计/写操作随主事务同提交，拒绝/失败取证按需 `REQUIRES_NEW`；外接 MySQL 使用独立库且建表用 `CREATE TABLE IF NOT EXISTS`，非 H2 启动绝不自动删表或清库；`POST /api/reset` 真实复位；
  - 演示页标配「同屏关键代码锚点」（逐行中文注释 + 精确源码行号，`mismatches=0`）+ 核心指标差异对照；前端不硬编码状态枚举、不用 raw `innerHTML` 拼服务端文本、宽表格外包 `.table-wrap { overflow-x: auto }` 确保 414px 窄屏无横向文档溢出；
  - 全部 Mermaid 图经 `mmdc 11.4.2` 校验 0 错；编译（注意本机若 `d02` 运行中勿对父工程直接 `clean`，用 `-pl <module> clean package` + 父工程 `compile`）全绿；`python 00-roadmap/scripts/verify_v51.py` `EXIT=0`；**完成后更新本文件并停在 `⛔ Gate 3B`，严禁提前推进 Batch C**。

---

## 6. 交接日志（仅保留最近 5 条关键记录）

| 日期 | 完成内容 | 关键产物 | 验证状态 | 遗留/注意事项 |
| --- | --- | --- | --- | --- |
| 2026-12-07 | Gate 2 独立审阅修补 + 页面同屏注释代码 & `dbWrites` 升级 | `d02`（`InventoryService`/`LoadRunner`/`DemoController`/`index.html`/`pom.xml`）、`01-init.sql`、`M4-*.md`、`00-roadmap/glossary.md`、`PLAN.md`、`AGENTS.md` | 停旧 18082 进程；`mvn package`=0；浏览器实测 ①/②/③ 全绿（DB 写 `100/100/10`、`POST /api/reset` 准确回 `10`、注释与差异表渲染无错） | — |
| 2026-12-07 | **Gate 2 正式通过 & 措辞/脚本尾项收口** | `00-roadmap/scripts/verify_v51.py`、`00-selection-menu.md`、`01-java-backend/README.md`、`demos/README.md`、`README.md`、`HANDOFF.md` | `python 00-roadmap/scripts/verify_v51.py` `EXIT=0`；已提交 Step 2 + Gate 2 里程碑 commit | 已放行进入 Step 3 · Batch A（`M1–M3 + D1`） |
| 2026-12-07 | **Step 3 · Batch A & `Gate 3A` 里程碑（`b20dd74`）** | `M1–M3` 讲义、`d01-approval-acl/**`、父 `pom.xml`、三份 README/glossary | `mvn package`=0、`mmdc` 7/7、锚点 0 偏差、`verify_v51.py` PASS、`18081` 回归全绿 | 随后经第二轮独立验收查出 7 项工程/口径边界补项 |
| 2026-12-07 | Batch A `b20dd74` 独立验收 | M1–M3、D1、Maven 父工程 | 隔离目录 `mvn package` 全绿；`verify_v51.py` PASS；`mmdc` 7/7；Chromium 实点通过 | 提出 7 项补项（空体/错类型参数、成功审计同事务、MySQL 独立库与防自动删表、401/转移表口径、M1 共用 D1、`414px` 窄屏宽） |
| 2026-12-07 | **Batch A 7 项独立验收补项全部回修收口** | `d01`（`ApprovalController`/`GlobalExceptionHandler`/`AuditService`/`ApprovalService`/`TicketStateMachine`/`ApprovalAclApplication`/`application.yml`/`schema.sql`/`index.html`）、`demos/infra/mysql/init/01-init.sql`、`M1–M3`、`00-selection-menu.md`、`HANDOFF.md` | `d01 clean package` + 父工程 `compile`=0；锚点 **6 Tab / 58 行 mismatches=0**；`M1–M3` **18/18 行号引用 PASS**；`mmdc` **7/7 PASS**；`verify_v51.py` PASS；`18081` 实测：`BIND_ADDR=127.0.0.1`、空 JSON 体/`{}`→`400 BAD_DECISION`、无 `Content-Type`→`415 UNSUPPORTED_MEDIA_TYPE`、`limit=abc`/`id=abc`→`400 BAD_PARAM`、非自动清表护栏实测 `audit_rows=0`；无头 Edge **414px 视口实测 `docScrollWidth=414 == docClientWidth=414`（`.table-wrap` 680→336 容器内滚动）** | 全部补项彻底闭环并提交收口 commit，正式作为样板放行进入 **Batch B**（`18081` 已停，无残留临时文件） |
