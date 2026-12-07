# HANDOFF.md — 跨 Harness 交接棒（新会话第一必读）

> **交接铁律**：无论你是哪个 Harness（Antigravity / Claude Code / Codex / Cursor 等），**进场先读本文件**（保持极简以省 Token），**结束本轮任务前必须更新本文件**，把进度、实测验证输出与下一棒入口写回仓库。

---

## 1. 当前状态快照

- **当前所处阶段**：**Step 3 · Batch B（`M5–M7` + `D3–D5`，传统 Java 主线 9 讲收官）已正式通过 `Gate 3B` 并提交里程碑** -> **正式放行进入 Step 3 · Batch C（AI 主线核心：`M8–M11` + `D6–D8`）**
- **当前闸门**：`Gate 3B` 已放行；下一闸门为 **`⛔ Gate 3C`**（完成 Batch C 后停下验收，不提前推进 Batch D）。
- **最后更新时间**：2026-12-07

---

## 2. 已冻结硬基线（Gate 1 + Gate 2 均已定调，Step 3 严格照此复用）

1. **讲义与教学定位**：20 整讲（`M0–M16`，4 周 × 5 讲），**以讲逻辑为主 + §0 必写白话术语小抄（首次出现就近注解）+ Mermaid 架构/流转图解（须经 `mmdc` 校验零语法错）+ 15~40 行关键代码锚点 + 跨行业换皮对照 + L1/L2/L3 三层追问与 T3 源码收口**；交付形态为 **轻量网页文档站**。
2. **核心场景（11 母型 + 53 换皮，零增课时/Demo）**：`A1` 电商订单、`A2` 库存/WMS、`A4` CRM 权限、`B1` OA 审批、`B3` 费控报销、`C1` 客服工单、`D1` 报表指标、`I1` 题库考试、`K1` 支付对账、`L1` 企业知识库、`N4` 文档智能抽取（详见 [`00-roadmap/00-selection-menu.md`](./00-roadmap/00-selection-menu.md)）。
3. **技术栈与微 Demo 硬规范（详见 [`AGENTS.md`](./AGENTS.md) §2–§3）**：
   - 共享底座已实测就绪：`demos/infra/docker-compose.yml`（端口 `3307/6380/5673+15673/5433`，MySQL 已提供 `01-init.sql` + `02-batch-b.sql` 覆盖 `demo_inventory`/`demo_approval`/`demo_order`/`demo_pay`/`demo_cache`/`demo_report`）、`demos/java-micro-demos/pom.xml`（JDK 21 + Spring Boot 3.4.5 + Spring AI 1.0.0 BOM + MyBatis-Plus + Redisson）、`demos/python-micro-demos/pyproject.toml`（`uv` 锁 Python 3.12.13）、`demos/.env.example`（零明文密钥）。
   - **微 Demo 样板标准（以 `D1–D5` 为准）**：体量小而精；一键启动（零依赖可跑核心演示，外接中间件/模型未配置时显式提示或 fail-fast 不静默装成功）；**演示网页标配「同屏关键代码锚点」（推荐复用 `demos/java-micro-demos/tools/gen-code-anchors.mjs` 由源码 `#anchor` 自动生成，确保行号 0 偏差）与核心差异指标对照，并提供真实重置接口 `POST /api/reset`**。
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
- [x] **Step 3 · Batch B 交付（2026-12-07）**：`M5` 幂等/MQ/`K1` T+1 对账 + `D3`、`M6` Redis 缓存与双写一致性 + `D4`、`M7` SQL 深分页与异步导出 + `D5`。
- [x] **Gate 3B 回修与技术复验（2026-12-07）**：D3 重试／死信和回调事务、D5 百万行／完整导出、三页窄屏与 MySQL 切换均复验通过。9 张 Mermaid 图、19 个源码页签核对通过。
- [x] **⛔ Gate 3B 用户抽审（2026-12-07 正式通过）**：独立审计 5 组缺陷全部回修并全量实测通过，已提交 Batch B 里程碑 commit，传统 Java 主线（`M1–M7` / `D1–D5`）全部收官。
- [ ] **Step 3 · Batch C**：`M8` AI 接入与 `N4` 结构化校验 + `M9` 会话记忆与 SSE + **`D6`**（`d06-spring-ai-sse-mem`）+ `M10`/`M11` 企业 RAG 上下篇 + **`D7`**（`d07-rag-citation-acl`）+ **`D8`**（`d08_hybrid_eval`）→ **⛔ Gate 3C**
- [ ] **Step 3 · Batch D**：`M12` Tool/MCP + **`D9`**（`d09-tool-mcp-query`）+ `M13` Agent 编排与 Python 轻旁路 + **`D10`**（`d10_langgraph_agent`）+ `M14` 评测可观测 + `M0` 岗位总览（写前补 2021–2023 对照与长尾项）+ `M15` 部署排错 + `M16` 面试防穿帮总包（写前补面经原帖）→ **⛔ Gate 3D**
- [ ] **Step 4**：4 周 20 讲授课总表（`00-roadmap/teaching-schedule-4weeks.md`）+ 轻量网页文档站构建脚本（原生渲染全部 Mermaid 图解）

