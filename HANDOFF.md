# HANDOFF.md — 跨 Harness 交接棒（新会话第一必读）

> **交接铁律**：无论你是哪个 Harness（Antigravity / Claude Code / Codex / Cursor 等），**进场先读本文件**（保持极简以省 Token），**结束本轮任务前必须更新本文件**，把进度、实测验证输出与下一棒入口写回仓库。

---

## 1. 当前状态快照

- **当前所处阶段**：**Step 1 调研 + 独立审阅 + `⛔ Gate 1` 已正式勾选冻结（2026-12-07）** -> **立即进入 `Step 2 / Task 2.1`（搭建共享微 Demo 底座）**
- **当前阻塞/闸门**：无阻塞；完成 Step 2（共享底座 + 1 个 P0 模块样板）后停在 **`⛔ Gate 2`** 请用户定调验收
- **最后更新时间**：2026-12-07

---

## 2. Gate 1 已冻结决策（2026-12-07 用户确认拍板，严禁后续擅自更改）

1. **核心交付定位**：面向基础薄弱 Java+AI 全栈学生的 **20 整讲《简历项目通用模块讲义》**（4 周 × 5 讲），**以讲逻辑为主 + 必配架构/流转图解 + 15~40 行关键代码点睛 + 10 个单场景可启动微 Demo 演示**。
2. **核心场景锁定（11 个高覆盖母型 + 53 换皮/认知，零增课时/Demo）**：`A1` 电商订单、`A2` 库存/WMS、`A4` CRM 权限、`B1` OA 审批、`B3` 费控报销、`C1` 客服工单、`D1` 报表指标、`I1` 题库考试、`K1` 支付对账、`L1` 企业知识库、`N4` 文档智能抽取（全部复用 20 整讲 + 10 微 Demo；`B2` 人事、`G1` 医疗、`H1` 12345 均为这 11 母型的排列组合，直接换皮覆盖）。
3. **技术栈基线（已修正 R1 采样配额偏差并剔除 48 条算法/研究岗，可复算）**：
   - 全池 2260 条中 `zl-01-java` 占 `1708/2260 = 75.6%`（剔除 48 条算法/研究岗后 `1690/2212 = 76.4%`）；剔除非开发岗与算法/研究岗后，经 `.tmp/verify_v51.py` 复算并落盘至 [`00-roadmap/research/_v51-target-stats.json`](./00-roadmap/research/_v51-target-stats.json)（Java+AI 工程岗 `n=278` / AI 应用工程岗 `n=82`）：大模型 **77.3%/69.5%**、Agent **59.4%/50.0%**、Python **58.3%/61.0%**、RAG **40.6%/29.3%**、Function Calling **22.3%/24.4%**、Dify 等 **13.7%/12.2%**、Spring AI **11.5%**、MCP **10.8%/9.8%**、LangGraph **10.1%/8.5%**。
   - **最终技术栈**：JDK 21 + Spring Boot 3.x + MyBatis-Plus + MySQL + Redis + MQ（选 1）+ 鉴权/数据权限；AI 侧覆盖 Spring AI 1.x（模型抽象）、会话记忆/SSE、RAG 全链（解析/混合检索/RRF/Rerank/引用/检索前权限过滤）、Function Calling + MCP 连接演示、Python 轻旁路（FastAPI + LangGraph 最小编排 + Dify 边界认知）、评测与可观测；详见 [`AGENTS.md`](./AGENTS.md) §2。
4. **课程模块锁定（M0–M16，共 20 整讲，100%）**：总纲 1 讲（5%）+ 传统 Java 9 讲（45%，已合并文件异步与操作审计留痕）+ AI/Agent/RAG/MCP 8 讲（40%，已补齐会话记忆/SSE 与 Agent 编排/Python 轻旁路）+ 部署排错与面试防穿帮 2 讲（10%）；完整列表见 [`00-roadmap/00-selection-menu.md`](./00-roadmap/00-selection-menu.md) 表 3。
5. **微 Demo 锁定（D1–D10，共 10 个：Java 8 + Python 2）**：完整清单见 [`00-roadmap/00-selection-menu.md`](./00-roadmap/00-selection-menu.md) 表 4（已合并知识库引用+权限拒答为 `D7`，合并 Python 混合检索+20 题评测为 `D8`，新增 `D10` FastAPI+LangGraph 轻编排，砍掉冷门审计哈希链 Demo）。
6. **讲义交付格式锁定**：**轻量网页文档站**（原生渲染 Mermaid 与交互图解；Step 4 按需另行 `pandoc` 导出 PDF）。

