# HANDOFF.md — 跨 Harness 交接棒（新会话第一必读）

> **交接铁律**：无论你是哪个 Harness（Antigravity / Claude Code / Codex / Cursor 等），**进场先读本文件**（保持极简以省 Token），**结束本轮任务前必须更新本文件**，把进度、实测验证输出与下一棒入口写回仓库。

---

## 1. 当前状态快照

- **当前所处阶段**：**全项目 Step 0–Step 4 已全部交付并收官**——`M0–M16` 共 17 篇讲义（20 课）+ `D1–D10` 共 10 个单场景微 Demo（8 个 Java [JDK 21] + 2 个 Python [Python 3.12]）+ 共享底座 `demos/infra/` + 20 课授课总表 + 零依赖轻量网页文档站 `site/`（20 页；2026-12-09 讲义改写后重建为 **60 张 Mermaid** 离线渲染）。
- **当前闸门**：**✅ `Gate 4` 已于 2026-12-08 正式通过**，Step 4 最终收官里程碑已提交。
- **下一棒入口**：全套 20 课讲义改写（`52a4b00`）、`M15 §5.2.1` 双 MySQL 实例误删恢复复现（`2b48381`，`replay_restore_check.sh` 28/28）及 GitHub Public 建仓/Pages/学生离线包发布均已实测完成，工作区干净，可直接授课或向学生分发（见 [`docs/student-distribution.md`](./docs/student-distribution.md)）。改写范围与验收口径留档见 [交接文档](./docs/plans/2026-12-09-curriculum-rewrite.md)。
- **最后更新时间**：2026-12-14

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
- [x] **最终版回修（2026-12-08）**。随仓库提供固定版本 Mermaid，修复 M15 §6.1 跳转，校准第 6 课的三种库存扣减指标，将 D1/D2 的 9 个同屏页签纳入源码锚点生成和校验。
- [x] **架构场景覆盖复审（2026-12-09）**。已对照第一轮原始 JD、Step 1 调研、Gate 1 清单、课表、讲义及演示实现。结果与后续入口见 §6。
- [x] **全课程能力缺口补调研（2026-12-09）**。按接口联调、数据与任务、线上运行、发布恢复、AI 权限与知识更新复审 20 课。结果见 §6。
- [x] **完成最终改写建议（2026-12-09）**。已核对 20 课与现有演示映射。建议用订单链串联第 2–10、19–20 课，优先补接口回归、事务与并发、消息补发、任务恢复和数据库诊断。M7 正文补读写分离、冷热迁移与回查、分库分表选型。M15 用双实例故障把入口、应用、队列和数据库联系起来。第 11–18 课在企业知识库、文档抽取和客服案例中补撤权、工具业务授权与回归。后续实施从改写 M1/M4/M5/M7/M15 的课堂主案例与验收题开始，再同步课表、总纲和 M16。
- [x] **讲义改写交接已备齐（2026-12-09）**。交接文档的 28 处本地链接、14 个关键覆盖词和提示词代码块已核对。
- [x] **执行讲义改写与验收（2026-12-09）**。按交接文档完成 M1/M4/M5/M7/M15 优先改写，并同步 M0/M3/M6/M10/M11/M12/M16、20 课总表与术语表（新增 17 个词条）。保留工作区原有回修（D1/D2 代码与页面、`site/` 构建修复、`.gitignore`），未改 `D9` 源码、页面、配置与锚点。实测与推演已分开标注，证据见 §6 最新一行。
- [x] **补做验收（2026-12-09）**：`demos/infra` 起 Redis 后重跑 `D2` 三种扣减（100 并发 / 10 件，两轮数字一致）；无头 Edge 在 414×896 下逐页打开 20 页，60/60 张图渲染、0 页面横向溢出。证据见 §6.1-A 与 §6.1-C。
- [x] **独立审阅改写稿（2026-12-09）**。覆盖与文档站通过，发现待回修的技术口径与演示脚本。复验和回修清单见 §6.2。
- [x] **按 §6.2 回修并复验（2026-12-09）**：M5 发布确认三条件与任务四态、M7 归档条件删除与三条瓶颈判定、M1 重置+坏 JSON+三核对回归、M4 快照建立时点、M15 回放截止点与合法写入补放、M10/M11 回归题标生产口径，课表/术语表/站点说明同步。实测 D1 脚本连跑两轮各 27/27 且输出 diff 为空、D3 三次投递两次重试入模拟死信、Mermaid 15/15、构建 20 页 / 60 图、离线站 0 溢出 0 坏链。逐项对照见 §6.2，技术边界复验见 §6.3 / §6.4。
- [x] **独立复验首轮回修（2026-12-09）**。D1 两轮、D3 模拟死信、冻结清单和离线站点通过。§6.3 记录了技术示例中仍需修正的边界。
- [x] **修正 §6.3 并复验（2026-12-09）**。任务接管和归档条件样例通过，4 张修改图与 20 页离线站点复验通过。详见 §6.4。
- [x] **已提交全部改写、实测补证与收尾口径同步（2026-12-09 / 2026-12-13）**：`52a4b00`（20 课改写与离线站）、`2b48381`（`M15 §5.2.1` 双 MySQL 误删恢复 28/28），以及本轮 `HANDOFF.md` 与 `teaching-schedule-20lessons.md` 收尾口径对齐与 `site/dist/` 重建。

---

## 5. 交付维护与按需扩展入口（项目已收官）

