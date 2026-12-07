# -*- coding: utf-8 -*-
"""
同屏关键代码锚点生成器（Python 版，D8 / D10 多模块共用）

规则与 Java 版 gen-code-anchors.mjs 一致：
- 源码里用 `# #anchor:xxx` 与 `# #/anchor:xxx` 包住要害代码块；
- 生成器读取块内每一行原文 + 真实行号，配上一行一句的大白话注释，输出 static/code-anchors.js；
- 注释条数必须与源码行数完全相等，否则生成失败（防止行号漂移）。

用法：
  python demos/python-micro-demos/tools/gen_code_anchors.py            # 生成全部模块
  python demos/python-micro-demos/tools/gen_code_anchors.py --check    # 只校验（mismatches 必须为 0）
  python demos/python-micro-demos/tools/gen_code_anchors.py --dump d10 # 打印某模块锚点与行号
"""
from __future__ import annotations

import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]

MODULES: dict[str, dict] = {
    "d08_hybrid_eval": {
        "out": "d08_hybrid_eval/static/code-anchors.js",
        "tabs": [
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
        ],
    },
    "d10_langgraph_agent": {
        "out": "d10_langgraph_agent/static/code-anchors.js",
        "tabs": [
            {
                "id": "build",
                "title": "① StateGraph 构图",
                "file": "app.py",
                "anchor": "build",
                "note": "编排不是「让模型自己决定下一步」，而是把可能路径画成图：节点是动作，边是条件。图画完，能走多远、在哪停、谁批准，全是代码说了算。",
                "notes": [
                    "输入状态类型，图上的节点共享这份状态",
                    "登记分类路由",
                    "登记知识问答",
                    "登记工单草稿",
                    "登记人工审批断点",
                    "登记批准后才执行的提交",
                    "登记驳回处理",
                    "登记循环排查",
                    "登记终止护栏",
                    "",
                    "图从路由开始",
                    "根据意图和剩余预算选下一跳",
                    "预算足够时可以查知识",
                    "预算足够时可以起草工单",
                    "预算足够时可以开始排查",
                    "预算耗尽时直接收口",
                    "路由映射结束",
                    "问答完成后结束",
                    "起草后再检查还能否提交",
                    "有预算则允许进入审批断点",
                    "预算不足提前收口",
                    "草稿条件边结束",
                    "根据人工结论和剩余预算分支",
                    "批准后进入提交",
                    "驳回直接结束工单路径",
                    "预算用完时终止提交",
                    "审批分支映射结束",
                    "提交后结束本次图执行",
                    "驳回后结束本次图执行",
                    "每次排查后判断还有没有下一步预算",
                    "还有预算时再查一轮",
                    "预算用完时到护栏节点",
                    "循环映射结束",
                    "护栏收口后结束",
                    "",
                    "内存检查点保存同一进程的挂起状态",
                    "编译图并装配内存检查点",
                ],
                "hl": {"15": "bad", "18": "ok", "22": "ok", "29": "ok"},
            },
            {
                "id": "route",
                "title": "② 意图路由节点",
                "file": "app.py",
                "anchor": "route",
                "note": "路由是图的第一跳：一次分类决定走只读问答、建工单还是排查循环。分流清楚，后面的节点就不用互相猜。",
                "notes": [
                    "拿到用户问题",
                    "步数 +1：护栏统计的就是这个数",
                    "命中「工单 / 投诉 / 变更 / 转人工」",
                    "意图=建工单：这条路必须人工审批",
                    "轨迹写清步数与意图，页面直接展示",
                    "命中「排查 / 循环 / 重试 / 定位」",
                    "意图=自动排查：这条路带步数护栏",
                    "轨迹里注明「带护栏」，课上好解释",
                    "兜底：默认走只读问答",
                    "只读问答不需要审批，直接答",
                ],
                "hl": {"2": "ok", "5": "ok"},
            },
            {
                "id": "knowledge",
                "title": "③ 知识问答（只读直出）",
                "file": "app.py",
                "anchor": "knowledge",
                "note": "只读路径必须能「答不出来」：命中知识条目才答，没命中就明说没依据。拒答是能力，不是失败。",
                "notes": [
                    "拿到用户问题",
                    "步数 +1",
                    "关键词命中第一条知识：真实项目里换成向量召回",
                    "一条都没命中",
                    "没命中也要给结构化结果，不能只返回空",
                    "明确说「没有依据」，不编答案",
                    "状态标记为无证据",
                    "步数照样累计",
                    "轨迹记录「安全拒答」",
                    "未命中分支收口",
                    "命中：组装带出处的回答",
                    "答案里带标题、正文和来源编号",
                    "状态 COMPLETED",
                    "步数累计",
                    "轨迹记录命中了哪一条",
                    "返回：只读路径到此结束",
                ],
                "hl": {"3": "bad", "10": "ok"},
            },
            {
                "id": "approval",
                "title": "④ HITL 人工审批断点",
                "file": "app.py",
                "anchor": "approval",
                "note": "interrupt() 把图挂起并释放线程，人工给结论后按 thread_id 恢复。注意注释里的坑：恢复时整个节点会重跑，副作用不能写在 interrupt 之前。",
                "notes": [
                    "坑：恢复时整个节点重跑，副作用不能写在 interrupt 之前",
                    "interrupt：把当前状态挂起，等人工结论",
                    "告诉审批人这是什么类型的断点",
                    "把草稿完整交给审批人",
                    "写清为什么必须人工确认",
                    "给前端两个可选动作",
                    "阻塞点：没有 resume 就一直停在这里，但不占线程",
                    "恢复后拿到人工结论",
                    "备注可选，用来解释批准或驳回原因",
                    "批准分支",
                    "批准后返回状态更新",
                    "记下决策，条件边据此选下一跳",
                    "状态标记 APPROVED",
                    "轨迹记录人工批准",
                    "批准分支收口",
                    "其余情况一律按驳回处理（默认安全）",
                    "记下决策为 reject",
                    "状态标记 REJECTED",
                    "回答里说明草稿未落库",
                    "轨迹记录人工驳回",
                    "返回：节点结束，条件边决定走 rejected",
                ],
                "hl": {"0": "bad", "1": "ok", "9": "ok"},
            },
            {
                "id": "guard",
                "title": "⑤ 最大步数护栏",
                "file": "app.py",
                "anchor": "guard",
                "note": "进入下一业务节点前检查步数。路由、问答、起草、排查、提交计步，审批和护栏收口不计步。",
                "notes": [
                    "当前已经走了几步",
                    "上限来自请求参数，默认 4",
                    "到上限了",
                    "转向护栏节点：不抛异常、不死循环",
                    "没到上限：再跑一轮",
                ],
                "hl": {"2": "ok", "3": "ok"},
            },
            {
                "id": "resume",
                "title": "⑥ 恢复执行与契约",
                "file": "app.py",
                "anchor": "resume",
                "note": "恢复只做一件事：把人工结论通过 Command(resume=...) 送回 interrupt 的返回值位置。Java 主后端调 Python 时，也就是一个 HTTP 请求 + 一个 threadId。",
                "notes": [
                    "恢复入口：只需要 threadId + 人工结论",
                    "恢复的本质是把结论送回 interrupt 的返回值",
                    "用 threadId 找回那条挂起的执行",
                    "Command(resume=...)：langgraph 从这个断点继续",
                    "恢复后的状态与首次执行完全同构",
                ],
                "hl": {"3": "ok"},
            },
        ],
    },
}


