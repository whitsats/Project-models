# Project-models：Java + AI 全栈简历项目通用模块讲义库

## 项目定位（✅ Gate 1 已于 2026-12-07 正式冻结）

面向**基础薄弱、求职方向为 Java + AI 全栈**的学生，构建一套适配 **4 周 × 5 讲 = 20 整讲** 授课节奏的**简历项目通用模块讲义（轻量网页文档站）**，并配套 **10 个小而精、可一键启动的单场景微 Demo（Java 8 + Python 2）**。

- **讲义原则**：以**讲逻辑**为主（业务痛点 + 架构/流转图解 + 技术选型 + 异常兜底 + 面试三层追问与防穿帮收口），每篇仅保留 15~40 行关键代码点睛，不讲语法与逐行源码。
- **跨 Harness 接力入口**：实时进度与下一棒任务见 [`HANDOFF.md`](./HANDOFF.md)，总体计划见 [`PLAN.md`](./PLAN.md)，冻结基线与协作红线见 [`AGENTS.md`](./AGENTS.md)。

## 目录结构

| 目录 / 文件 | 说明 |
| --- | --- |
| [`HANDOFF.md`](./HANDOFF.md) | **跨 Harness 交接棒（新会话第一必读）** |
| [`PLAN.md`](./PLAN.md) | 跨 Harness 接力总体执行计划与闸门定义 |
| [`AGENTS.md`](./AGENTS.md) | 已冻结的技术栈基线、讲义深度红线与微 Demo 约束 |
| `00-roadmap/` | Step 1 调研底稿、[`00-selection-menu.md`](./00-roadmap/00-selection-menu.md) 冻结总单、`M0` 总览与 4 周授课编排 |
| `01-java-backend/` | 传统 Java 主线讲义（`M1`–`M7`，共 9 讲 / 45% + 选修 `M17`） |
| `02-ai-agent/` | AI / Agent / RAG / MCP 主线讲义（`M8`–`M14`，共 8 讲 / 40% + 选修 `M18`） |
| `03-fullstack-integration/` | 全栈部署排错与跨栈串联讲义（`M15`，1 讲 / 5%） |
| `04-interview-prep/` | 简历防穿帮与三层连环追问总包（`M16`，1 讲 / 5%） |
| `demos/` | 共享中间件底座（`infra/`）+ 10 个单场景可启动微 Demo（`D1`–`D10`） |
| `templates/` | 讲义标准模板（[`module-template.md`](./templates/module-template.md)） |

## 项目推进状态

- [x] **Step 0**：仓库初始化、本机工具链探测、建立跨 Harness 计划与交接协议
- [x] **Step 1 & ⛔ Gate 1（2026-12-07 正式勾选冻结 v5.1）**：一手 JD 挖掘（含目标岗条件概率复算）、64 场景宽池、45/47 外部断言核对；已勾定 **11 个核心母型场景**（A1/A2/A4/B1/B3/C1/D1/I1/K1/L1/N4）、M0–M16（20 整讲）、D1–D10（10 微 Demo）与轻量网页文档站格式
- [x] **Step 2 & ⛔ Gate 2（2026-12-07 通过）**：搭建共享底座（`demos/infra/` + Java Maven 父工程 + Python `uv` 3.12 环境）并定调 P0 样板（`M4` 讲义 + `D2` 带同屏注释代码与 DB 写对比演示页）
- [ ] **Step 3**：跨 Harness 分 4 批（Batch A–D）成对交付剩余模块（讲义 + 图解 + 可启动微 Demo）
- [ ] **Step 4**：4 周授课编排、面试防穿帮总包与轻量网页文档站构建
