# -*- coding: utf-8 -*-
"""
v5.1 独立口径复算 + Gate 1 冻结清单自检脚本
- 100% 复用 .tmp/analyze_jd.py 的去重、长度过滤、非开发岗/算法岗分类与词表口径
- 精确输出目标岗筛选式、分子/分母、剔除算法/研究岗前后的对比，以及 6/11 母型去重代理命中率
- 将机器可读复算结果落盘至 00-roadmap/research/_v51-target-stats.json
- 校验 v5.1 冻结版 00-selection-menu.md 与 00-gate1-card.md 内部结构与勾选项一致性
"""
import json
import os
import pathlib
import re
import sys

sys.stdout.reconfigure(encoding="utf-8")

ROOT = pathlib.Path(__file__).resolve().parents[2]
R1 = ROOT / "00-roadmap" / "raw-jds" / "第一轮"
OUT_JSON = ROOT / "00-roadmap" / "research" / "_v51-target-stats.json"

TARGETS = ["01-java", "02-backend", "03-frontend", "04-aiapp", "08-data", "09-python"]

NONDEV = re.compile(
    r"产品经理|产品专员|产品助理|项目经理|项目专员|项目主管|销售|商务|渠道|运营|市场|"
    r"售前|售后|顾问|实施顾问|讲师|培训|招聘|人事|hr|猎头|总监|总经理|文案|编辑|美工|"
    r"行政|客服专员|测试实习|实习生（非技术）"
)
ALGO = re.compile(
    r"算法|机器学习|深度学习|计算机视觉|\bcv\b|nlp|自然语言|推荐系统|数据挖掘|模型训练|"
    r"大模型训练|ai研究员|研究员|感知|slam"
)
STRICT_AI = re.compile(r"大模型|\bllm\b|智能体|\bagent\b|\brag\b|检索增强|知识库|aigc", re.I)

TECH_FOCUS = [
    ("大模型/LLM", r"大模型|\bllm\b|大语言模型|gpt|deepseek|通义|qwen|文心|豆包|kimi|chatglm"),
    ("Agent/智能体", r"智能体|\bagent\b|multi-agent|多智能体"),
    ("RAG/检索增强", r"\brag\b|检索增强|知识库问答"),
    ("知识库", r"知识库"),
    ("Prompt 工程", r"prompt|提示词"),
    ("向量库/Embedding", r"向量库|向量数据库|embedding|milvus|pgvector|chroma|qdrant|faiss|向量检索"),
    ("Function Calling/工具调用", r"function\s*calling|工具调用|tool\s*calling|插件调用"),
    ("MCP", r"\bmcp\b|model context protocol|模型上下文协议"),
    ("Spring AI", r"spring\s*ai"),
    ("LangChain4j", r"langchain4j"),
    ("LangChain", r"langchain"),
    ("LangGraph", r"langgraph"),
    ("Dify/Coze/FastGPT/RAGFlow", r"dify|coze|扣子|fastgpt|ragflow|n8n|工作流编排"),
    ("Python", r"python"),
    ("FastAPI", r"fastapi"),
    ("Java", r"\bjava\b|\bj2ee\b"),
    ("Spring Boot", r"spring\s*boot|springboot"),
]

# 与 analyze_jd.py SCEN 同源的场景桶代理正则（仅用于去重代理命中测算）
SCEN_RX = {
    "A1": r"电商|商城|订单|交易|购物|零售|秒杀|促销|新零售|店铺",
    "A2": r"\berp\b|进销存|库存|仓储|\bwms\b|出入库|盘点|供应链管理",
    "A4": r"\bcrm\b|客户关系|客户管理|会员|营销|私域|积分",
    "B1": r"\boa\b|审批|工作流|流程引擎|办公自动化|协同办公|签核",
    "B3": r"财务|费控|报销|发票|结算中心|税务|会计",
    "C1": r"客服|工单|售后|呼叫中心|在线咨询|服务单",
    "D1": r"数据平台|数据仓库|数仓|\bbi\b|报表|指标体系|数据中台|大屏|数据分析平台",
    "I1": r"教育|在线学习|课程|教务|学员|考试|题库|培训平台",
    "K1": r"支付|对账|清算|风控|信贷|保险|证券|银行|金融|基金|理财|贷后|征信",
    "L1": r"知识库|\brag\b|检索增强|文档解析|向量|语义检索",
    "N4": r"\bocr\b|文档解析|pdf解析|版面分析|合同|票据|发票|证照",
}


