# _research-log — Step 1 检索台账（你问"搜了什么、来源在哪"看这张表）

> 本文件记录 Task 1.1–1.4 期间**实际执行过的每一次检索**：查了什么、主要返回了什么、用在哪一节、链接是什么。
> 目的：让任何接手的人都能核对"这句话是有依据的，还是作者的判断"。
> 约定：`一手`＝本地 JD 统计（`.tmp/analyze_jd.py` 可复算）；`外部`＝下表链接；`判断`＝作者取舍，无外部来源。

---

## 1. 检索清单（按执行顺序）

| # | 检索词 | 主要返回 | 用于 | 链接 |
| --- | --- | --- | --- | --- |
| S1 | `Spring Boot 3.0 GA release date JDK 17 baseline jakarta` / `Spring Boot 3.0 release notes November 24 2022` | **Spring Boot 3.0 GA = 2022-11-24**；Java 17 基线；Spring Framework 6.0；Jakarta EE 10（Servlet 6.0 / JPA 3.1）；`javax.*` → `jakarta.*` | 03 §8.1、§8.3、§8.6 | <https://spring.io/blog/2022/11/24/spring-boot-3-0-goes-ga> ／ <https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide> |
| S2 | `Java version usage statistics 2025 JDK 17 21 adoption survey` | **JetBrains State of Java 2025**（5000+ 人，37% 中国大陆）：Java 21 40%、17 39%、8 31%、11 17%；**Azul 2025**（2039 人）：17 34%、21 31%、8 23%、11 15%；**Jakarta EE 2025**（1703 人）：21 43%、11 37% | 03 §8.2 | <https://www.secondtalent.com/resources/domain-java-statistics> ／ <https://keyholesoftware.com/java-trends-2026> ／ <https://outreach.eclipse.foundation/hubfs/2025%20Jakarta%20EE%20Developer%20Survey%20Report.pdf> |
| S3 | `Spring AI 1.0 GA release date` / `Spring AI Alibaba 发布` / `LangChain4j 1.0` | **Spring AI 1.0 GA = 2025-05-20**；**Spring AI Alibaba 1.0 GA = 2025-06-16**（2024-09 开源，2024-12 对外发布博客）；LangChain4j 是独立 Java 库、非 Python 移植 | 03 §8.3、02 §7 | <https://spring.io/blog/2025/05/20/spring-ai-1-0-GA-released> ／ <https://java2ai.com/blog/spring-ai-alibaba-1.0-ga-release/> ／ <https://github.com/langchain4j/langchain4j> |
| S4 | `Model Context Protocol MCP release November 2024 OpenAI Google adoption timeline` | 规范首版 **2024-11-05**、Anthropic 开源 **2024-11-25**（stdio + HTTP+SSE）；**2025-03-26** 改版引入 OAuth 2.1 与 **Streamable HTTP**；OpenAI 2025-03-26、Google 2025-04-09、Microsoft 2025-03-19 相继支持；2025 年末加入 Linux Foundation 的 Agentic AI Foundation；**2026-07-28** 转为无状态核心 | 03 §8.1、§8.4、§8.5 | <https://www.anthropic.com/news/model-context-protocol> ／ <https://modelcontextprotocol.io/specification/2026-07-28/basic/transports> ／ <https://blog.modelcontextprotocol.io/posts/mcp-turns-two/> |
| S5 | `Dify FastGPT RAGFlow 开源 企业知识库 落地` | Dify 仓库 2023-04（默认 PG + Weaviate；Rerank 默认关闭；内置 PDF 解析不支持 OCR；高质量索引建成不可降级）；FastGPT 2023-02；RAGFlow 2024-01（DeepDoc 深度文档理解）；三者分属"应用平台型 / 知识库平台 / RAG 引擎" | 03 §8.4、02 §3.1 | <https://www.sumshare.cn/blog/2026/09/19/sme-rag-platforms/> ／ <https://github.com/langgenius/dify> ／ <https://github.com/labring/FastGPT> |
| S6 | `企业 RAG 知识库 落地 痛点 召回率 权限 增量` / `混合检索 rerank 是否标配` | 效果问题多在**解析层**（动态路由：规则/OCR 走快车道、复杂版面走多模态）；**权限必须在检索前过滤**（不能先取 top-k 再过滤）；混合检索用 **RRF `1/(60+rank)`**，Reranker 是独立一层；评测目标：Recall@10 ≥85%、引用正确率 ≥95%、越权泄露 0、无证据拒答率 ≥95% | 02 §3.1 | <https://adp.tencent.com/zh/blog/enterprise-rag-seven-gaps-and-engineering-solutions> ／ <https://segmentfault.com/a/1190000048369768> ／ <https://developer.cloud.tencent.com/article/2710906> |
| S7 | `Text2SQL 企业落地 准确率 难点` | 学术榜（Spider）85–91%，但企业内评测：**找表 MRR ≈56%、SQL 执行准确率 <40%**；Spider 2.0 上裸 GPT-4o ≈10%；五大问题：找表、口径、方言/语法、交互、评测 | 02 §3.2、`00-selection-menu.md` 表 1.3 | <https://www.infoq.cn/article/LfO7mzdhxMWTtICFuTNb> |
| S8 | `Java 后端 面试 简历项目 追问 面经 2026 初级` / `简历 项目 高并发 吹牛 穿帮` | 面试官改问三个项目题（上线了吗/遇到什么坑/重做改哪）；八股从"通过条件"降成"不扣分条件"；**华为 OD 二面扒 RRF 的 k=60 答不出**；字节问三路召回融合；JavaGuide 列出五种过度包装写法；招聘方视角"熟悉≠真熟悉" | 04 §1、§3；01 §1.3 | <https://juejin.cn/post/7641971669510996003> ／ <https://mj.mianlingai.com/position/%E5%90%8E%E7%AB%AF%E5%BC%80%E5%8F%91> ／ <https://github.com/Snailclimb/JavaGuide/blob/main/docs/interview-preparation/backend-project-interview-guide.md> ／ <https://www.nowcoder.com/feed/main/detail/fa42a596dab04d89b081b6b2fb383875> |
| S9 | `多租户 SaaS 数据隔离 方案 字段隔离 schema 隔离 独立库` | 三种隔离：**DATASOURCE（独立库）/ SCHEMA / COLUMN（tenant_id）**，芋道明确"一般选 COLUMN"、不推荐 SCHEMA；实战用 **ThreadLocal 租户上下文 + MyBatis 拦截器自动注入 `tenant_id`**；MyBatis-Plus 官方提供 `TenantLineInnerInterceptor` | 01 §3 M8、§2 | <https://cloud.iocoder.cn/saas-tenant> ／ <https://developer.aliyun.com/article/1741919> ／ <https://baomidou.com/plugins/tenant> |
| S10 | `库存扣减 超卖 方案 乐观锁 悲观锁 Redis 预扣` | 方案按并发分档：**DB 条件扣减（<1000）/ 分布式锁（1000–5000）/ Redis 预扣 + MQ + 对账（>5000）**；核心是 `update ... where stock >= n` 用影响行数判断；Redis 必须用 **Lua 保证"判断+扣减"原子**；需**扣减流水表做幂等与回补**；vivo 用"库存任务表 + 异步同步"；京东预占优化 **TPS 50→1200、TP99 3000ms→130ms** | 01 §3 M3/M4、§5 | <https://cloud.tencent.com/developer/article/2594739> ／ <https://developer.aliyun.com/article/1169428> ／ <https://juejin.cn/post/7208793449427599418> ／ <https://developer.jdcloud.com/article/3742> |
| S11 | `CRM 数据权限 设计 行级权限 销售 客户 归属` | 数据权限 = **行级过滤 + 数据范围枚举**（本人/本部门/本部门及子部门/自定义/全部）；实现两条路：**JSqlParser 动态拼 WHERE** 或 **注解 + 联表过滤**；芋道解释"为什么不在内存里过滤"（会查出一堆无权数据，性能差）；阿里云实战踩坑：**left join + 分页时 count 会把 join 表去掉，权限字段在 join 表上就出错** | 01 §3 M1、§5 | <https://cloud.iocoder.cn/crm/permission> ／ <https://www.orangeforms.com/article/data-perm> ／ <https://developer.aliyun.com/article/1343949> |
| S12 | `支付对账系统 设计 三方对账 差异 长款短款 补偿` | 对账结论只有四态：**对平 / 长款 / 短款 / 错账**；流程是**轧帐→平帐**；跨日交易必须 T+1 补对，**不能跳日对账**；需要**缓冲池 + 差错池 + 差错处理类型**；对账方式有单向/双向/多向，粒度有总数/明细（建议总数为主、明细定位） | 01 §3（对账切口）、§5 | <https://quant67.com/post/fintech/23-reconciliation/23-reconciliation.html> ／ <https://developer.aliyun.com/article/785384> ／ <https://developer.aliyun.com/article/1165723> ／ <https://developer.aliyun.com/article/931816> |

