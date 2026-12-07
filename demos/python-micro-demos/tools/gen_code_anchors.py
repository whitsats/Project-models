# -*- coding: utf-8 -*-
"""
同屏关键代码锚点生成器（Python 版，D8 使用）

规则与 Java 版 gen-code-anchors.mjs 一致：
- 源码里用 `# #anchor:xxx` 与 `# #/anchor:xxx` 包住要害代码块；
- 生成器读取块内每一行原文 + 真实行号，配上一行一句的大白话注释，输出 static/code-anchors.js；
- 注释条数必须与源码行数完全相等，否则生成失败（防止行号漂移）。

用法：
  python demos/python-micro-demos/tools/gen_code_anchors.py            # 生成
  python demos/python-micro-demos/tools/gen_code_anchors.py --check    # 只校验
  python demos/python-micro-demos/tools/gen_code_anchors.py --dump     # 打印块与行号
"""
from __future__ import annotations

import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
APP = ROOT / "d08_hybrid_eval" / "app.py"
OUT = ROOT / "d08_hybrid_eval" / "static" / "code-anchors.js"

TABS = [
    {
        "id": "tokenize",
        "title": "① 中文分词与切分",
        "file": "app.py",
        "anchor": "tokenize",
        "note": "中文检索第一步是切词：没有空格，就按「二元字组」切。切得太粗会漏召回，切得太细会引入噪声——这一步决定了后面 BM25 和向量能不能对上。",
        "notes": [
            "逐字符扫描：中文、英文、标点分开处理",
            "落在 CJK 统一表意文字区间，判为中文",
            "进入中文前先把英文缓冲冲掉",
            "收集中文字符，遇到边界再统一切二元组",
            "elif：英文或数字，先攒进缓冲",
            "英文/数字先攒成一个词",
            "其他字符（标点、空格）就是天然边界",
            "边界到了：先冲英文",
            "再冲中文二元组",
            "文本结束，冲掉剩余英文",
            "冲掉剩余中文",
            "去重但保留首次出现顺序：同一个词不重复计分",
            "seen 集合 + set.add 返回 None 的短路技巧",
            "同一查询里重复的词只算一次",
        ],
        "hl": {"0": "ok", "7": "ok"},
    },
    {
        "id": "bm25",
        "title": "② BM25 关键词打分",
        "file": "app.py",
        "anchor": "bm25",
        "note": "BM25 = IDF × 饱和 TF × 长度归一。它只认字面，所以「差旅」能命中、「出差」不一定；这正是需要向量召回互补的原因。",
        "notes": [
            "候选结果从空列表开始",
            "逐篇文档打分",
            "取这篇文档的 token 列表",
            "统计词频",
            "单篇得分从 0 开始",
            "只对查询里的词累加",
            "这个词在本篇出现几次",
            "没出现就跳过",
            "跳过",
            "IDF：越少见的词权重越高",
            "对数压缩，避免生僻词一家独大",
            "TF 饱和 + 长度归一：词频不是线性加分",
            "得分 = IDF × 饱和 TF，命中多个词就累加",
            "只保留有命中的文档",
            "入榜",
            "按分数倒序",
            "返回排名（名次从 1 开始，供 RRF 使用）",
        ],
        "hl": {"9": "ok", "11": "ok"},
    },
    {
        "id": "vector",
        "title": "③ 向量召回与阈值",
        "file": "app.py",
        "anchor": "vector",
        "note": "向量召回先看「意思像不像」。Demo 用哈希词袋做离线替身，保留余弦相似度的核心行为；阈值是必需的下限，否则任何片段都能被当成证据。",
        "notes": [
            "问题也编成同维度向量：同一套坐标系才能比相似度",
            "收集候选",
            "遍历所有文档向量（真实项目走向量库 ANN 检索）",
            "余弦相似度：只看方向不看长度",
            "低于阈值视为噪声，不算证据",
            "过线才入榜",
            "入榜并保留原始分",
            "按相似度倒序",
            "返回排名（供 RRF 使用）",
        ],
        "hl": {"3": "ok", "4": "ok"},
    },
    {
        "id": "rrf",
        "title": "④ RRF 融合",
        "file": "app.py",
        "anchor": "rrf",
        "note": "两路召回的分数量纲不同，不能直接相加。RRF 只认名次：1/(60+rank)，两路都靠前的文档自然浮上来。",
        "notes": [
            "融合分表：docId → 分数",
            "每一路召回各投一票",
            "enumerate 从 1 开始，名次就是 rank",
            "只认名次：1 / (60 + rank)",
            "累加：两路都靠前就更高",
            "按融合分倒序返回",
        ],
        "hl": {"3": "ok"},
    },
    {
        "id": "eval",
        "title": "⑤ Recall@5 / 引用率 / 拒答率",
        "file": "app.py",
        "anchor": "eval",
        "note": "评测不是「感觉答得不错」：Recall@5 看检索有没有把正确文档捞进前五，引用率看回答有没有真的引用它，拒答率看无答案问题有没有被挡住。",
        "notes": [
            "可回答问题：进入召回统计",
            "只要正确文档在 Top-5 里，这次召回就算成功",
            "可回答问题计数",
            "命中判定：gold 与返回 docId 有交集",
            "命中累加",
            "只对混合模式统计引用率（它才生成回答）",
            "引用率：回答里真的引用了正确文档",
            "build_answer：生成带 [n] 引用的回答",
            "真正生成了回答",
            "失败/正常都要能解释，所以统计 answered",
            "引用集合",
            "引用了正确文档才算引用成功",
            "无答案问题：必须拒答",
            "拒答率越高说明防幻觉越好",
            "无答案问题计数",
            "未召回或 Top-3 查询词覆盖率低于阈值，判定为拒答成功",
            "拒答累加",
        ],
        "hl": {"1": "ok", "6": "ok", "12": "ok"},
    },
]