def module_dir(name: str) -> pathlib.Path:
    return ROOT / name


def read_anchor(name: str, file: str, anchor: str) -> list[dict]:
    path = module_dir(name) / file
    lines = path.read_text(encoding="utf-8").splitlines()
    start = next((i for i, l in enumerate(lines) if f"# #anchor:{anchor}" in l), -1)
    end = next((i for i, l in enumerate(lines) if f"# #/anchor:{anchor}" in l), -1)
    if start < 0 or end <= start:
        raise SystemExit(f"找不到锚点 {anchor}（{name}/{file}）")
    return [{"n": start + 2 + i, "t": lines[start + 1 + i]} for i in range(end - start - 1)]


def build(name: str, cfg: dict) -> tuple[str, int]:
    tabs = {}
    mismatches = 0
    for tab in cfg["tabs"]:
        src = read_anchor(name, tab["file"], tab["anchor"])
        if len(tab["notes"]) != len(src):
            print(f"MISMATCH {name}/{tab['id']}: 注释 {len(tab['notes'])} 条，源码 {len(src)} 行"
                  f"（L{src[0]['n']}–L{src[-1]['n']}）")
            mismatches += 1
            continue
        rows = []
        for i, line in enumerate(src):
            row = {"n": line["n"], "t": line["t"], "c": tab["notes"][i]}
            hl = tab["hl"].get(str(i))
            if hl:
                row["hl"] = hl
            rows.append(row)
        tabs[tab["id"]] = {
            "title": tab["title"],
            "file": f"{tab['file']} · L{src[0]['n']}–L{src[-1]['n']}",
            "note": tab["note"],
            "lines": rows,
        }
    body = json.dumps(tabs, ensure_ascii=False, indent=2)
    return f"/* 由 tools/gen_code_anchors.py 生成，请勿手改：行号与源码逐字对应 */\nwindow.DEMO_CODE = {body};\n", mismatches


def main() -> int:
    mode = sys.argv[1] if len(sys.argv) > 1 else "--gen"
    if mode == "--dump":
        target = sys.argv[2] if len(sys.argv) > 2 else ""
        for name, cfg in MODULES.items():
            if target and not name.startswith(target):
                continue
            for tab in cfg["tabs"]:
                src = read_anchor(name, tab["file"], tab["anchor"])
                print(f"\n=== {name} / {tab['id']} · {tab['file']} · L{src[0]['n']}–L{src[-1]['n']}"
                      f" ({len(src)} 行) ===")
                for i, line in enumerate(src):
                    print(f"{i}\t{line['n']}\t{line['t']}")
        return 0

    failed = 0
    for name, cfg in MODULES.items():
        content, mismatches = build(name, cfg)
        if mismatches:
            print(f"FAIL {name}: {mismatches} 个 Tab 注释数与源码行数不一致")
            failed += 1
            continue
        out = ROOT / cfg["out"]
        if mode == "--check":
            old = out.read_text(encoding="utf-8") if out.exists() else ""
            if old != content:
                print(f"FAIL {name}: {cfg['out']} 与源码不一致，请重新生成")
                failed += 1
            else:
                print(f"PASS {name}: 锚点逐字一致（{len(cfg['tabs'])} Tab，mismatches=0）")
        else:
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_text(content, encoding="utf-8")
            print(f"GEN  {name}: {cfg['out']}（{len(cfg['tabs'])} Tab，mismatches=0）")
    return 1 if failed else 0


if __name__ == "__main__":
    raise SystemExit(main())