---

## 5. 下一棒立刻要做什么（启动 Step 3 · Batch C，完成后停 `⛔ Gate 3C`）

- **本棒交付清单（Batch C，AI 与企业 RAG 主线核心：5 整讲 + 3 微 Demo，Java 2 + Python 1）**：
  1. **`M8` AI 能力接入层与 `N4` 结构化校验（1 讲）** + **`M9` 多轮会话记忆、上下文治理与 SSE 流式（1 讲）** + **`D6`**（`demos/java-micro-demos/d06-spring-ai-sse-mem`，端口 `18086`）：
     - 讲义落点：`M8` 讲透 OpenAI 兼容协议 + Spring AI `ChatClient` 抽象（讲抽象不背 API）、Prompt 模板、结构化 JSON 输出、超时/限流降级，并用 `N4`（合同/发票/简历抽取）讲透字段规则校验 + 低置信度人工复核闭环；`M9` 讲透会话持久化（Redis/MySQL）、滑动窗口与摘要压缩、Token 控费、SSE 增量流式推送、停止生成与断连兜底。
     - `D6` 实演：一页覆盖打字机 SSE 流式（含中断停止）、多轮会话记忆与滑动窗口截断对比、结构化 JSON 抽取与超时降级（默认无真实 API Key 时支持内置离线 Mock 协议演示并在页头明确标注「本地 Mock 模型」，配置 `.env` 中 OpenAI 兼容 Key/BaseURL 后直连真模型，严禁硬编码密钥）。
  2. **`M10` 企业 RAG 知识库（上）：解析、切分与混合检索（2 讲）** + **`M11` 企业 RAG 知识库（下）：重排、引用溯源与前置权限（1 讲）** + **`D7`**（`demos/java-micro-demos/d07-rag-citation-acl`，端口 `18087`）+ **`D8`**（`demos/python-micro-demos/d08_hybrid_eval`，Python 3.12 `uv`，端口 `18088`）：
     - `D7`（Java，中）：**企业知识库一镜双演**——同一界面切换 A/B 角色（如研发 vs 财务/无权角色），A 角色先展示 Top-3 召回原文片段与分数再 SSE 流式带 `[1][2]` 引用作答，B 角色在**检索前权限过滤**阶段被拦下并明确拒答（防越权泄露）。
     - `D8`（Python 3.12 `uv`，小）：**混合检索三列对比 + 20 题评测小台**——Tab 1 同屏三列对比纯向量 / 纯 BM25 / 混合 + RRF（`1/(60+rank)`）召回差异；Tab 2 一键跑 20 题离线评测输出 `Recall@5` / 引用率 / 拒答率。