---

## 2. 每个模块的取证状态（诚实版）

| 讲义模块（对应 `00-selection-menu.md` 表 3） | 外部取证 | 备注 |
| --- | --- | --- |
| M1 认证鉴权与数据权限 | ✅ S11（3 条） | 行级权限、SQL 改写、踩坑都有实证 |
| M2 状态机与流程流转 | ✅ S14（4 条）＋S12 | 引擎版本与 EOL 状态可引用；结论仍是“弱基础学生用状态表驱动，不上 BPMN 引擎” |
| M3 库存扣减与并发 | ✅ S10（4 条） | 含并发分档与真实性能数字 |
| M4 幂等与消息可靠性 | ✅ S10＋S21 | 扣减流水表做幂等键 + 消费重试/死信 + job 任务表防重复执行 |
| M5 报表/指标与查询性能 | ✅ S20（6 条） | 深分页成因、keyset 写法、实测数字、预聚合适用清单都有 |
| M6 文件处理与异步任务 | ✅ S21（3 条） | 同步导出三处硬伤、任务表字段与状态机、流式写文件 |
| M7 审计日志与可追溯 | ✅ S19（6 条） | 库分离/只追加/异步落库/脱敏三层/同事务/哈希链 |
| M8 多租户隔离 | ✅ S9（3 条） | 三模式 + 租户上下文穿透 |
| M9 RAG 知识库 | ✅ S5/S6（6 条） | 解析、权限前置、RRF、评测指标齐全 |
| M10 工具调用/MCP | ✅ S4 | 协议时间线与传输方式 |
| M11 评测与可观测 | ✅ S6 | 指标门槛可引用 |
| （对账场景） | ✅ S12（4 条） | 四态 + 差错处理闭环 |