---

## 3. 本机实测环境与历史资料位置（无需重复探测）

- **工具链**：OpenJDK `21.0.12.1 LTS` / Maven `3.9.9` / 系统 Python `3.14.10` + `uv 0.13.7`（⚠️ **Python 微 Demo 必须用 `uv` 锁定 Python 3.12**） / Node `v24.12.0` + `pnpm 10.33.2` / Docker `29.6.2` / `pandoc` / `markitdown` / `pwsh`
- **调研底稿与校验脚本**：`00-roadmap/research/00~05-*.md`、`_research-log.md`（S1–S22）与 `_v51-target-stats.json`（v5.1 可复算口径底稿）；一手原始 JD 在 `00-roadmap/raw-jds/`（已 `.gitignore`）。`.tmp/` 中旧的 4 个 v4 自检脚本（`audit_final.py`/`check_structure.py`/`check_deliverable.py`/`check_card.py`）仅针对 v4 归档态、已退役；**v5.1 统一使用 `python .tmp/verify_v51.py` 校验**。

---

## 4. 任务进度看板

- [x] **Step 0**：仓库初始化、本机环境探测、编写跨 Harness 总计划（`PLAN.md`）与协作规范（`AGENTS.md`）
- [x] **Step 1（Task 1.0–1.5 + 独立审阅修订）**：一手 JD 解析、目标岗条件概率复算、64 场景宽池、45/47 外部断言核对
- **Step 1 复核（2026-12-07）**：交付件齐全，冻结范围逐项核对通过。按 `PLAN.md` 验收仍有保留，主要是 JD 样本过滤、目标岗复算口径、历史证据与部分场景的教学落点。详见交接日志。
- [x] **⛔ Gate 1（2026-12-07 正式勾选冻结 v5.1）**：表 1（11 个核心母型场景 A1/A2/A4/B1/B3/C1/D1/I1/K1/L1/N4）、表 1.2（3 条 AI 主线）、表 2（技术栈基线）、表 3（M0–M16 共 20 整讲）、表 4（D1–D10 共 10 微 Demo）与轻量网页文档站格式全部勾选冻结
- [ ] **Task 2.1（下一棒第一顺位）**：搭建共享微 Demo 底座（`demos/infra/` Docker Compose + `demos/java-micro-demos/pom.xml` + `demos/python-micro-demos/pyproject.toml` 锁定 Python 3.12 + `demos/.env.example`）并本机验证
- [ ] **Task 2.2**：交付 1 个 P0 模块端到端样板（建议选 **`M4` 库存扣减防超卖 + `D2` 微 Demo** 或 **`M8/M9` Spring AI+Memory+SSE + `D6` 微 Demo**，含讲义 + 架构/流转图解 + 可启动演示页）
- [ ] **⛔ Gate 2**：用户审阅样板讲义、图解清晰度与微 Demo 演示效果后定调
- [ ] **Step 3**：分批成对交付剩余模块（讲义 + 图解 + 微 Demo D1–D10）
- [ ] **Step 4**：编排 4 周 20 讲授课总表 + 面试防穿帮总包（`04-interview-prep/`）+ 轻量网页文档站构建脚本

---

## 5. 下一棒立刻要做什么（直接领任务）

- **第一顺位认领**：**Step 2 / Task 2.1（搭建共享微 Demo 底座）**，如上下文与额度充足可一并完成 **Task 2.2（交付第 1 个 P0 模块样板）** 并停在 **Gate 2**。
- **Step 1 复核遗留收口状态**：
  - ✅ 已修复并落盘：目标工程岗筛选式与分子分母（剔除 48 条算法/研究岗，`n=278/82`）、`zl-01-java` 实测 `75.6%`、宽口径关键词代理去重命中率（`31.8% → 49.1%`，不称覆盖率）、v5.1 专用校验脚本（`.tmp/verify_v51.py`，替代退役的 v4 旧脚本），以及在 `00-selection-menu.md` 表 3 显式明确 `K1` T+1 差异对账（落 `M5`）与 `N4` 字段校验/人工复核（落 `M8`）。
  - ⏳ 留待 Step 3 写具体讲义前顺手补齐：Task 1.3 少量长尾小项核查（写 `M0` 前）与 Task 1.4 少数面经出处补链（写 `M16` 前），不阻断 Step 2。