def clean(s):
    if not s:
        return ""
    s = str(s)
    s = re.sub(r"<[^>]{1,120}>", " ", s)
    s = re.sub(r"&[a-zA-Z]{2,8};", " ", s)
    s = re.sub(r"https?://\S+", " ", s)
    s = re.sub(r"[\w.+-]+@[\w-]+\.[\w.]+", " ", s)
    s = re.sub(r"(微信|电话|手机|联系|简历投递)[:：]?\s*[0-9\-]{6,}", " ", s)
    s = re.sub(r"1[3-9]\d{9}", " ", s)
    s = re.sub(r"\s+", " ", s)
    return s.strip()


def pct(n, d):
    return 0.0 if not d else round(100.0 * n / d, 1)


def compute_jd_stats():
    raw = []
    for code in TARGETS:
        arr = json.loads((R1 / f"zl-{code}.json").read_text(encoding="utf-8"))
        for r in arr:
            r["_file"] = code
        raw.extend(arr)

    seen, dedup = set(), []
    for r in raw:
        key = (clean(r.get("companyName", "")), clean(r.get("title", "")).lower(), clean(r.get("city", "")))
        if key in seen:
            continue
        seen.add(key)
        dedup.append(r)

    valid = [r for r in dedup if len(clean(r.get("description", ""))) >= 120]
    dev_all = []
    for r in valid:
        t = clean(r.get("title", "")).lower()
        if NONDEV.search(t):
            continue
        r["_is_algo"] = bool(ALGO.search(t))
        desc = clean(r.get("description", ""))
        skills = r.get("skills") or []
        r["_hay"] = (t + " " + desc + " " + " ".join(clean(s) for s in skills)).lower()
        dev_all.append(r)

    dev_eng = [r for r in dev_all if not r["_is_algo"]]
    algo_all = [r for r in dev_all if r["_is_algo"]]

    by_dir_dev = {c: [r for r in dev_all if r["_file"] == c] for c in TARGETS}
    by_dir_eng = {c: [r for r in dev_eng if r["_file"] == c] for c in TARGETS}

    # 目标岗子集（同时输出含算法 vs 剔除算法/研究岗）
    java_ai_all = [r for r in by_dir_dev["01-java"] if STRICT_AI.search(r["_hay"])]
    java_ai_eng = [r for r in by_dir_eng["01-java"] if STRICT_AI.search(r["_hay"])]
    aiapp_all = by_dir_dev["04-aiapp"]
    aiapp_eng = by_dir_eng["04-aiapp"]

    def count_kw(rows):
        d = len(rows)
        out = {}
        for name, pat in TECH_FOCUS:
            rx = re.compile(pat, re.I)
            n = sum(1 for r in rows if rx.search(r["_hay"]))
            out[name] = {"n": n, "d": d, "pct": pct(n, d)}
        return out

    # 去重场景代理命中（基数 = dev_all 2260 及 dev_eng 2212）
    core6 = ["A2", "B1", "B3", "C1", "D1", "L1"]
    core11 = ["A1", "A2", "A4", "B1", "B3", "C1", "D1", "I1", "K1", "L1", "N4"]

    def proxy_union(rows, codes):
        rxs = [re.compile(SCEN_RX[c], re.I) for c in codes]
        n = sum(1 for r in rows if any(rx.search(r["_hay"]) for rx in rxs))
        return {"n": n, "d": len(rows), "pct": pct(n, len(rows))}

    stats = {
        "pipeline": {
            "r1_raw": len(raw),
            "r1_dedup": len(dedup),
            "r1_valid": len(valid),
            "r1_dev_all": len(dev_all),
            "r1_algo_in_dev": len(algo_all),
            "r1_dev_eng_no_algo": len(dev_eng),
            "java_in_dev_all": {"n": len(by_dir_dev["01-java"]), "d": len(dev_all), "pct": pct(len(by_dir_dev["01-java"]), len(dev_all))},
            "java_in_dev_eng": {"n": len(by_dir_eng["01-java"]), "d": len(dev_eng), "pct": pct(len(by_dir_eng["01-java"]), len(dev_eng))},
            "aiapp_algo_count": sum(1 for r in aiapp_all if r["_is_algo"]),
        },
        "filter_rules": {
            "dedup_key": "(companyName, title.lower(), city)",
            "valid_desc": "len(clean(description)) >= 120",
            "exclude_nondev": NONDEV.pattern,
            "exclude_algo": ALGO.pattern,
            "strict_ai": STRICT_AI.pattern,
            "java_ai_eng": "_file == '01-java' AND not NONDEV AND not ALGO AND STRICT_AI(title+desc+skills)",
            "aiapp_eng": "_file == '04-aiapp' AND not NONDEV AND not ALGO",
        },
        "subsets": {
            "java_ai_with_algo": {"n": len(java_ai_all), "stats": count_kw(java_ai_all)},
            "java_ai_no_algo": {"n": len(java_ai_eng), "stats": count_kw(java_ai_eng)},
            "aiapp_with_algo": {"n": len(aiapp_all), "stats": count_kw(aiapp_all)},
            "aiapp_no_algo": {"n": len(aiapp_eng), "stats": count_kw(aiapp_eng)},
        },
        "scenario_proxy_union_dedup": {
            "note": "宽口径关键词代理并集去重命中率（仅作文本代理参考，不作为市场或课程覆盖率）",
            "core6_in_dev2260": proxy_union(dev_all, core6),
            "core11_in_dev2260": proxy_union(dev_all, core11),
            "core6_in_eng2212": proxy_union(dev_eng, core6),
            "core11_in_eng2212": proxy_union(dev_eng, core11),
        },
    }
    OUT_JSON.write_text(json.dumps(stats, ensure_ascii=False, indent=2), encoding="utf-8")
    return stats