- **开工前只需读**：本文件 + `AGENTS.md` + `templates/module-template.md` + 已过闸门样板（`M4` / `d03–d05` 与 `demos/java-micro-demos/tools/gen-code-anchors.mjs`）（**禁止扫描无关历史底稿，控费**）。
- **硬要求（沿用 Gate 3A/3B 终版验收标准，自检必跑）**：
  - 课堂实例默认绑定 `127.0.0.1`；严禁硬编码真实 API Key（统一环境变量/OpenAI 兼容协议 + 零 Key 时清晰标注 Mock 模式）；统一响应壳含 `bizCode` 与 `traceId`；坏参数/缺 `Content-Type`/错方法返 `4xx` 绝不返 `500`；`POST /api/reset` 真实复位；
  - 演示页标配「同屏关键代码锚点」（推荐接入 `gen-code-anchors.mjs` 或 Python 等价校验确保 `mismatches=0`，Tab 编号顺序对齐且操作按钮联动到对应推荐/反例 Tab）、不用 raw `innerHTML` 拼服务端文本、414px 窄屏 0 横向溢出；
  - 全部 Mermaid 图经 `mmdc 11.4.2` 校验 0 错（`sequenceDiagram` 开 `autonumber` 时不手写序号）；Java 模块编译打包与 Python `uv` 3.12 实跑全绿；`python 00-roadmap/scripts/verify_v51.py` `EXIT=0`；**完成后更新本文件、各 README 与 `00-roadmap/glossary.md`，停在 `⛔ Gate 3C` 等用户抽审，严禁提前推进 Batch D**。

---

## 6. 交接日志（仅保留最近 5 条关键记录）

| 日期 | 完成内容 | 关键产物 | 验证状态 | 遗留/注意事项 |
| --- | --- | --- | --- | --- |
| 2026-12-07 | **Step 3 · Batch A & `Gate 3A` 里程碑（`b20dd74`）** | `M1–M3` 讲义、`d01-approval-acl/**`、父 `pom.xml`、三份 README/glossary | `mvn package`=0、`mmdc` 7/7、锚点 0 偏差、`verify_v51.py` PASS、`18081` 回归全绿 | 随后经第二轮独立验收查出 7 项工程/口径边界补项 |
| 2026-12-07 | **Batch A 7 项独立验收补项全部回修收口（`68cbccf`）** | `d01`、`01-init.sql`、`M1–M3`、`00-selection-menu.md`、`HANDOFF.md` | `d01 clean package` + 父工程 `compile`=0；锚点 6 Tab / 58 行 0 偏差；`mmdc` 7/7；414px 实测 `414/414` | 已提交收口 commit，放行进入 Batch B |
| 2026-12-07 | **Step 3 · Batch B 初版交付与首轮回修** | `M5–M7`、`d03`/`d04`/`d05`（含 `tools/gen-code-anchors.mjs`）、`02-batch-b.sql`、`demos/infra/README.md` | 三模块打包、MySQL 8.4 独立库、D3 重试/死信与回调事务、D5 百万行与 30 万导出复验通过 | 随后本轮独立审计实跑再抓出 5 组问题（D5 `lastId` 覆盖、D5 旧文案、D4 双写/锁/SCAN、D3 `order_no`/`task_no` 唯一约束、Tab 编号与联动） |
| 2026-12-07 | **Step 3 · Batch B & `Gate 3B` 正式通过（`M5–M7` + `D3–D5`）** | `M5–M7`、`d03`/`d04`/`d05`、`tools/gen-code-anchors.mjs`、`02-batch-b.sql`、`demos/infra/README.md`、三份 README/`glossary.md`/`HANDOFF.md` | 5 模块父工程打包全绿；锚点 **19/19 Tab 逐字一致**；JS 语法 3/3 OK；`mmdc` **9/9 PASS**；`verify_v51.py` PASS；实跑回归 `REVERIFY_FAILURES=0`（D3 唯一索引 409 + 重试/死信 + 回调事务；D4 `finally` 释锁 + 本地原子锁 + `SCAN` + `double-delete`；D5 百万行第 50,001 页 `offset 95ms` vs `keyset 3ms` 同返 `1000001..1000020` + 30 万流式 CSV 完整；三页 414px 均 `414/414` 且 Tab `①–⑥ / ①–⑥ / ①–⑦`） | 已停 D2(18082) 及空闲 Redis/MySQL 容器；已提交 Batch B 里程碑 commit，正式放行进入 **Batch C（`M8–M11` + `D6–D8`）** |