- **已正式交付产物**：
  1. **基础约定统一为 20 课制（不按周）**：`AGENTS.md`、`PLAN.md`、`README.md`、`HANDOFF.md`、`00-roadmap/00-selection-menu.md`、`00-roadmap/00-gate1-card.md`、`00-roadmap/README.md`、`00-roadmap/M0-career-map-architecture.md`。
  2. **20 课授课总表**：[`00-roadmap/teaching-schedule-20lessons.md`](./00-roadmap/teaching-schedule-20lessons.md)（1 张 Mermaid 路径图经 `mmdc` 校验通过，含四段比例、第 1–20 课逐课讲义/逻辑/Demo/抽背验收表、3 个阶段检测点、`D1–D10` 端口速查表与演示前检查清单）。
  3. **零依赖轻量网页文档站**：[`site/`](./site/README.md)（`node site/build.mjs` 将 20 页、仓库随附的 Mermaid `11.17.2` 和许可证打包到 `site/dist/`，支持离线 `file://` 与 `node site/serve.mjs` 本机 `127.0.0.1:18080` 预览）。分发时交付完整 `site/dist/` 目录。
- **Gate 4 最终实测证据（历史快照，图数为当时的 49；2026-12-09 改写后重建为 60）**：
  - `node site/build.mjs`：`20 pages, 49 Mermaid diagrams, offlineMermaid=bundled`；全站 20 页 `badLinksCount=0`、`leakedTokens=[]`、`badVersionPh=[]`、`hasLecturerTemplate=false`；
  - `mmdc 11.4.2` 校验 `teaching-schedule-20lessons.md`：1/1 PASS；`python 00-roadmap/scripts/verify_v51.py`：`EXIT=0`；Java + Python 代码锚点校验全部 `mismatches=0`；
  - 无头 Edge CDP 全站实测：20/20 页、49/49 SVG 0 错、414px 20/20 0 溢出、搜索/跨文档跳转/暗亮切换/放大弹窗/`file://` 离线全通、HTTP 安全边界校验通过、零 Console/Runtime/Network 报错。
- [x] **最终版独立复核（2026-12-08，提交 `806c4d5`）**。课表第 1–20 课完整，17 份讲义各有至少 2 张图。10 个 Demo 页面与本地核心场景完成冒烟验证，包括 D7 权限隔离、D8 20 题评测、D9→D10 联动、D10 审批恢复及步数护栏。发现离线引擎依赖缓存、M15 小节跳转、第 6 课指标表述及 D1/D2 手工源码锚点偏差。
- [x] **最终版回修复验（2026-12-08）**。无依赖缓存的副本构建为 `offlineMermaid=bundled`。Chrome 414px 断网打开 20 页并渲染 49/49 张图。HTTP 预览、搜索、切主题、放大和课表跳转到 M15 §6.1 均通过。8 个 Java 模块离线打包，Java/Python 共 10 个 Demo 的同屏锚点校验、`verify_v51.py`、Compose 配置检查均通过。
  - D1/D2 在 414px 下逐页签核对，9 个页签的源码、文件名与行号一致，每个页签高亮 5–11 行。D1 三角色可见单据为 2/3/4 张，跨部门审批返回 `403 SCOPE_DENIED` 并留痕。
  - D2 接临时 Redis 7.4 后实测 100 并发抢 10 件。按「扣减成功、超卖、`dbWrites`」记，无锁为 `100/90/100`，SQL 条件更新为 `10/0/100`，Redis 预扣为 `10/0/10`。临时 Redis 与 Demo 进程已退出。
- **后续可选动作**：
  - 每次修订讲义 Markdown 后，运行 `node site/build.mjs` 即可同步刷新 `site/dist/`；如需打印版按 [`site/README.md`](./site/README.md) 用 `pandoc` 导出；
  - 课后增值选修 `M17`（多租户隔离）与 `M18`（受限问数 ChatBI）按需后续单开支线补写，不影响当前 20 课主线闭环。

---

## 6. 交接日志（按时间倒序，最近的在上）