> **结论（2026-12-06 第二轮后更新）**：M1–M11 全部有外部取证（S4–S21）。**传统模块不再有“无依据”项**；唯一保持 `【判断】` 的是门槛/穿帮风险/课时占比/可讲性星级这类教学取舍，已在各报告与清单 §6 标注。

---

## 3. 明确的方法边界

1. **一手 JD 只证明"这个时点谁在招什么"**：R1（2026-10-23，2904 条，含全文）+ R2（2026-11-17，2396 条，仅标签）。两轮相隔约 25 天、采集口径不同，**不能当趋势**。
2. **所有百分比来自脚本可复算**：`python .tmp/analyze_jd.py` → `_jd-stats.json`；报告里凡出现"占比/命中"，都在该文件里能查到。
3. **"门槛 / 穿帮风险 / 课时占比 / 可做性"没有任何外部数据**，是我的教学判断，已在各报告标注 `【判断】`，Gate 1 可以直接推翻。
4. **未做**：没有用任何招聘平台账号、没有抓取新数据、没有引用付费墙后的报告全文（只引用其公开摘要页）。

---

## 4. 第二批检索（宽口径落地场景扫描，S13–S18）

> 背景：用户指出“场景太少”，要求宽泛搜索真实落地场景。本批目标不是“找最好讲的 6 个”，而是**把候选池铺开**。