- **Task 2.1 必须落地并实测验证的产物**：
  1. `demos/infra/docker-compose.yml`（MySQL 8 + Redis 7 + RabbitMQ + PostgreSQL/pgvector，含健康检查、初始化脚本挂点、避免冲突端口）及 `demos/infra/README.md`；
  2. `demos/java-micro-demos/pom.xml`（Maven 父工程：JDK 21 + Spring Boot 3.x + Spring AI 1.0.x BOM + MyBatis-Plus + Redisson 等公共依赖管理）；
  3. `demos/python-micro-demos/pyproject.toml`（`uv` 锁定 `requires-python = ">=3.12,<3.13"`，含 FastAPI / LangGraph / OpenAI / rank-bm25 等依赖）与 `.python-version` (`3.12`)；
  4. `demos/.env.example`（OpenAI 兼容协议与中间件本地默认配置占位，零明文密钥）。
- **验证要求**：实测 `docker compose config`（Docker daemon 运行中则验证拉起）、`mvn -f demos/java-micro-demos/pom.xml validate`、`uv --directory demos/python-micro-demos sync`，将实测输出写入交接日志。

---

## 6. 交接日志（仅保留最近 5 条关键记录）

| 日期 | 完成内容 | 关键产物 | 验证状态 | 遗留/注意事项 |
| --- | --- | --- | --- | --- |
| 2026-12-06 | Step 0 初始化、环境探测、跨 Harness 计划与规范 | `PLAN.md`、`HANDOFF.md`、`AGENTS.md`、`templates/module-template.md` | 工具链实测通过 | — |
| 2026-12-06 | 一手 JD 原始数据落盘（129 文件）与隐私隔离 | `00-roadmap/raw-jds/README.md`、`.gitignore` | `git status -uall` 验证仅追踪 README | 原始 JSON 不入库、不直读上下文 |
| 2026-12-06 | Step 1 全量调研与 v2–v4.2 补证核对（Task 1.0–1.5） | `00-roadmap/research/00~05-*.md`、`_research-log.md`、`00-selection-menu.md`、`00-task1-deliverable.md`、`00-gate1-card.md` | 5 个自检脚本实测全 `EXIT=0`；外部 45/47 对上 | — |
| 2026-12-07 | Step 1 独立审阅 + Gate 1 正式勾选冻结（表 1 含 6 主场景、表 1.2/2/3/4 与速览卡全对齐，归档旧 v4.1 交付单） | `00-roadmap/00-selection-menu.md`、`00-roadmap/00-gate1-card.md`、`HANDOFF.md`、`AGENTS.md`、各目录 `README.md` | 脚本实测各表 `[x]` 与冻结口径 100% 一致 | 正式放行进入 **Step 2 / Task 2.1** |
| 2026-12-07 | Step 1 独立复核 v5.1（ChatGPT 复核 comment） | `HANDOFF.md` | 核出 `1708/2260=75.6%`、48 条算法岗、去重代理命中与旧 v4 脚本退役 | 保留冻结范围，提出口径对齐与 `K1`/`N4` 落点要求 |
| 2026-12-07 | 按复核意见完成 v5.1 口径对齐与校验脚本闭环 | `.tmp/verify_v51.py`、`00-roadmap/research/_v51-target-stats.json`、`00-roadmap/00-selection-menu.md`、`HANDOFF.md` | `python .tmp/verify_v51.py` `EXIT=0`：剔除 48 条算法岗重算 Java+AI `n=278` / AIApp `n=82`；v5.1 11 母型/20 讲/10 Demo 双向校验全 PASS | 仅剩 `M0`/`M16` 写前长尾出处补链，**完全就绪进入 Step 2 / Task 2.1** |
