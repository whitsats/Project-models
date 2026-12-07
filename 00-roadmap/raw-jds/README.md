# raw-jds — 一手原始岗位数据说明（已忽略进 Git）

本目录存放用户提供的一手招聘岗位原始数据（来源于 `第一轮第二轮岗位原始数据.zip`，已在 `.gitignore` 中排除，**严禁将原始 JSON 提交到仓库**，也严禁在任何公开讲义/报告中暴露原始 `recruiterName`、具体 HR 隐私或未脱敏链接）。

## 1. 数据来源与批次概览（引自目录内 `说明.txt`）

- **第一轮（R1，2026-10-23，基线轮）**：`第一轮/`
  - 智联（`zl-*.json`，Apify 商店版，41 方向词 × 13 城）+ 拉勾（`lg-*.json`，含 `lg-rec-*` 补跑），另含 `第一段统计.json`、`manifest.json`。
  - 去重后（`公司 + 岗位名 + 城市`）：5,272 条（智联 4,817 + 拉勾 455）。
- **第二轮（R2，2026-11-17）**：`第二轮/`
  - 智联（`zl-*.json` 按方向、`zl-kw-*.json` 按关键词——**两者有重叠，统计时切勿双算，只读 `zl-0X-*.json` 即可**）+ 拉勾（`lg-*.json`），另含 `第二轮统计.json`。
  - 去重后（`公司 + 岗位名 + 城市`）：智联 7,106 条 + 拉勾 497 条。
- **官方口径注意**：R1 与 R2 智联采集工具口径不同，**不可直接把 R1→R2 的数量差当作市场涨跌趋势**；薪资换算与去重键见 `说明.txt`。

## 2. 本项目重点聚焦子集（已实测统计）

本项目面向 **Java + AI 全栈**，分析时优先聚焦以下 6 个强相关方向文件（其余如无人机、汽车测试、嵌入式硬件、医疗器械销售等仅作跨行业背景参考，切勿混入技术栈主统计）：

| 文件 | 第一轮（R1，含完整 JD 全文） | 第二轮（R2，大样本列表页标签） | 关键用途 |
| --- | --- | --- | --- |
| `zl-01-java.json` | 1,986 条（`description` 1,986 / `skills` 1,806） | 274 条（`description` 0 / `skills` 256） | Java 后端核心技术栈 + 业务场景职责主力语料 |
| `zl-02-backend.json` | 187 条（`description` 187 / `skills` 165） | 266 条（`description` 0 / `skills` 244） | 通用后端技术与场景补充 |
| `zl-03-frontend.json` | 183 条（`description` 183 / `skills` 171） | 265 条（`description` 0 / `skills` 259） | 全栈前端、流式交互/框架要求对照 |
| `zl-04-aiapp.json` | 165 条（`description` 165 / `skills` 133） | 787 条（`description` 0 / `skills` 650） | **AI 应用/Agent/RAG/MCP 一手核心语料**（R1 挖全文，R2 验高频标签与行业分布） |
| `zl-08-data.json` | 199 条（`description` 199 / `skills` 169） | 532 条（`description` 0 / `skills` 465） | 数据/BI/向量检索/ETL 相关交叉参考 |
| `zl-09-python.json` | 184 条（`description` 184 / `skills` 157） | 272 条（`description` 0 / `skills` 241） | Python Agent/FastAPI/AI 服务协同要求 |
| `lg-01~09-*.json` | 合计 326 条（无 `description`/`skills`） | 合计 301 条（无 `description`/`skills`） | 仅做 `title` / 薪资 / 经验 / `companyIndustry` 交叉校验 |

## 3. 核心字段速查（避免后续 Harness 重复读大文件）

- **R1 智联 (`第一轮/zl-*.json`)**：`title`, `description`（含完整岗位职责+任职要求）, `skills`, `city`, `educationRaw`, `experienceRaw`, `experienceMin`, `experienceMax`, `salaryRaw`, `salaryMin`, `salaryMax`, `companyName`, `companySize`, `companyIndustry`
- **R2 智联 (`第二轮/zl-*.json`)**：`title`, `skills`（列表）, `city`, `educationRaw`, `experienceRaw`, `salaryRaw`, `salaryMin`, `salaryMax`, `companyName`, `companySize`, `companyIndustry`（**无 `description`**）
- **去重键**：`(companyName, title, city)`
- **提醒**：`第一轮/zl-01-java.json` 单文件约 6.4MB，**严禁直接把 JSON 原文 read 进模型上下文**！必须写本地 Python 脚本在 `.tmp/` 下做聚合统计、关键词抽取和典型职责抽样后再读取汇总结果。