def check_v51_docs():
    errors = []
    menu = (ROOT / "00-roadmap" / "00-selection-menu.md").read_text(encoding="utf-8")
    card = (ROOT / "00-roadmap" / "00-gate1-card.md").read_text(encoding="utf-8")

    # 1. 表 1 与 表 1.1 11 母型一致
    sec1 = menu.split("### 1.1")[0]
    sec11 = menu.split("### 1.1")[1].split("### 1.2")[0]
    sec12 = menu.split("### 1.2")[1].split("## 表 2")[0]
    sec3 = menu.split("## 表 3")[1].split("## 表 4")[0]
    sec4 = menu.split("## 表 4")[1].split("## 5.")[0]

    expected_11 = {"A1", "A2", "A4", "B1", "B3", "C1", "D1", "I1", "K1", "L1", "N4"}
    t1 = re.findall(r"^\|\s*\[x\]\s*\|\s*([A-N]\d+)\s*\|", sec1, re.M)
    t11 = re.findall(r"^\|\s*\[x\]\s*\|\s*\*\*([A-N]\d+)\*\*", sec11, re.M)
    t12 = re.findall(r"^\|\s*\[x\]\s*\|", sec12, re.M)
    if set(t1) != expected_11 or len(t1) != 11:
        errors.append(f"表 1 勾选项不符: {t1}")
    if set(t11) != expected_11 or len(t11) != 11:
        errors.append(f"表 1.1 勾选项不符: {t11}")
    if len(t12) != 3:
        errors.append(f"表 1.2 应勾 3 条 AI 主线，实测 {len(t12)}")

    # 2. 表 3: M0-M16 共 17 模块、20 整讲、100%
    m_rows = re.findall(r"^\|\s*\[x\]\s*\|\s*\*\*(M\d+)\*\*[^|]*\|[^|]*\|\s*(\d+)\s*讲\s*\|\s*(\d+)%\s*\|[^|]*\|([^|]*)\|", sec3, re.M)
    m_ids = [r[0] for r in m_rows]
    m_sessions = sum(int(r[1]) for r in m_rows)
    m_pcts = sum(int(r[2]) for r in m_rows)
    m_demos = set(re.findall(r"`(D\d+)`", " ".join(r[3] for r in m_rows)))
    if m_ids != [f"M{i}" for i in range(17)]:
        errors.append(f"表 3 模块编号不符: {m_ids}")
    if m_sessions != 20 or m_pcts != 100:
        errors.append(f"表 3 课时/占比不符: sessions={m_sessions}, pct={m_pcts}%")

    # 3. 表 4: D1-D10 共 10 Demo (Java 8 + Python 2) 且双向引用一致
    d_rows = re.findall(r"^\|\s*\[x\]\s*\|\s*\*\*(D\d+)\*\*[^|]*\|([^|]*)\|[^|]*\|\s*(Java|Python)\s*\|", sec4, re.M)
    d_ids = [r[0] for r in d_rows]
    d_langs = [r[2] for r in d_rows]
    d_mods = set(re.findall(r"`(M\d+)`", " ".join(r[1] for r in d_rows)))
    if d_ids != [f"D{i}" for i in range(1, 11)]:
        errors.append(f"表 4 Demo 编号不符: {d_ids}")
    if d_langs.count("Java") != 8 or d_langs.count("Python") != 2:
        errors.append(f"表 4 语言分布不符: Java={d_langs.count('Java')}, Python={d_langs.count('Python')}")
    if m_demos != set(d_ids):
        errors.append(f"表 3 关联 Demo 与表 4 不一致: {m_demos ^ set(d_ids)}")
    if not d_mods.issubset(set(m_ids)):
        errors.append(f"表 4 引用了未勾选模块: {d_mods - set(m_ids)}")

    # 4. 速览卡 7 条全勾
    card_checked = re.findall(r"^- \[x\] (9\.\d)", card, re.M)
    if card_checked != [f"9.{i}" for i in range(1, 8)]:
        errors.append(f"速览卡勾选不符: {card_checked}")

    return errors