| 日期 | 完成内容 | 关键产物 | 验证状态 | 遗留/注意事项 |
| --- | --- | --- | --- | --- |
| 2026-12-14 | **优化 Zensical 宽表格横向平滑滚动与首列吸顶** | [`site-assets/extra.css`](./site-assets/extra.css)（4/5/6 列宽表固定合理总宽触发容器横移、表头不折行、短行内代码不断词、6 列表桌面首列 `position: sticky` 吸顶、移动端保持纯横向滑动） | `python tools/build_site.py` + `zensical build --strict --clean` 0 issues；无头 Edge 实测 6 列表 `clientWidth=720 / scrollWidth=1612 / maxScroll=892`、`pageOverflow=false`、414px 移动端 `414/414` 0 溢出，横向滚动前后截图目视验收通过 | 推送后由 `pages.yml` 自动更新线上站点 |
| 2026-12-14 | **GitHub Pages 迁移至 Zensical（对齐三门主力课）并同源托管 Mermaid** | `zensical.toml`（`variant="classic"`、`primary="indigo"`、Unicode TOC slugify + Mermaid custom_fences）、`requirements-docs.txt`（锁 `zensical==0.0.64`）、`tools/build_site.py`（含 `--self-test` 夹具、22 页白名单拼装与站内/GitHub 链接改写）、`overrides/main.html`（同源 `mermaid.min.js` 置于 `bundle.js` 之前，零 `unpkg` 外网依赖）、`site-assets/extra.css`、更新 `.github/workflows/pages.yml`、`docs/student-distribution.md`（干净直达 URL）与 `README.md`；离线双击版 `site/` 亦同步升级为暖纸亮色主题 | `python tools/build_site.py --self-test` 22/22 PASS；`zensical build --strict --clean` 0 issues；无头 Edge 实测 22/22 页、60/60 张 Mermaid 图全部渲染、0 `unpkg` 请求、0 404、0 Runtime 报错、414px 0 溢出；GitHub Actions Run `49202859810`（build 9s + deploy 10s）全绿；线上 9 个 Zensical 页面与静态资源全 HTTP 200 | 在线 Pages 由 Zensical 托管（`site-src/`、`site-out/` 已入 `.gitignore`）；断网离线双击包仍由 `node site/build.mjs`（`site/dist/`）产出 |
| 2026-12-14 | **GitHub 公开建仓、Pages 在线站上线、学生分发包/提示词与 MIT 许可证交付** | 公开仓库 `https://github.com/whitsats/Project-models`（`master`）、`LICENSE`（MIT，`Copyright (c) 2026 whitsats`）、`.github/workflows/pages.yml`、在线讲义站 `https://whitsats.github.io/Project-models/`、Release `v1.0.0` 离线包 `project-models-student-docs-v1.0.0.zip`（1,667 KB）、[`docs/student-distribution.md`](./docs/student-distribution.md)、`README.md` | 公开前扫描 0 明文密钥/0 邮箱/0 本机路径、`raw-jds` 仅含 README；`node site/build.mjs` → 20 页 / 60 图、`verify_v51.py` EXIT=0、`git diff --check` 0；Pages 工作流 Run `49197470392`（build 18s + deploy 11s）全绿；线上 9 个分发链接实测全返回 HTTP 200、首页标题匹配；GitHub 识别许可证为 `MIT` | 首次推仓库因新库未开 Pages 报错，已通过 `gh api -X POST repos/whitsats/Project-models/pages -f build_type=workflow` 开启并重跑通过 |
| 2026-12-13 | **收尾口径同步与全项复验** | `HANDOFF.md`、`00-roadmap/teaching-schedule-20lessons.md`（同步第 1/15/19 课最新改写与 `M15 §5.2.1` 实测口径）、重建 `site/dist/` | `verify_v51.py` EXIT=0、`check_task_lease.py` 16/16、10 个 Demo 源码锚点全 0 偏差、`mmdc` 校验课表 1/1 PASS、`node site/build.mjs` → 20 页 / 60 图（0 坏链 / 0 `undefined`）、`git diff --check` 0 | 全部提交收官，工作区干净，可直接授课与分发 `site/dist/` |
| 2026-12-09 | **补做 `M15` §5.2 误删恢复最小复现（第二个 MySQL 实例，`2b48381`）** | `M15` §5.2（新增 §5.2.1 实测小节）、`M15` §6.1 表格、**新增 `demos/infra/scripts/replay_restore_check.sh`**、本文件 | 起 `demos-mysql`（binlog 开）+ 第二个容器 `demos-mysql-restore`（`--skip-log-bin`），`bash demos/infra/scripts/replay_restore_check.sh` → `SUMMARY passed=28/28`、退出码 0，连跑两轮一致。本次运行：备份点 `binlog.000014:158`；误删事务起点 `# at 237`、DELETE 事件 `# at 322`（该事务含 2 条 DELETE）；回放到事务起点后新实例订单 `1,2,3`（订单 2 还在，订单 4 与支付 104 未出现）；**反例**不定位位置、整体回放误删文件 → 订单 2 又被删（`1,3`）；重做恢复后补放 T3 → `1,2,3,4`、支付流水 4 行、金额 100.00；对账行数 `4 = 3 + 1`、金额 `10000 = 8000 + 2000` 分、逐单核对 0 条金额不符、0 条孤立流水。脚本只建 `replay_demo` 库，结束自删，无残留库 | 已提交 `2b48381`。`M15` 的双实例分流 / 被动摘除 / 会话共享 / 滚动发布、§5.1 发布回滚与 RPO/RTO 仍为推演；`M7` 三条路径与 `M5` 导出断点续跑仍为推演 |
| 2026-12-09 | **提交前对最终工作树认证复跑** | 本文件（只补记录，未改讲义） | 从当前磁盘状态重跑：`mvn -pl d01-approval-acl,d03-idempotency-mq -am package` → `BUILD SUCCESS`；D1 连跑两轮各 `SUMMARY passed=27/27`、退出码 0、两轮输出 `diff` 为空；D3 两例 → `applied=1, retried=1, deadLettered=false` 与 `failed=3, retried=2, deadLettered=true, applied=0`（事件 `RETRY, RETRY, DEAD_LETTER`）；`git diff --check` 0；`verify_v51.py` EXIT=0；`node site/build.mjs` → 20 页 / 60 图；`mmdc 11.4.2` 15/15 退出 0；`check_task_lease.py` 16/16；离线 `file://` 20 页：60/60 SVG、0 横向溢出、0 坏链、0 运行时错、20 个标题齐全、0 路由落空；D9 的 `git status` / `git diff` / `git diff --cached` 均为空 | 工作区**未提交**（HEAD `806c4d5`，`git rev-list --count 806c4d5..HEAD` = 0），提交待用户确认。导出断点续跑、`M7` 三条扩展路径、`M15` 回放补写仍为推演 |
| 2026-12-09 | **按 §6.2 回修七类项并独立复跑验收** | `M5` §2.4 / §5 / §6、`M7` §2.4 / §6、`M1` §4（改为引用仓库脚本）、`M4` §2.5、`M15` §5.2、`M10` / `M11` 回归题、课表第 2/8 课、`glossary.md`（+4 词条）、`README.md`、`site/README.md`、**新增 `demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py` 与 `00-roadmap/scripts/check_task_lease.py`**、本文件 | D1 脚本连跑两轮，各 `SUMMARY passed=27/27`、退出码 0，两轮输出 `diff` 为空；逐例覆盖重置、`401`、`403 ROLE_DENIED`、`403 SCOPE_DENIED`、`200`、`409 STATE_ILLEGAL`、坏 JSON `400`、缺 `Content-Type` `415`，并断言主管可见 `[1,2,4]`、财务可见 `[1,2,3,4]` 与审计序列；D3 对照跑两例：1 次失败 → `applied=1, retried=1, deadLettered=false`，3 次投递全失败 → `failed=3, retried=2, deadLettered=true, applied=0`，事件为 `RETRY, RETRY, DEAD_LETTER`；`mmdc 11.4.2` 改动的 15 篇 15/15 退出 0；`check_task_lease.py` → 16/16；`node site/build.mjs` → 20 页 / 60 图；`verify_v51.py` EXIT=0；`git diff --check` 0；离线 `file://` 20 页：60/60 SVG、0 横向溢出、0 坏链、0 运行时错、0 路由落空 | 工作区**未提交**（HEAD 仍 `806c4d5`），等用户看完复验结果再确认。导出断点续跑、`M7` 三条扩展路径、`M15` 回放补写仍为推演；`D9` 零改动（`git status` / `git diff` / 未跟踪文件三处均为空） |
| 2026-12-09 | **补做两项验收（D2 复跑 + 20 页 414px 逐页复核）** | `HANDOFF.md`（本轮只改本文件） | `demos/infra` Redis `PONG`、容器 `healthy`；`D2` 100 并发 / 10 件跑两轮：无锁 `100/90/100`、条件更新 `10/0/100`、Redis 预扣 `10/0/10`，`failed=0`；无头 Edge 414×896 全站 20 页：`scrollWidth=clientWidth=414`、0 页面溢出、60/60 SVG、0 图错、0 Console/Runtime 报错 | 工作区**未提交**（HEAD 仍为 `806c4d5`）。D9 独立 MCP 握手仍未复测。Redis 容器与 `D2` 进程已退出 |
| 2026-12-09 | **20 课讲义改写执行与验收** | `M1`（新增接口契约与 6 条回归用例、前后兼容）、`M4`（新增双事务可见性/写冲突时序、三种排队诊断）、`M5`（新增本地消息表六步时序、待发/队列积压判别、两道任务恢复题）、`M7`（新增读写分离/冷热迁移/分库分表三条路径）、`M12`（新增行级订单隔离双分支 Mermaid 与三道闸门）、`M15`（新增双实例拓扑与故障摘除、微服务拆分判据、回滚/恢复流程图、五类信号定位演练）、`M3`（订单/明细/支付三表建模图与主键/唯一键对照）、`M6`（从库延迟这第二个旧值来源）、`M0`（订单主线导读图 + P1/P2 去歧义）、`M10/M11`（旧条款与撤权回归题）、`M16`（结课答辩与实题演练）、`teaching-schedule-20lessons.md`（第 2/5/6/8/10/16/19/20 课同步；第 5 课 `409 INVALID_STATE` 修正为实测的 `409 STATE_ILLEGAL`）、`glossary.md`（新增 17 词条） | **三类证据已分级，详见 §6.1**（A 实跑观测 / B 讲义推演 / C 未验证与下一步）。复跑输出：`git diff --check` 退出 0；`verify_v51.py` → `PASS: v5.1 冻结清单…全部通过`，EXIT=0；`node site/build.mjs` → `BUILT site/dist: 20 pages, 60 Mermaid diagrams, offlineMermaid=bundled`；`mmdc 11.4.2` → `Found 47 mermaid charts`，47/47 导出成功、EXIT=0；`data.js` 20 文档 / 0 坏链接 / 0 坏锚点 / 0 `undefined` | 工作区**未提交**（HEAD 仍为 `806c4d5`）。下一步验证清单见 §6.1-C。`site/` 预览服务留在 `127.0.0.1:18080` |
| 2026-12-08 | **Step 4 & ⛔ Gate 4 正式通过并收官** | `teaching-schedule-20lessons.md`、`site/{build,serve}.mjs`/`app.js`/`style.css`/`README.md`、`.gitignore`、`AGENTS.md`/`PLAN.md`/`README.md`/`M0`/`00-selection-menu.md`/`00-gate1-card.md`/`00-roadmap/README.md`/`HANDOFF.md` | 统一改为 20 课制（不按周）、移除讲师执行模板、消除“Java/Python 数量与版本号”歧义；修复 `app.js` Mermaid SVG 解析与 `build.mjs` 行内代码链接 `undefined` 缺陷；`node site/build.mjs` 产出 20 页/49 图；无头 Edge 实测 20/20 页 `undefined` 链接=0、49/49 SVG 0 错、414px 20/20 0 溢出、`verify_v51.py` EXIT=0 | 预览服务已停、端口 `18080` 已释放；已提交 Step 4 最终收官 commit，全项目闭环完成 |
| 2026-12-08 | **最终版独立复核（`806c4d5`）** | 20 课总表、`site/`、`D1–D10` | 17 份讲义、20 页与 10 个 Demo 冒烟通过。有缓存 49/49 张图正常，空缓存断网 0/49 | 当轮发现的四项问题已在后续回修 |
| 2026-12-08 | **最终版四项回修** | `site/vendor/`、授课总表和 M15、D1/D2 生成锚点 | 空缓存断网 20 页、49/49 张图，M15 小节跳转正常，10 个 Demo 锚点及 8 个 Java 打包通过，D1/D2 九个页签和 Redis 预扣实测通过 | 学生分发时打包完整 `site/dist/` |
| 2026-12-09 | **架构场景覆盖复审** | 本文件、[技术栈底稿](./00-roadmap/research/03-job-jd-techstack-2021-2026.md)、[Gate 1 清单](./00-roadmap/00-selection-menu.md)、M0/M4/M5/M7/M9/M15/M16 | 第一轮沿用原筛选与去重口径复算 2,260 条（初级 913、中高级 1,347）。旧「分布式/集群」567 条只匹配「分布式」；旧「高并发/性能优化」948 条含「高可用」与性能优化词，单独匹配「高并发」389 条。补扫服务器集群与负载均衡相关词 49 条、明确读写分离 21 条、冷热分层或归档 3 条，均为词面命中。D2 有库存竞争对照；D3 消息重投与死信由程序模拟；M15 用单上游；M7 的从库只出现在导出兜底，M9 的冷热示例限于会话。 | 如进入补讲，先以 `A1` 订单从模块化单体演进为案例，在 M15 串联多实例和故障摘除，回链 M4/M5 的流量与一致性，以及 M7 的读写分离、冷热归档与分片选择。微服务仍按 P1 拆分边界，分库分表与分布式事务按 P2 认知。当前交付为原始资料与静态覆盖审阅。 |
| 2026-12-09 | **全课程能力缺口补调研** | 第一轮 Java/后端原始 JD、20 课总表、相关讲义及官方工程资料 | 从 `zl-01-java` 和 `zl-02-backend` 取有效全文，按公司/岗位名/城市去重，按原词表筛除非开发、算法及研究标题，得 1,799 条（初级 672）。检索标题、正文、技能字段，初级样本中测试 172、接口契约/联调 115、SQL/索引优化 116、可观测/排障 61、CI/CD 与发布 28、定时调度 18，均为词面命中。讲义核对确认，M1/D1 已有接口演示，M15 已有排错及有限重试，M10/M11 已有增量、下架与失效，M12/M13 已有只读白名单和人工审批。 | 如进入修订，先合并此前场景清单。优先补 M1/D1 的接口契约与回归验证、M4/M7 的数据建模及事务可见性、M5/M7 的任务重启恢复、M15 的告警到定位到恢复验证。发布回滚与数据恢复安排边界案例，AI 补撤权时序和按业务身份授权的回归题。 |

