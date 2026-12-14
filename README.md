# Project-models：Java + AI 全栈简历项目通用模块讲义库

> - **在线讲义站（学生主入口，免装环境直接读）**：<https://whitsats.github.io/Project-models/>
> - **离线讲义包（断网双击 `index.html` 可读）**：<https://github.com/whitsats/Project-models/releases/latest>
> - **学生分发指南与 AI 自学/面试提示词**：[`docs/student-distribution.md`](./docs/student-distribution.md)

## 项目定位（✅ Gate 1 已于 2026-12-07 正式冻结）

面向**基础薄弱、求职方向为 Java + AI 全栈**的学生，构建一套**共 20 课（`M0–M16`，按模块顺序推进，不按周切分）**的**简历项目通用模块讲义（轻量网页文档站）**，并配套 **10 个小而精、可一键启动的单场景微 Demo（8 个 Java [JDK 21] + 2 个 Python [Python 3.12]）**。

- **讲义原则**：以**讲逻辑**为主（业务痛点 + 架构/流转图解 + 技术选型 + 异常兜底 + 面试三层追问与防穿帮收口），每篇仅保留 15~40 行关键代码点睛，不讲语法与逐行源码。
- **跨 Harness 接力入口**：实时进度与下一棒任务见 [`HANDOFF.md`](./HANDOFF.md)，总体计划见 [`PLAN.md`](./PLAN.md)，冻结基线与协作红线见 [`AGENTS.md`](./AGENTS.md)。

## 目录结构

| 目录 / 文件 | 说明 |
| --- | --- |
| [`HANDOFF.md`](./HANDOFF.md) | **跨 Harness 交接棒（新会话第一必读）** |
| [`PLAN.md`](./PLAN.md) | 跨 Harness 接力总体执行计划与闸门定义 |
| [`AGENTS.md`](./AGENTS.md) | 已冻结的技术栈基线、讲义深度红线与微 Demo 约束 |
| `00-roadmap/` | Step 1 调研底稿、[`00-selection-menu.md`](./00-roadmap/00-selection-menu.md) 冻结总单、[`teaching-schedule-20lessons.md`](./00-roadmap/teaching-schedule-20lessons.md) 20 课授课总表、[`glossary.md`](./00-roadmap/glossary.md) 术语总表与 `M0` 总览 |
| `01-java-backend/` | 传统 Java 主线讲义（`M1`–`M7`，共 9 课 / 45%） |
| `02-ai-agent/` | AI / Agent / RAG / MCP 主线讲义（`M8`–`M14`，共 8 课 / 40%） |
| `03-fullstack-integration/` | 全栈部署排错与跨栈串联讲义（`M15`，1 课 / 5%） |
| `04-interview-prep/` | 简历防穿帮与三层连环追问总包（`M16`，1 课 / 5%） |
| `demos/` | 共享中间件底座（`infra/`）+ 10 个单场景可启动微 Demo（`D1`–`D10`，端口 `18081`–`18090`） |
| `site/` | 离线单页版讲义站（零依赖构建到 `site/dist/`，供断网压缩包双击 `index.html` 阅读） |
| `zensical.toml` / `tools/build_site.py` | **GitHub Pages 在线文档站构建栈**（Zensical classic 主题，与 `ai-dev-textbook` / `sdd-course` 同构，同源离线 Mermaid 渲染 22 页 / 60 图，推送 `master` 后经 `.github/workflows/pages.yml` 自动发布） |
| `docs/` | 课程改写归档与[`student-distribution.md`](./docs/student-distribution.md)（学生分发版链接清单、群通知模板与 4 套 AI 学习/实操/面试提示词） |
| `templates/` | 讲义标准模板（[`module-template.md`](./templates/module-template.md)） |

## 网页文档站构建与本地预览

### 1. 在线文档站（Zensical · GitHub Pages 同款）

```powershell
# 1. 从仓库唯一源 Markdown 拼装到 site-src/（零依赖 Python 标准库）
python tools/build_site.py --self-test
python tools/build_site.py

# 2. 使用 uvx 隔离运行 Zensical 本地预览或严格构建（若本机清华源拉取 403，可临时指定官方索引）
$env:UV_DEFAULT_INDEX="https://pypi.org/simple"
uvx --with-requirements requirements-docs.txt zensical serve
uvx --with-requirements requirements-docs.txt zensical build --strict --clean
```

### 2. 离线双击阅读包（零依赖单页 `site/dist/`）

```powershell
# 构建静态站到 site/dist/（内置 Mermaid 引擎，可断网构建并双击 index.html 打开）
node site/build.mjs

# 启动本机预览（仅绑定 127.0.0.1:18080，可用 $env:SITE_PORT 改端口）
node site/serve.mjs
```

离线包说明与可选 `pandoc` 打印版导出命令见 [`site/README.md`](./site/README.md)。

## 项目推进状态

- [x] **Step 0**：仓库初始化、本机工具链探测、建立跨 Harness 计划与交接协议
- [x] **Step 1 & ⛔ Gate 1（2026-12-07 正式勾选冻结 v5.1）**：一手 JD 挖掘（含目标岗条件概率复算）、64 场景宽池、45/47 外部断言核对；已勾定 **11 个核心母型场景**（A1/A2/A4/B1/B3/C1/D1/I1/K1/L1/N4）、M0–M16（20 课）、D1–D10（10 微 Demo）与轻量网页文档站格式
- [x] **Step 2 & ⛔ Gate 2（2026-12-07 通过）**：搭建共享底座（`demos/infra/` + Java Maven 父工程 + Python `uv` 3.12 环境）并定调 P0 样板（`M4` 讲义 + `D2` 带同屏注释代码与 DB 写对比演示页）
- [x] **Step 3 & ⛔ Gate 3A–3D（2026-12-08 全部通过）**：分 4 批完成 `M0–M16` 共 17 份讲义（20 课）+ `D1–D10` 共 10 个可一键启动单场景微 Demo（8 个 Java + 2 个 Python），全部通过独立审计与全量回归
- [x] **Step 4 & ⛔ Gate 4（2026-12-08 正式通过，全项目收官）**：基础约定统一为 20 课制（不按周）、交付 20 课授课总表（`00-roadmap/teaching-schedule-20lessons.md`）与零依赖轻量网页文档站（`site/`，交付时 20 页 / 49 张 Mermaid；2026-12-09 讲义改写后重建为 20 页 / 60 张，414px 0 溢出全通）