if __name__ == "__main__":
    if R1.exists():
        s = compute_jd_stats()
    else:
        print("NOTE: raw-jds not present in this checkout; skipping JD recompute and running doc checks only.")
        s = None
    if s is not None:
        p = s["pipeline"]
        print(f"PIPELINE: raw={p['r1_raw']} -> dedup={p['r1_dedup']} -> valid={p['r1_valid']} -> dev_all={p['r1_dev_all']} (algo={p['r1_algo_in_dev']}, eng_no_algo={p['r1_dev_eng_no_algo']})")
        print(f"JAVA_SHARE: dev_all={p['java_in_dev_all']} | eng_no_algo={p['java_in_dev_eng']} | aiapp_algo={p['aiapp_algo_count']}")
        print("PROXY_UNION:", json.dumps(s["scenario_proxy_union_dedup"], ensure_ascii=False))
        print("\n--- TARGET SUBSET COMPARISON (no_algo vs with_algo) ---")
        for label in ["java_ai_no_algo", "aiapp_no_algo", "java_ai_with_algo", "aiapp_with_algo"]:
            sub = s["subsets"][label]
            print(f"\n[{label}] denom={sub['n']}")
            for k, v in sub["stats"].items():
                print(f"  {k:<24}: {v['n']:3d}/{v['d']} ({v['pct']:5.1f}%)")

    errs = check_v51_docs()
    print("\n--- V5.1 DOC CONSISTENCY ---")
    if errs:
        for e in errs:
            print("FAIL:", e)
        sys.exit(1)
    print("PASS: v5.1 冻结清单（11 母型 / 3 AI 主线 / M0-M16 20 讲 100% / D1-D10 Java8+Py2 双向一致 / 速览卡 7/7）全部通过")