### 6.1 本轮证据分级（2026-12-09 讲义改写）

> 铁律：**没有在本机观察到的东西，不能写成“实测”**。三类别混写，下一棒会误判。

#### A. 实跑观测值（本轮亲手跑出，可重跑）

| Demo | 怎么跑 | 实际观测 |
| --- | --- | --- |
| `D1` | `java -jar d01-approval-acl.jar`；`python demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py` 连跑 2 轮（脚本每轮先 `POST /api/reset`） | 两轮均 `SUMMARY passed=27/27`、退出码 `0`，两轮输出 `diff` 为空。逐例：`reset 200 OK`（4 张单）、`401 UNAUTHENTICATED`、`403 ROLE_DENIED`（#1 仍 `PENDING`）、`403 SCOPE_DENIED`（#3 仍 `PENDING`）、`200 OK`（#1 → `APPROVED`）、`409 STATE_ILLEGAL`、坏 JSON `400 BAD_JSON`（#2 仍 `PENDING`）、缺 `Content-Type` `415 UNSUPPORTED_MEDIA_TYPE`；行级可见性断言主管 `1002` 为 `[1,2,4]`、财务 `1003` 为 `[1,2,3,4]`（#3 属市场部，主管看不到是真实行为）；审计序列 `[(1,APPROVE,DENIED),(1,APPROVE,SUCCESS),(3,APPROVE,DENIED),(1,APPROVE,DENIED),(0,RESET,SUCCESS)]` |
| `D2` | `cd demos/infra && docker compose up -d redis`；`java -jar d02-inventory-oversell.jar`；`curl "http://127.0.0.1:18082/api/run?mode=naive\|condition\|redis&workers=100&stock=10"`，每种模式跑 2 轮 | 100 并发 / 10 件：无锁 `success=100, soldOut=0, oversold=90, dbWrites=100`，终值库存 `9` 与 `6`（丢更新，不是 0）；条件更新 `success=10, soldOut=90, oversold=0, dbWrites=100`，终值 `0`；Redis 预扣 `success=10, soldOut=90, oversold=0, dbWrites=10`，终值 `0`。三模式 `failed=0`，`/api/state` 返回 `redisReady=true`，两轮数字一致 |
| `D3` | `java -jar d03-idempotency-mq.jar`，curl 下单 / 回调 / 重投 | 同 `idemKey` 下单 3 次 → `created=true/false/false`（只有 1 张单）；同回调键重推 3 次 → `duplicate=false/true/true`；同 `msgId` 投 5 次 → `received=5, applied=1, duplicated=4, applyCount=1`。**2026-12-09 补跑死信路径**：`times=3, failuresBeforeSuccess=3` → `failed=3, retried=2, deadLettered=true, applied=0`，事件为 `RETRY → RETRY → DEAD_LETTER`；同一消息改为 1 次失败 → `failed=1, retried=1, deadLettered=false, applied=1` |
| `D5` | `java -jar d05-deep-paging-export.jar`，curl `/api/paging` | 第 50,001 页：OFFSET `ms=70`、Keyset `ms=2`；两者同为 `firstId=1000001`、`lastId=1000020` |
| `M15` 误删恢复 | 起 `demos-mysql` + 第二个实例 `demos-mysql-restore`（`--skip-log-bin`）；`bash demos/infra/scripts/replay_restore_check.sh` | `SUMMARY passed=28/28`、退出码 0，连跑两轮一致。备份点 `binlog.000014:158`；误删事务起点 `# at 237` / DELETE `# at 322`；回放到 237 后新实例 `1,2,3`（订单 2 还在、订单 4 未补）；不定位直接回放误删文件 → 订单 2 又被删（`1,3`）；补放 T3 后 `1,2,3,4`、支付 4 行、金额 100.00；对账 `4 = 3 + 1`、`10000 = 8000 + 2000` 分、0 条金额不符、0 条孤立流水。顺带查明：MySQL 8.4 已移除 `SHOW MASTER STATUS`（改用 `SHOW BINARY LOG STATUS`），`mysql:8.4` 镜像不带 `mysqlbinlog` |
| `D9` | `java -jar d09-tool-mcp-query.jar`，curl `/api/tool` | `query_order` → `200`；`update_order_amount` → `403 WRITE_BLOCKED`；`delete_order` → `403 TOOL_NOT_ALLOWED`；`orderId` 传数字 → `400 BAD_TOOL_ARGS`（轨迹停在 `SCHEMA`） |