| # | 检索词 | 主要返回（关键数字） | 用于 | 链接 |
| --- | --- | --- | --- | --- |
| S13 | `2025 2026 企业 大模型 AI 应用 落地 场景 盘点 报告` | 经济观察网 60 家民企访谈（办公协同/内部运营落地最广；传化研发周期 −40%、营销效率 +90%）；财联社 2025 AI+ 应用 Top50（工业质检、高炉预测、储能、液压诊断、儿科辅助诊断、碳足迹、港口装卸、投顾等）；IDC Agent 最佳实践（找钢网比价 1 小时→几分钟；来也订单 20 人→1 人；国盛证券 CMDB 查询天→秒；神州数码报表 2–5 天→分钟；来伊份转化 +190%、AI 客服独立回答 70%）；虎嗅 21 案例（好想你 90.5% 单据出结论；美年 394 家中心/1600 万份/0.7 分钟；安克工单诊断 30→10 分钟；星迈 18 分钟→22 秒）；制造业 AI 白皮书（生产制造 62.3%、研发设计 21.6%、供应链 5.4%） | 05 目录 A/B/C/D/E/F/G/L、K2–K4 | <http://www.eeo.com.cn/2026/0806/988444.shtml> ／ <https://www.cls.cn/detail/2302628> ／ <https://www.idc.com/resource-center/blog/%E4%BC%81%E4%B8%9A-agent-%E6%9C%80%E4%BD%B3%E5%AE%9E%E8%B7%B5%E8%A7%82%E5%AF%9F%EF%BC%9A%E7%AE%97%E5%A5%BD%E5%BD%93%E4%B8%8Broi%EF%BC%8C%E5%B8%83%E5%B1%80%E7%BB%84%E7%BB%87%E9%95%BF%E6%9C%9F%E8%BD%AC> ／ <https://www.huxiu.com/article/4908406.html> ／ <http://www.sccio.cn/uploads/20260727/7d3c085398ebc48066d1d9900e5b06b5.pdf> |
| S14 | `合同审查 招投标 大模型 落地` / `Flowable Activiti Camunda 对比` | 深圳政府采购 AI 评审（13 包 115 份标书 7 小时→9 分 46 秒，准确率 97.92%；18 检查点 100% 覆盖）；常州质疑答复智能体；北京 46 个客观评审项 100% 自动化；国家能源集团（21 万项目、准确率 97%、无人化率 89%）；江门医院智慧招采（合同版本比对）；司法部北碚平台（3–5 分钟出意见书）；阿里法务（合同天→小时）；Flowable 8.0（2026-02，基于 Boot 4，不再支持 Boot 3）；Camunda 7 社区版 EOL/仓库归档；Activiti 9.0 升 Java 25；Camunda 8 无嵌入式引擎（Zeebe 远程） | 05 目录 B1/B4/B5/G1/H5；01 M2 状态机 | <https://www.ccgp.gov.cn/llsw/202605/t20260511_26542964.htm> ／ <https://ggzyfw.beijing.gov.cn/hyzx/20260629/5601701.html> ／ <https://www.jiemian.com/article/14893334.html> ／ <https://www.hit180.com/81294.html> ／ <https://www.moj.gov.cn/pub/sfbgw/fzgz/fzgzggflfwx/fzgzggflfw/202606/t20260611_536302.html> ／ <https://ccf.org.cn/EDC2023/news_d_2150> ／ <https://www.cnblogs.com/hibpm/p/22347288> ／ <https://www.oreonit.com/open-source-bpm-workflow-engines-compared/> ／ <https://github.com/flowable/flowable-engine/releases> ／ <https://docs.camunda.io/docs/guides/migrating-from-camunda-7/conceptual-differences> |
| S15 | `工业质检 AI 落地 案例` / `电力 巡检 大模型 落地` | 南瑞继保 5G 工厂（合格率 93%→96.3%、质检效率 +50%、异常率 −90%）；兰州石化 AI 验胶（145 块/小时、识别率 100%）；南钢群体智能钢铁大模型（炉温预测 90%+、铁水一级品率 +10%、轧制力命中 88%→98%、金相检测效率 +80%）；国网江苏变电智巡（缺陷检出 +36%、误报 −49%、标注量 −90%）；灵绍特高压（覆盖 95% 点位、30 分钟、识别 98%、运维效率 +80%）；鞍钢（100+ 智能体、53 上线、17 类场景、年降本 1700 万）；潍柴（混线生产、效率 +10.6%）；华景新材 WMS（周转 +30%、人工 −40%、准确率 99.9%） | 05 目录 A2/E1–E6/F1–F2 | <https://www.stdaily.com/web/gdxw/2026-04/28/content_509449.html> ／ <https://www.stdaily.com/web/gdxw/2026-08/29/content_571851.html> ／ <https://e.huawei.com/cn/news/2026/industries/mining/swarm-intelligence-steel-model> ／ <http://www.js.sgcc.com.cn/xwzx/jcdt/2026/14125.shtml> ／ <http://www.news.cn/tech/20260724/566ff412ae5445429c4f9564f9be3d47/c.html> ／ <http://www.sasac.gov.cn/n2588025/n2588124/c36064889/content.html> ／ <https://www.stdaily.com/web/gdxw/2026-05/18/content_518235.html> ／ <https://gxj.ordos.gov.cn/xwzx_126434/xydt_126438/202601/t20260126_1651240.html> |
| S16 | `政务 大模型 落地 场景 一网通办 12345` | 中央网信办《政务领域人工智能大模型部署应用指引》（智能问答、辅助办理等参考场景）；辽宁 12345“民心智能体”（派单准确率 >90%、效率 +25%、响应 −30%、国标备案）；浦东 12345（19 项智能体、工单审核 15→5 分钟、准确率 90%）；江苏落地调查（“会唠不会办”、幻觉与数据质量）；深圳政务 AI 场景清单（劳动争议、工伤识别、退休问答、儿童保护访谈）；上海智能问数；广西/云南“一件事” | 05 目录 H1–H5、G5 | <https://www.cac.gov.cn/2025-10/10/c_1761819469929310.htm> ／ <https://www.ln.gov.cn/web/ywdt/jrln/wzxx2018/2026060308390999505/index.shtml> ／ <https://www.shanghai.gov.cn/nw15343/20250701/83a041a85f7f46eda063c2dca722686d.html> ／ <https://www.zgjssw.gov.cn/yaowen/202610/t20261030_8596881.shtml> ／ <https://www.sz.gov.cn/szzsj/attachment/1/1642/1642596/12468561.pdf> ／ <https://www.caict.ac.cn/kxyj/qwfb/ztbg/202512/P020260119582840118218.pdf> |
| S17 | `电商 大模型 落地 场景` / `跨境电商 独立站 SaaS` | 王府井×网易（Agent 解决率 98.89%、一次解决率 +23pp、坐席录入 −30%）；有赞“一客一策”（履约率 +30%、补货人效 4 倍、3 万商家）；千问办公电商版（半月 37109 张图、价格监测日报）；店匠 Shoplazza（50 万商户、建站效率 +40%、投放转化 +15–30%）；吉宏（运营效率 +60%、内容产能 +770%）；思加图×腾讯企点（会销比 97%、视频号新客 76%）；赛维/子不语/致欧（70+ Agent）；国家能源 e 商（2.9 万家、1.1 万亿） | 05 目录 A1/A3/A4/A5/A6/J4/C1 | <https://www.ccagm.org.cn/bg-yj/10168.html> ／ <https://www.youzan.com/blog/articles/80170> ／ <https://www.ebrun.com/20261130/727373.shtml> ／ <https://fgw.sz.gov.cn/ztzl/qtztzl/szscjmyjjfzzhfwpt/mqfc/myqyfzdt/content/post_12751010.html> ／ <https://www.36kr.com/p/4073736217957508> ／ <https://m.21jingji.com/article/20261102/herald/0dbdc4c892d3aaabcd71830925b9d49c.html> ／ <https://cn.wicinternet.org/static/pdf/%E3%80%90%E4%B8%AD%E6%96%87%E7%89%88%E3%80%912025%E4%B8%96%E7%95%8C%E4%BA%92%E8%81%94%E7%BD%91%E5%A4%A7%E4%BC%9A%E8%B7%A8%E5%A2%83%E7%94%B5%E5%95%86%E5%AE%9E%E8%B7%B5%E6%A1%88%E4%BE%8B%E9%9B%86.pdf> |
| S18 | `AI 数据分析 Agent 自助取数` / `财务共享 费控 报销 落地` / `AIOps 智能运维` | 用友经营分析（取数 2–3 天→10 秒、7 天→30 分钟）；阿里巴巴财务（70+ Agent、发票无人值守 92%、审核成本 −31%、报表核对 50→30 天、现金流预测 70%→90%）；孩子王（智能对账 3 人 2 天→1 人 1 天、AI 答疑率 60.34%）；用友自身报账（自动生单 55.6%、无人值守 32.5%、核算人员 −40%）；飞书罗盘 AI（渗透 26%+）；腾讯音乐 AIOps（告警电话 3000→200/月、用 Dify 编排）；农行（根因定位 5 分钟内）；云智慧+昇腾（告警 2400→150–250/日）；岚图（10 万订单→100 条预警）；晶科（断线率 <7%、年收益 1148 万）；鞍钢 Tokens 180 亿/年 | 05 目录 D1–D3/B2/B3/K5/L4 | <https://yonyou.com/subject/yonbip/news/6033> ／ <https://www.ebrun.com/20260924/710141.shtml> ／ <https://www.ebrun.com/20261123/722872.shtml> ／ <https://www.yonyou.com/subject/quanqiuhua/news/8553> ／ <https://www.feishu.cn/customers/dedaoai> ／ <https://www.infoq.cn/article/cXKq4I8w15fkCKXzVomO> ／ <https://cloudwise.com/cn/about/news/407.html> ／ <https://www.citnews.com.cn/news/221710> |
| S19 | `审计日志 设计 不可篡改 追加写 操作留痕 业务单号` | 美团《如何优雅地记录操作日志》（Canal 监听 binlog / 日志文件 / AOP 三条路，各优缺点）；阿里云：**审计库与业务库分离、应用账号只有追加权限**、字段最小集（操作者/角色/资源ID/字段名/旧值/新值/时间/请求号）、**热冷分层**（30–90 天热存，更早归档对象存储）；博客园：**AOP + 异步线程池**（2/8/队列 2000 + `CallerRunsPolicy`）+ 三层脱敏；magicliang：**审批审计与业务同事务提交、写审计失败回滚审批**，拒绝尝试用独立事务记 `ATTEMPTED/COMMITTED/DENIED/FAILED`；PlumePHP：**append-only + 哈希链**，改任一条链就断；AppMaster：事件日志 vs 版本历史、**审计≠调试日志** | 01 §8.3（M7）、清单表 2.3 / 表 3 M9 / 表 4 D11 | <https://tech.meituan.com/2021/09/16/operational-logbook.html> ／ <https://developer.aliyun.com/article/1763045> ／ <https://www.cnblogs.com/futureF/p/23792278> ／ <https://magicliang.github.io/2026/10/04/JavaEE%E4%BC%81%E4%B8%9A%E5%BA%94%E7%94%A828-%E5%AE%A1%E6%89%B9%E5%AE%A1%E8%AE%A1%E4%B8%8E%E4%BA%8B%E5%8A%A1%E8%BE%B9%E7%95%8C/> ／ <https://www.plumephp.com/agent-practice-15-3-audit-compliance/> ／ <https://appmaster.io/zh/blog/nei-bu-gong-ju-shen-ji-ri-zhi-qing-xi-bian-geng-li-shi-mo-shi> |
| S20 | `深分页 延迟关联 预聚合 报表 查询优化 执行计划` | 京东云/腾讯云《千万级数据深分页优化》：`limit 100000,10` 会**先扫 100010 行再丢前 100000 行**；**标签记录法（`id < lastId`）千万级前 N-1 页几十毫秒**；阿里云 AnalyticDB：深分页导出 **RT 54391ms→525ms（102×）、峰值内存 14G→584M**，产品化方案是 **Paging Cache / keyset**；Doris：异步物化视图**适用/不适用判断清单**（多表 JOIN、复杂聚合→推荐；基表频繁更新、要求 1–5 分钟准实时→不推荐）；digoal：OFFSET / 服务端游标 / keyset **三种模型与适用场景**对照 | 01 §8.3（M5）、清单表 2.2 / 表 3 M7 / 表 4 D5 | <https://developer.jdcloud.com/article/3201> ／ <https://cloud.tencent.com/developer/article/2357577> ／ <https://developer.aliyun.com/article/1666651> ／ <https://help.aliyun.com/zh/analyticdb/analyticdb-for-mysql/user-guide/paging-cache> ／ <https://doris.apache.org/zh-CN/docs/4.x/query-acceleration/materialized-view/async-materialized-view/use-guide> ／ <https://github.com/digoal/blog/blob/master/202606/20260601_04.md> |
| S21 | `大文件 分片上传 异步导出 任务表 轮询 设计` / `百万行 Excel 导出 OOM 流式` | 同步导出三处硬伤：**慢查询占满连接 / JVM 拼 Excel OOM / 网关 30–60s 超时**；正解“提交任务→后台执行→通知下载”，任务表字段（`user_id`、`query_params` 快照、`status`、`file_url`、`progress`、`fail_reason`）；**keyset 分批 + EasyExcel 每批 2000 行流式写 + 固定截止时间**保证快照一致；芋道：job 方案必须加“执行中”状态防重复执行，MQ 方案失败自动重试、**超阈值进死信队列** | 01 §8.3（M4/M6）、清单表 3 M5/M8、表 4 D3/D6 | <https://www.cnblogs.com/meng-dao-ke/p/23213246> ／ <https://www.iocoder.cn/Fight/SpringBoot-achieve-Excel-import-and-export-millions-of-data-volume-extraordinary-performance/> ／ <https://cloud.tencent.com/developer/article/2357577> |
| S22 | `补充检索：降级项换源（2026-12-06）` | 千问办公电商版发布会（Sandy 9/23–10/7 出图 37109 张、日均留存 1600+）；CCF 阿里法务案例（合同起草天→小时、多域风险识别准确率 +20% 以上）；金融壹账通某头部城商行智能尽调（自动化提升效率 50%）；重庆农商行 AIOps（异常检测准确率 96%、5 分钟内根因定位、速度 +70%）；国能 e 商（注册企业 25000+ 家、2023 交易总量 10.9 亿吨、销售溢价 7.9 亿元） | 05 目录 A3/B4/J4/K3/K5；§6 换源 | <https://news.qq.com/rain/a/20261014A0C2JP00> ／ <https://ccf.org.cn/EDC2023/news_d_2150> ／ <https://www.ocft.com/website/solution/digital-banking/digital-credit/znjd/index.html> ／ <https://www.weiyangx.com/423079.html> ／ <http://www.xinhuanet.com/energy/20240204/7974042224624fe8b982ca8658269056/c.html> |

