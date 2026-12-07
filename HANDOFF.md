# HANDOFF.md — 跨 Harness 交接棒（新会话第一必读）

> **交接铁律**：无论你是哪个 Harness（Antigravity / Claude Code / Codex / Cursor 等），**进场先读本文件**（保持极简以省 Token），**结束本轮任务前必须更新本文件**，把进度、实测验证输出与下一棒入口写回仓库。

---

## 1. 当前状态快照

- **当前所处阶段**：**全项目 Step 0–Step 4 已全部交付并收官**——`M0–M16` 共 17 篇讲义（20 课）+ `D1–D10` 共 10 个单场景微 Demo（8 个 Java [JDK 21] + 2 个 Python [Python 3.12]）+ 共享底座 `demos/infra/` + 20 课授课总表 + 零依赖轻量网页文档站 `site/`（20 页 / 49 张 Mermaid 离线渲染）。
- **当前闸门**：**✅ `Gate 4` 已于 2026-12-08 正式通过**，Step 4 最终收官里程碑已提交。
- **最后更新时间**：2026-12-08

---

## 2. 已冻结硬基线（Gate 1 + Gate 2 均已定调，Step 3 严格照此复用）

1. **讲义与教学定位**：共 **20 课**（`M0–M16`，按「总纲 / Java 后端 / AI 与 Agent / 上线与面试」四段顺序推进，**不按周切分**），**以讲逻辑为主 + §0 必写白话术语小抄（首次出现就近注解）+ Mermaid 架构/流转图解（须经 `mmdc` 校验零语法错）+ 15~40 行关键代码锚点 + 跨行业换皮对照 + L1/L2/L3 三层追问与 T3 源码收口**；交付形态为 **轻量网页文档站**（20 页 = 3 篇总览速查 + 17 篇讲义）。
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
- [x] **Step 3 · Batch C 交付（2026-12-07）**：`M8` AI 接入与 `N4` 结构化校验 + `M9` 会话记忆与 SSE + **`D6`**（`d06-spring-ai-sse-mem`，`18086`）+ `M10`/`M11` 企业 RAG 上下篇 + **`D7`**（`d07-rag-citation-acl`，`18087`）+ **`D8`**（`d08_hybrid_eval`，`18088`）→ 已停 **⛔ Gate 3C** 等抽审
- [x] **Gate 3C 回修与技术复验（2026-12-07）**：D6 Spring AI、结构化抽取与停止后继续提问通过；D7 权限、两类拒答、Top-3 与引用条款通过；M8–M11 讲义与演示同步。
- [x] **⛔ Gate 3C 用户抽审（2026-12-07 正式通过）**：独立审计复现的 2 个运行时问题（D6/D7 SSE 接口带 `Accept: text/event-stream` 非法参返 500；D7 流式拒答 `hits` 缺 `reason` 导致界面显示 `undefined` 且未记时间线）及 5 组文案/交互/缓存/残留进程问题全部回修并全量回归通过（`REVERIFY_FAILURES=0`），已提交 Batch C 里程碑 commit，正式放行进入 Batch D。
- [x] **Step 3 · Batch D 交付（2026-12-07，6 整讲 + 2 微 Demo）**：`M12` Tool/MCP + **`D9`**（`d09-tool-mcp-query`，`18089`）+ `M13` Agent 编排与 Python 轻旁路 + **`D10`**（`d10_langgraph_agent`，`18090`）+ `M14` 评测可观测 + `M0` 岗位总览（2021–2023 仅引外部时间线）+ `M15` 部署排错 + `M16` 面试防穿帮总包 → 已停 **⛔ Gate 3D** 等抽审。
- [x] **Batch D 补充实测（2026-12-07）**：`demos/infra` compose 四服务 `healthy` + 端口/中间件连通性核对；`D9`/`D10` 三条/四条路径 + 全部按钮 + 6 Tab 在 414px 逐一点击通过 → 结果已写回本文件与 `M15` §6.1
- [x] **Gate 3D 回修与技术复验（2026-12-07）**：D9 Spring AI 与独立 MCP、参数及错误契约，D10 Java 协同和步数边界已回归通过。M12–M15 与 D8、D6/D7 的关联演示已同步。
- [x] **⛔ Gate 3D 用户抽审（2026-12-08 正式通过，`570169e`）**：独立审计复现的 3 处 `D9` 前端交互缺陷（`'flow'` 死键改 `'ask'`、`NO_TOOL_MATCH` 隐藏旧协议帧并标黄、直接调工具同步协议帧）、`D10` `X-Trace-Id` 格式白名单校验，以及 `M0`/`00-roadmap/README.md` 排期与 P2/砍掉分级对齐、`M14` 演示例题修正已全部回修并通过全量回归（`REVERIFY_FAILURES=0`），已提交 Batch D 里程碑 commit；Step 3 全部 20 课 + 10 微 Demo 正式收官，放行进入 **Step 4**。
- [x] **Step 4 & ⛔ Gate 4（2026-12-08 正式通过，全项目收官）**：按用户要求取消“按周切分”并统一基础约定为 **20 课制**（更新 `AGENTS.md`/`PLAN.md`/`README.md`/`00-selection-menu.md`/`00-gate1-card.md`/`00-roadmap/README.md`/`M0`），移除讲师执行模板、消除“Java/Python 数量与版本号”歧义，交付 20 课授课总表（`00-roadmap/teaching-schedule-20lessons.md`）与零依赖静态网页文档站（`site/`，20 页 / 49 张 Mermaid 原生离线渲染、全站 0 `undefined` 链接、414px 0 溢出）。

---

## 5. 交付维护与按需扩展入口（项目已收官）