#### B. 讲义推演项（有图、有判据、有验收口径，但本轮没有能观察到它的 Demo）

- `M15`：双实例分流、被动故障摘除（`max_fails` / `fail_timeout`）、会话共享、滚动发布。
- `M7`：读写分离与复制延迟、冷热迁移与单条回迁、分库分表与跨分片代价。
- `M15` §5.1：发布回滚与 RPO / RTO 取舍（§5.2 的误删恢复链路已于 2026-12-09 跑通，见 §5.2.1 与 §6.1-A 表）。
- `M12` §2.4：行级订单隔离五步与有权/无权双分支。五步为：① 服务端从已验证登录态取 `userId`；② LLM 只提供 `orderNo` / `orderId` 等业务参数；③ 服务端注入已验证身份并按角色/部门算可见范围；④ 查询同时约束订单号与访问范围（范围进 `WHERE`）；⑤ 只把授权结果回填给模型。同一个 `orderNo` 画两条分支：在范围内返回 1 行并作答，越界返回 0 行并回“不可见”，复用第 4 课 `D1` 的经验。`D9` 不含登录态与订单归属，**用 `D1` 的 `403 ROLE_DENIED` / `SCOPE_DENIED` 作证，不在 D9 页面上演**。
- `M5` §2.4：待发积压 vs 队列积压的监控口径；`D3` 的重试与死信是程序模拟，不是真实 broker。
- `M4` §2.5 / §5-5：事务可见性、连接池与行锁指标；`D2` 只观测扣减结果与 `dbWrites`。