def read_anchor(anchor: str):
    lines = APP.read_text(encoding="utf-8").splitlines()
    start = next((i for i, l in enumerate(lines) if f"# #anchor:{anchor}" in l), -1)
    end = next((i for i, l in enumerate(lines) if f"# #/anchor:{anchor}" in l), -1)
    if start < 0 or end <= start:
        raise SystemExit(f"找不到锚点 {anchor}")
    return [{"n": start + 2 + i, "t": lines[start + 1 + i]} for i in range(end - start - 1)]


def build() -> tuple[str, int]:
    tabs = {}
    mismatches = 0
    for tab in TABS:
        src = read_anchor(tab["anchor"])
        if len(tab["notes"]) != len(src):
            print(f"MISMATCH {tab['id']}: 注释 {len(tab['notes'])} 条，源码 {len(src)} 行")
            mismatches += 1
            continue
        lines = []
        for i, line in enumerate(src):
            row = {"n": line["n"], "t": line["t"], "c": tab["notes"][i]}
            hl = tab["hl"].get(str(i))
            if hl:
                row["hl"] = hl
            lines.append(row)
        tabs[tab["id"]] = {
            "title": tab["title"],
            "file": f"{tab['file']} · L{src[0]['n']}–L{src[-1]['n']}",
            "note": tab["note"],
            "lines": lines,
        }
    body = json.dumps(tabs, ensure_ascii=False, indent=2)
    return f"/* 由 tools/gen_code_anchors.py 生成，请勿手改：行号与源码逐字对应 */\nwindow.DEMO_CODE = {body};\n", mismatches


def main() -> int:
    mode = sys.argv[1] if len(sys.argv) > 1 else "--gen"
    if mode == "--dump":
        for tab in TABS:
            src = read_anchor(tab["anchor"])
            print(f"\n=== {tab['id']} · L{src[0]['n']}–L{src[-1]['n']} ({len(src)} 行) ===")
            for i, line in enumerate(src):
                print(f"{i}\t{line['n']}\t{line['t']}")
        return 0

    content, mismatches = build()
    if mismatches:
        print(f"FAIL: {mismatches} 个 Tab 注释数与源码行数不一致")
        return 1
    if mode == "--check":
        old = OUT.read_text(encoding="utf-8") if OUT.exists() else ""
        if old != content:
            print("FAIL: code-anchors.js 与源码不一致，请重新生成")
            return 1
        print(f"PASS d08_hybrid_eval: 锚点逐字一致（{len(TABS)} Tab，mismatches=0）")
        return 0

    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(content, encoding="utf-8")
    print(f"GEN  d08_hybrid_eval: {OUT.relative_to(ROOT)}（{len(TABS)} Tab，mismatches=0）")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