- **已正式交付产物**：
  1. **基础约定统一为 20 课制（不按周）**：`AGENTS.md`、`PLAN.md`、`README.md`、`HANDOFF.md`、`00-roadmap/00-selection-menu.md`、`00-roadmap/00-gate1-card.md`、`00-roadmap/README.md`、`00-roadmap/M0-career-map-architecture.md`。
  2. **20 课授课总表**：[`00-roadmap/teaching-schedule-20lessons.md`](./00-roadmap/teaching-schedule-20lessons.md)（1 张 Mermaid 路径图经 `mmdc` 校验通过，含四段比例、第 1–20 课逐课讲义/逻辑/Demo/抽背验收表、3 个阶段检测点、`D1–D10` 端口速查表与演示前检查清单）。
  3. **零依赖轻量网页文档站**：[`site/`](./site/README.md)（`node site/build.mjs` 构建 20 页到 `site/dist/`，自动打包本地 `mermaid.min.js` 支持离线 `file://` 与 `node site/serve.mjs` 本机 `127.0.0.1:18080` 预览）。
- **Gate 4 最终实测证据**：
  - `node site/build.mjs`：`20 pages, 49 Mermaid diagrams, offlineMermaid=bundled`；全站 20 页 `badLinksCount=0`、`leakedTokens=[]`、`badVersionPh=[]`、`hasLecturerTemplate=false`；
  - `mmdc 11.4.2` 校验 `teaching-schedule-20lessons.md`：1/1 PASS；`python 00-roadmap/scripts/verify_v51.py`：`EXIT=0`；Java + Python 代码锚点校验全部 `mismatches=0`；
  - 无头 Edge CDP 全站实测：20/20 页、49/49 SVG 0 错、414px 20/20 0 溢出、搜索/跨文档跳转/暗亮切换/放大弹窗/`file://` 离线全通、HTTP 安全边界校验通过、零 Console/Runtime/Network 报错。
- **后续可选动作**：
  - 每次修订讲义 Markdown 后，运行 `node site/build.mjs` 即可同步刷新 `site/dist/`；如需打印版按 [`site/README.md`](./site/README.md) 用 `pandoc` 导出；
  - 课后增值选修 `M17`（多租户隔离）与 `M18`（受限问数 ChatBI）按需后续单开支线补写，不影响当前 20 课主线闭环。

---

## 6. 交接日志（仅保留最近 5 条关键记录）

| 日期 | 完成内容 | 关键产物 | 验证状态 | 遗留/注意事项 |
| --- | --- | --- | --- | --- |
| 2026-12-07 | **Step 3 · Batch D 初版交付（`M0`/`M12–M16` + `D9`/`D10`）** | `M0`/`M12–M16`、`d09-tool-mcp-query`、`d10_langgraph_agent`、`gen_code_anchors.py`（多模块）、`pom.xml`、五份 README/`glossary.md` | 首次打包与主链路跑通，`mmdc` 18/18 PASS，进入 Gate 3D 评审 | 发现 D9 MCP/Spring AI 细节与 D10 协同边界待补强 |
| 2026-12-07 | **Batch D 补充实测：compose 底座 + 414px 逐按钮核对** | `demos/infra/docker-compose.yml`（实测验证）、`M15` §6.1 | `docker compose up -d` 4/4 `healthy`（MySQL/Redis/RabbitMQ/pgvector 5 端口齐备），记录旧卷不重跑 init 坑与补跑方案 | 四容器与临时演示服务已停 |
| 2026-12-07 | **Gate 3D 第一轮回修与联调复验** | `D9/D10`、`D6/D7/D8`、`M12–M15`、`HANDOFF.md` | D9 独立 `/mcp` Streamable HTTP + Spring AI 工具回填夹具、D9→D10 Java 协同与降级、D6/D7 `X-Accel-Buffering: no` 与 Nginx 回归、D8 误拒答率 `0/16` 全部跑通 | 进入最终独立验收 |
| 2026-12-08 | **⛔ Gate 3D 独立验收收口并正式通过（`570169e`）** | `D9` `index.html`、`D10` `app.py`/`code-anchors.js`、`M0`/`00-roadmap/README.md`/`M14`、四份目录 README、`HANDOFF.md` | 修复 D9 `'flow'→'ask'` 死键、`NO_TOOL_MATCH` 清旧帧+warn 样式、直接调工具同步协议帧；D10 `X-Trace-Id` 字符白名单；M0/README 对齐排期及 P2/砍掉边界；M14 修正向量空例题 `Q07`；8 模块编译 + D9 打包、Java/Py 锚点全 0 偏差、`mmdc` 18/18、`verify_v51.py` EXIT=0、实启回归 + 414px `REVERIFY_FAILURES=0` | 测试端口 `18086–18090` 全释放；已提交 Batch D 里程碑，Step 3 全部收官 |
| 2026-12-08 | **Step 4 & ⛔ Gate 4 正式通过并收官** | `teaching-schedule-20lessons.md`、`site/{build,serve}.mjs`/`app.js`/`style.css`/`README.md`、`.gitignore`、`AGENTS.md`/`PLAN.md`/`README.md`/`M0`/`00-selection-menu.md`/`00-gate1-card.md`/`00-roadmap/README.md`/`HANDOFF.md` | 统一改为 20 课制（不按周）、移除讲师执行模板、消除“Java/Python 数量与版本号”歧义；修复 `app.js` Mermaid SVG 解析与 `build.mjs` 行内代码链接 `undefined` 缺陷；`node site/build.mjs` 产出 20 页/49 图；无头 Edge 实测 20/20 页 `undefined` 链接=0、49/49 SVG 0 错、414px 20/20 0 溢出、`verify_v51.py` EXIT=0 | 预览服务已停、端口 `18080` 已释放；已提交 Step 4 最终收官 commit，全项目闭环完成 |