#### C. 未验证项与下一步验证建议

1. **`D2` 已补跑（2026-12-09）**：用 `demos/infra` 的 Redis 跑 100 并发 / 10 件，两轮数字一致，见 §6.1-A 的 `D2` 行。`M4` 沿用的 2026-12-07 记录（`100/90/100`、`10/0/100`、`10/0/10`）已复现。
2. **414px 已逐页跑完（2026-12-09）**：20/20 页在 414×896 移动视口下 `scrollWidth = clientWidth = 414`，页面横向溢出 0 处；60/60 张 Mermaid 图渲染成 SVG，`.mermaid-err` 0 个，Console/Runtime 报错 0 条。宽表仍在 `.table-wrap` 内横向滚动，不计为页面溢出。
3. 初次改写验收只测了 `D9 /api/tool`。独立 MCP 客户端握手已于 §6.2 补测通过。
4. **推演项不能当实测讲**。若要写进简历，按 `M16` §3.4 的“样板做过 / 生产推演”口径标注。
5. 若要补证推演：可在本机加一个只读从库或第二实例做最小复现，再补 `M7` / `M15` 的观测值。
6. **§6.2 回修后本轮已实测的项**：`D1` 用仓库脚本连跑两轮（各 27/27，含重置、坏 JSON、缺 `Content-Type`、单据状态、行级可见性与审计序列），`D3` 两例对照（1 次失败即成功 / 三次投递两次重试入模拟死信）。`M15` 误删回放与合法写入补放已于 2026-12-09 用第二个 MySQL 实例跑通（`replay_restore_check.sh`，28/28），不再算推演。**仍为推演**：`M5` 导出断点续跑、`M7` 读写分离 / 冷热迁移 / 分库分表与 D5 的执行计划计数。不要把这几条写成“实测”。

#### D. 本轮实际改动文件（以 `git status --short` 为准）

- **本轮改写（15 个）**：`M0`、`M1`、`M3`、`M4`、`M5`、`M6`、`M7`、`M10`、`M11`、`M12`、`M15`、`M16`、`00-roadmap/teaching-schedule-20lessons.md`、`00-roadmap/glossary.md`、`HANDOFF.md`。
- **新增脚本（本轮）**：`demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py`（M1 §4 引用的两轮回归脚本，每轮先重置，27 条断言）；`00-roadmap/scripts/check_task_lease.py`（M5 租约条件与 M7 归档切换的 SQLite 内存样例，16 条断言）；`demos/infra/scripts/replay_restore_check.sh`（M15 §5.2 误删恢复：两实例 + 备份 + 位置回放 + 补写 + 对账，28 条断言，2026-12-09 补）。
- **上轮保留回修（非本轮）**：`M2`、`README.md`、`demos/README.md`、`.gitignore`、`d01-approval-acl` 的 6 个 Java 文件与 `index.html`、`d02-inventory-oversell` 的 `InventoryService.java` 与 `index.html`、`tools/gen-code-anchors.mjs`、`site/{README.md,app.js,build.mjs}`，以及未跟踪的 `d01/d02 static/code-anchors.js`、`docs/`、`site/vendor/`。
- **`D9` 的代码、页面（`index.html`）、配置与同屏锚点零改动**：`git status --short | grep -i d09` 与 `git diff --name-only | grep -i d09` 都为空。
- **未创建 commit**：`git log --oneline -1` 仍为 `806c4d5`。