### 4.1 第二批的取证状态

| 主题 | 状态 |
| --- | --- |
| 传统系统场景（交易/库存/OA/费控/客服/报表/对账） | ✅ 有企业案例数字 |
| AI 落地场景（客服/知识库/审核/问数/质检/巡检/招投标） | ✅ 有政府或企业公开案例 |
| 制造/能源/医疗细分技术细节 | ⚠️ 只有案例层描述，**没有技术实现资料**（如特定的时序模型、边缘部署方案） |
| 一手 JD 与这些场景的对应关系 | ⚠️ JD 只到“场景桶”粒度，**55% 的细分场景在 JD 标题/正文里不单独出现**（如招投标评审、体检报告、碳核算），已逐行标注“未单列” |

---

## 5. 链接可达性校验（2026-12-06，`.tmp/check_sources.py`）

对台账里登记的全部唯一 URL 做 HTTP 抓取（UA 伪装、25s 超时、取 `<title>` 校验主题是否对得上），结果明细写入 `.tmp/source_check.json`。

**本次抓取 99 条 URL 记录（含 S19–S21 新增；其中 5 条是本表自身的复述，去重后 94 条唯一外链）：89 条返回 HTTP 200（94.7%）**。未通过的仍是同样的 5 条，原因：

| URL | 状态 | 原因 | 处理 |
| --- | --- | --- | --- |
| `https://juejin.cn/post/7641971669510996003` | **404** | 掘金原文已删 | 已在 `01-*.md` §7 标注“原文已删，仅留线索”；该结论由 JavaGuide + 2026-11/12 面经佐证 |
| `https://www.ccgp.gov.cn/llsw/202605/t20260511_26542964.htm` | **403** | 中国政府采购网反爬（非内容失效） | 保留；同案另有深圳发改委与北京公共资源交易中心链接可证 |
| `https://www.moj.gov.cn/pub/sfbgw/.../t20260611_536302.html` | **302** | 司法部站点跳转（脚本未跟随 meta 刷新） | 保留；同案另有法治日报与 CCF 阿里法务案例 |
| `https://www.sz.gov.cn/szzsj/attachment/1/1642/1642596/12468561.pdf` | **SSL BAD_ECPOINT** | 本机 OpenSSL 与该站点曲线不兼容，**不是链接失效** | 保留；浏览器可正常打开 |
| `https://fgw.sz.gov.cn/.../post_12751010.html` | **SSL BAD_ECPOINT** | 同上 | 保留；浏览器可正常打开 |

> 纪律：这 5 条**没有一条被我拿来单独支撑关键断言**（404 那条已在正文降级为“线索”）；其余 89 条均可点开核对。**S19–S21 新增的 15 条链接全部返回 200**。

---

## 6. 本台账的自我约束

1. 表中每条“主要返回”都是**原文里出现过的表述**，不是我转述后的加强版；带数字的都在对应链接里能搜到。
2. 检索日期集中在 2026-12-06，若来源后续改版，以链接为准。
3. 台账只记录“查了什么、查到什么、用在哪”，**不代替报告正文**；正文里每处外部结论都回了 S 编号或直链。