### 6.2 独立审阅与首轮回修（2026-12-09，后续复验见 §6.3）

> 下面每条后面标了修订位置与复验证据；标“推演”的仍无 Demo 可观测。

- [x] **审阅基准（保留供对照）**。`git diff --check`、`verify_v51.py` 通过。重新构建得 20 页 / 60 图，`offlineMermaid=bundled`。Edge 断网、414 × 896 逐页渲染 60/60 SVG，0 坏链接和锚点、0 横向溢出、0 Console/Runtime 错误。`D9` 工作区无差异。复跑 D9 课堂四路径得 `200/403/403/400`，独立 `/mcp` 的 `initialize`、`notifications/initialized`、`tools/list`、`tools/call` 得 `200/202/200/200`。D1 首次审批测试依次得 `401/403/403/200/409`，重复运行的首次审批因无重置得 `409`（本轮起改用仓库脚本 `scripts/regress_d1.py`，每轮先重置，两轮各 `27/27`，见 §6 最新日志行）。D3 观测 `received=3, retried=2, deadLettered=true`。D5 同一组 20 个主键，本轮偏移与游标为 82 ms / 10 ms，接口仅提供 `scannedHint`。

**技术口径（已回修）**

- [x] **M5 §2.4 发布确认**：删除“收到 Confirm 就表示已落盘”的说法。新增“confirm 只证明 broker 收下了”对照表（路由、落盘、消费三件事分开），以及**标记已发送的三条件**：`ack` + 无 `basic.return` 退回回执（`mandatory`）+ 发布前校验 exchange/queue/binding。**落盘**单独限定为 `durable` exchange/queue + 持久化消息 + 写入后确认。
- [x] **M5 §5 任务恢复**：状态分为已领取 / 执行中 / 成功 / 失败四态，明确**只有成功才跳过**；失败或心跳超时可**用原任务键**重新领取（条件更新抢租约），并给出 `CLAIMED / FAILED / heartbeat 超时` 的抢占条件。导出断点续跑标为**生产方案推演**（D3 只演示提交→推进→终态重复执行）。
- [x] **M7 §2.4 冷热迁移**：复制时记 `id + version` 快照，删除前逐条 `DELETE ... WHERE id = ? AND version = ?`；删 0 行（复制后被售后改过）就跳过、留在热表等下轮；补了“无条件删除会丢掉只在热表的新改动”和删除后再核一条。新增按瓶颈选路径的判定（读压力 → 读写分离；表大小/历史占比 → 归档；写入 TPS/容量 → 分片），顺序不可反。
- [x] **M4 §2.5 快照时点**：改为“快照建立在本事务**第一条普通 `SELECT`**，不是 `BEGIN`（要开场建快照需 `START TRANSACTION WITH CONSISTENT SNAPSHOT`）”；补“同一事务再读一次仍是旧值，要当前读或新事务”。丢失更新图加了一条独立注记：`SET qty = 9` 会把 T1 扣的 1 件覆盖，最终停在 9。
- [x] **M15 §5.2 误删恢复**：恢复流程改为“定位误删语句 binlog 位置 → 恢复到误删之前（`--stop-position` / `--stop-datetime`）→ 核对 → **补放误删之后的合法写入**（按表/主键/操作类型白名单，过滤同类 DELETE，按主键幂等）→ 再核对（对账 + 抽查误删区间后的新单）→ 切流量”。补了重放前三项检查（依赖数据、`UPDATE` 覆盖顺序、重放量）。

**教学验收（已回修）**

- [x] **M1 §4 回归**：用例表新增第 0 条“开局 `POST /api/reset`”，把坏 JSON 与缺 `Content-Type` 拆成第 6、7 条；讲义改为引用仓库脚本 `scripts/regress_d1.py`（每轮先重置，逐例核对 HTTP + `bizCode` + 单据状态 + 审计，27 条断言），并贴出本机两轮 `27/27`、`diff` 为空的结果。**没有放宽断言迁就实现**：脚本额外断言主管 `1002` 可见 `[1,2,4]`、财务 `1003` 可见 `[1,2,3,4]`，把“主管看不到跨部门 #3”写成契约事实；判 #3 状态用财务身份查，而不是把期望改成 `NOT_VISIBLE`。另写明“不重置直接跑第二轮会拿到 `409`，那不是接口坏了”。
- [x] **课表第 8 课**：改为“同一消息三次投递、两次重试后进入模拟死信”；核心逻辑补“发布确认三条件”与“任务四态，只有成功才跳过”。第 2 课补“先重置、7 条用例、两轮一致”。
- [x] **M7 §6 / D5 口径**：`scannedHint` 明确是**按参数拼出的提示文案**，不是真实扫描计数器；命中行数看返回行数；耗时是本机单次实测，只讲数量级。
- [x] **M10 / M11 回归题**：标为“生产回归题”，写明 `D7`/`D8` 为内置静态语料、只演示角色切换，不含真实文档变更与撤权事件，按生产验收口径讲。
- [x] **README / site/README**：图数从 49 更新为 60，并注明“交付时 49，2026-12-09 改写后 60”。`site/README` 增“当前构建口径”一行。
- [x] **M12 与 D9**：正文仍用 `D1` 的 `403 ROLE_DENIED` / `SCOPE_DENIED` 讲行级授权，`D9` 只演白名单与参数校验；`git status --short | grep -ci d09` = 0，代码、页面、配置、锚点零改动。

### 6.3 首轮回修后的独立复验（2026-12-09）

> 本节保留复验发现。下列问题已按 §6.4 修订。

- `git diff --check`、`verify_v51.py` 通过，D9 对 HEAD 无差异。直接提取 M1 的 Bash 代码块在独立 D1 实例跑两轮，均得到 `401/403/403/200/409/400/415`，单据状态与审计结果一致。（当时 M1 还是内联 Bash 块；本轮已改为仓库脚本 `scripts/regress_d1.py`，两轮各 27/27，见 §6.1-A。）D3 实跑返回 `received=3, retried=2, deadLettered=true`。Edge 断网 414 × 896 渲染 20 页、60/60 图，0 溢出、0 坏链接或锚点、0 运行错误。
- **待修 M5 §5**：用内存 SQLite 按原抢占谓词做样例核对，仍有有效租约的 `CLAIMED` 和心跳过旧的 `DONE` 都被选中。领取应按原任务键原子更新，只允许 `FAILED` 或租约已过期的 `CLAIMED/RUNNING`，成功记录永久排除。§2.4 的不存在交换机应写为通道错误，存在交换机但路由不到队列才走退回回执语义。
- **待修 M15 §5.2**：误删前停止的位置应取误删事件（若在多事件事务中则取事务起点）的起始位置 `# at`，`end_log_pos` 已在该事件之后。后续合法写入按完整业务事务或业务对账补回并验收，单靠主键和按操作类型白名单不能保证重放幂等。以 [MySQL 事件位置恢复示例](https://dev.mysql.com/doc/refman/8.4/en/point-in-time-recovery-positions.html) 为准。
- **待修 M7 §2.4／§5**：条件删除已补齐。删 0 行留下热记录和归档副本时，应说清旧归档副本作废或由下轮幂等覆盖，核对按本批唯一订单而非热冷物理行数直接相加。§5 的兜底同步条件删除。M4 §2.5 将“整个事务里都看到 10”限定为自身更新前，与后文能读到本事务改动的说明一致。

### 6.4 技术边界回修与复验（2026-12-09）

- **修订**。M5 区分通道错误、消息退回与持久确认，补跑按原任务键与租约到期条件原子领取，通过租约版本和到期时间保护检查点和发布。M7 按订单版本删除热记录并在同一事务启用归档，跳过时作废暂存且按唯一订单核对，选型按实际瓶颈。M15 按误删事务起点停止回放，后续按完整事务或业务对账补写。M4 精确说明事务自身更新前后的可见性。课表与术语表同步。
- **验证（本轮实跑，可复现）**。`python 00-roadmap/scripts/check_task_lease.py` → `SUMMARY passed=16/16`、退出码 0。租约 9 条断言：有效 `CLAIMED` / 有效 `RUNNING` 抢不到（0 行），过期 `CLAIMED` / 过期 `RUNNING` / `FAILED` 可接手（1 行），过期很久的 `DONE` 不回收（0 行），同一租约重复领取 `(1, 0)`，旧租约版本回写 0 行、当前版本 1 行。归档 7 条断言：成功迁移 2 单、复制后改版本 1 单跳过且热表保留 `(version=2, amount=250)`、暂存清空、生效失败整笔回滚（热表仍在、归档无生效行）、候选数 4 = 2+1+1、按订单查询每单只出现一次。**这是 SQLite 内存样例，不是生产 MySQL 实测**；恢复说明对照 MySQL 官方 `# at` 事件位置示例，生产恢复仍按推演讲授。
- **站点**。`git diff --check`、`verify_v51.py` 均通过。Mermaid CLI `11.4.2` 校验改动的 15 篇 15/15，站点构建得 20 页、60 图、`offlineMermaid=bundled`。Edge 断网、414 × 896 逐页渲染 60/60 图，0 横向溢出、0 坏链接或锚点、0 运行错误。D9 对 HEAD 的差异为空。

---

## 7. 本机工具维护

- [x] 2026-12-08 将 ZCode 中的 SenseNova、Agnes AI 对话模型接入 DeepSeek Harness 桌面配置，复用已有的两个凭据引用。通过 Harness 无界面模式实测 `sensenova-6.8-flash-lite`、`deepseek-flash`、`agnes-2.5-flash`、`agnes-3.0-flash` 均正常返回。SenseNova 的 DeepSeek 路由使用服务端列出的 `deepseek-flash`。
- [x] 2026-12-08 卸载 Windows 版 ZCode 4.1.2。复查安装目录、卸载条目、进程、启动项、计划任务、服务、快捷方式、URL 协议处理器与 ZCode 专用 Windows 凭据均已清除。应用配置和本地工作区已移入回收站。
- [x] 2026-12-08 修复 Kilo 的 Agnes AI 鉴权。内置模型目录使用国际站，Windows 的 `AGNES_API_KEY` 对应国内站。在 Kilo 全局配置覆盖 Agnes 接口地址，并以 Kilo 自带命令行实测 `agnes-2.5-flash` 和 `agnes-3.0-flash` 均正常回复，保存后复验 `3.0 Flash / medium` 通过。
- 后续按 §5 维护项目。本机维护已完成。
