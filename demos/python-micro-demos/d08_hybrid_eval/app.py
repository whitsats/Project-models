# -*- coding: utf-8 -*-
"""
D8 混合检索三列对比 + 20 题评测小台（M10 + M14）

设计取向：
- 完全离线：向量用「哈希词袋」替身，BM25 自己实现，不依赖任何 API Key；
- 结果可复现：同一问题、同一语料，每次跑出的名次与指标完全一致；
- 只演示三件事：① 纯向量 / 纯 BM25 / 混合+RRF 的召回差异；② Recall@5 怎么算；③ 拒答率怎么统计。

启动：uv run uvicorn d08_hybrid_eval.app:app --host 127.0.0.1 --port 18088
"""
from __future__ import annotations

import hashlib
import math
import pathlib
import time
import uuid
from collections import Counter
from contextvars import ContextVar
from typing import Any

from fastapi import FastAPI, Query, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from starlette.exceptions import HTTPException as StarletteHTTPException

from .data import DOCS, QUESTIONS

trace_id_var: ContextVar[str] = ContextVar("trace_id", default="-")


def trace_id() -> str:
    return trace_id_var.get()


def shell(code: int, biz: str, message: str, data: Any = None) -> dict[str, Any]:
    return {"code": code, "bizCode": biz, "message": message, "data": data, "traceId": trace_id()}


def ok(data: Any) -> dict[str, Any]:
    return shell(0, "OK", "ok", data)


def fail(status: int, biz: str, message: str) -> JSONResponse:
    return JSONResponse(status_code=status, content=shell(status, biz, message, None))


class BizError(Exception):
    def __init__(self, status: int, biz: str, message: str) -> None:
        self.status = status
        self.biz = biz
        self.message = message


app = FastAPI(title="D8 混合检索评测", version="1.0.0")


@app.middleware("http")
async def trace_middleware(request: Request, call_next):
    tid = "tr-" + uuid.uuid4().hex[:8]
    token = trace_id_var.set(tid)
    try:
        response = await call_next(request)
        response.headers["X-Trace-Id"] = tid
        return response
    finally:
        trace_id_var.reset(token)


@app.exception_handler(BizError)
async def on_biz(_: Request, exc: BizError):
    return fail(exc.status, exc.biz, exc.message)


@app.exception_handler(RequestValidationError)
async def on_validation(_: Request, exc: RequestValidationError):
    first = exc.errors()[0] if exc.errors() else {}
    loc = ".".join(str(x) for x in first.get("loc", []))
    return fail(400, "BAD_PARAM", f"请求参数格式不正确：{loc}")


@app.exception_handler(StarletteHTTPException)
async def on_http(_: Request, exc: StarletteHTTPException):
    return fail(exc.status_code, "HTTP_" + str(exc.status_code), str(exc.detail))


# ---------------------------------------------------------------- 分词

STOP = {"的", "了", "是", "在", "有", "和", "与", "及", "吗", "呢", "怎么", "什么", "多少"}


def tokenize(text: str) -> list[str]:
    """英文按词、中文按二元字组；不引第三方分词器，保证离线且可复现。"""
    out: list[str] = []
    cjk: list[str] = []
    ascii_buf = ""

    def flush_ascii() -> None:
        nonlocal ascii_buf
        if len(ascii_buf) > 1 and ascii_buf not in STOP:
            out.append(ascii_buf)
        ascii_buf = ""

    def flush_cjk() -> None:
        nonlocal cjk
        if len(cjk) == 1:
            if cjk[0] not in STOP:
                out.append(cjk[0])
        else:
            for i in range(len(cjk) - 1):
                out.append(cjk[i] + cjk[i + 1])
        cjk = []

    # #anchor:tokenize
    for ch in text.lower():
        if "\u4e00" <= ch <= "\u9fff":
            flush_ascii()
            cjk.append(ch)
        elif ch.isalnum():
            ascii_buf += ch
        else:
            flush_ascii()
            flush_cjk()
    flush_ascii()
    flush_cjk()
    # 去重但保留首次出现的顺序：同一个词不重复计分
    seen: set[str] = set()
    return [t for t in out if not (t in seen or seen.add(t))]
    # #/anchor:tokenize


DOC_TOKENS = {d["id"]: tokenize(d["title"] + " " + d["text"]) for d in DOCS}


# ---------------------------------------------------------------- BM25

K1 = 1.5
B = 0.75


def bm25_scores(query_tokens: list[str]) -> list[tuple[str, float]]:
    n_docs = len(DOCS)
    avg_len = sum(len(v) for v in DOC_TOKENS.values()) / max(n_docs, 1)
    df = Counter()
    for tokens in DOC_TOKENS.values():
        df.update(set(tokens))

    # #anchor:bm25
    scored: list[tuple[str, float]] = []
    for doc in DOCS:
        tokens = DOC_TOKENS[doc["id"]]
        tf = Counter(tokens)
        score = 0.0
        for q in query_tokens:
            f = tf.get(q, 0)
            if f == 0:
                continue
            # IDF：越少见的词权重越高
            idf = math.log(1 + (n_docs - df[q] + 0.5) / (df[q] + 0.5))
            # TF 饱和 + 长度归一：词频不是线性加分
            score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * len(tokens) / avg_len))
        if score > 0:
            scored.append((doc["id"], score))
    scored.sort(key=lambda x: x[1], reverse=True)
    return scored
    # #/anchor:bm25


# ---------------------------------------------------------------- 向量

DIM = 256
MIN_VECTOR_SCORE = 0.25
# 融合门槛：向量分低于它的不进 RRF（展示列仍保留，用来看「弱匹配长什么样」）
MIN_FUSION_VECTOR = 0.32
# 拒答阈值：Top-3 里最高的查询词覆盖率低于它，就认为「没有足够证据」
MIN_COVERAGE = 0.2


def embed(tokens: list[str]) -> list[float]:
    vec = [0.0] * DIM
    for t in tokens:
        digest = hashlib.md5(t.encode("utf-8")).hexdigest()
        vec[int(digest[:8], 16) % DIM] += 1.0
    norm = math.sqrt(sum(x * x for x in vec))
    return [x / norm for x in vec] if norm else vec


DOC_VECTORS = {d["id"]: embed(DOC_TOKENS[d["id"]]) for d in DOCS}


def cosine(a: list[float], b: list[float]) -> float:
    return sum(x * y for x, y in zip(a, b))


def vector_scores(query_tokens: list[str]) -> list[tuple[str, float]]:
    # #anchor:vector
    qv = embed(query_tokens)
    scored: list[tuple[str, float]] = []
    for doc_id, dv in DOC_VECTORS.items():
        score = cosine(qv, dv)
        # 低于阈值视为噪声：检索必须有下限，否则任何片段都能当证据
        if score >= MIN_VECTOR_SCORE:
            scored.append((doc_id, score))
    scored.sort(key=lambda x: x[1], reverse=True)
    return scored
    # #/anchor:vector


# ---------------------------------------------------------------- RRF 与检索

RRF_K = 60


def rrf_fuse(ranked_lists: list[list[tuple[str, float]]], k: int = RRF_K) -> list[tuple[str, float]]:
    # #anchor:rrf
    fused: dict[str, float] = {}
    for ranked in ranked_lists:
        for rank, (doc_id, _score) in enumerate(ranked, start=1):
            # 只认名次：1 / (60 + rank)，不同路的分数不可比
            fused[doc_id] = fused.get(doc_id, 0.0) + 1.0 / (k + rank)
    return sorted(fused.items(), key=lambda x: x[1], reverse=True)
    # #/anchor:rrf


def retrieve(query: str, mode: str, top_k: int = 5) -> list[dict[str, Any]]:
    tokens = tokenize(query)
    vector = vector_scores(tokens)[:top_k]
    bm25 = bm25_scores(tokens)[:top_k]
    if mode == "vector":
        ranked, score_key = vector, "vector"
    elif mode == "bm25":
        ranked, score_key = bm25, "bm25"
    elif mode == "hybrid":
        # 融合前先去掉向量的弱匹配：否则一条噪声向量就能把正确结果挤出第一名
        strong_vector = [x for x in vector if x[1] >= MIN_FUSION_VECTOR]
        ranked = rrf_fuse([strong_vector, bm25])[:top_k]
        score_key = "rrf"
    else:
        raise BizError(400, "BAD_MODE", "mode 只支持 vector / bm25 / hybrid")

    by_id = {d["id"]: d for d in DOCS}
    vmap, bmap = dict(vector), dict(bm25)
    rows: list[dict[str, Any]] = []
    for rank, (doc_id, score) in enumerate(ranked, start=1):
        rows.append(
            {
                "rank": rank,
                "docId": doc_id,
                "title": by_id[doc_id]["title"],
                "dept": by_id[doc_id]["dept"],
                "snippet": by_id[doc_id]["text"][:90],
                "score": round(score, 4),
                "scoreKind": score_key,
                "coverage": round(len(set(tokens) & set(DOC_TOKENS[doc_id])) / max(len(tokens), 1), 4),
                "vectorScore": round(vmap.get(doc_id, 0.0), 4),
                "bm25Score": round(bmap.get(doc_id, 0.0), 4),
            }
        )
    return rows


def is_refused(rows: list[dict[str, Any]]) -> bool:
    """没有召回，或 Top-3 里最高的查询词覆盖率低于阈值，都算「没有足够证据」，必须拒答。"""
    return not rows or max((r.get("coverage", 0.0) for r in rows[:3]), default=0.0) < MIN_COVERAGE


def build_answer(query: str, rows: list[dict[str, Any]]) -> dict[str, Any]:
    """带引用作答：没有召回就拒答，有召回则每条结论挂 [n]。"""
    if is_refused(rows):
        return {"refused": True, "bizCode": "REFUSED_NO_EVIDENCE", "text": "", "citations": []}
    lines = ["根据检索到的原文片段："]
    for i, row in enumerate(rows, start=1):
        lines.append(f"[{i}]《{row['title']}》：{row['snippet']}")
    lines.append("以上结论均来自检索片段；未检索到的内容不做推测。")
    return {
        "refused": False,
        "bizCode": "OK",
        "text": "\n".join(lines),
        "citations": [{"docId": r["docId"], "title": r["title"]} for r in rows],
    }


# ---------------------------------------------------------------- 评测

def run_eval() -> dict[str, Any]:
    modes = ["vector", "bm25", "hybrid"]
    summary: dict[str, Any] = {}
    per_question: list[dict[str, Any]] = []

    for mode in modes:
        recall_hits = 0
        answerable = 0
        citation_hits = 0
        answered = 0
        refused_unanswerable = 0
        unanswerable = 0
        results_total = 0

        for q in QUESTIONS:
            rows = retrieve(q["query"], mode, top_k=5)
            ids = [r["docId"] for r in rows]
            results_total += len(rows)
            # #anchor:eval
            if q["gold"]:
                # 可回答问题：只要正确文档在 Top-5 里，就算这次召回成功
                answerable += 1
                hit = bool(set(q["gold"]) & set(ids))
                recall_hits += 1 if hit else 0
                if mode == "hybrid":
                    # 引用率：回答里真的引用了正确文档，而不只是“检索到了”
                    ans = build_answer(q["query"], rows)
                    if not ans["refused"]:
                        answered += 1
                        cited = {c["docId"] for c in ans["citations"]}
                        citation_hits += 1 if set(q["gold"]) & cited else 0
            else:
                # 无答案问题：系统必须拒答，拒答率越高说明防幻觉越好
                unanswerable += 1
                if is_refused(rows):
                    refused_unanswerable += 1
            # #/anchor:eval

            if mode == "hybrid":
                per_question.append(
                    {
                        "id": q["id"],
                        "query": q["query"],
                        "gold": q["gold"],
                        "top": ids,
                        "recall5": bool(set(q["gold"]) & set(ids)) if q["gold"] else None,
                        "refused": is_refused(rows),
                        "expectRefusal": not q["gold"],
                    }
                )

        summary[mode] = {
            "recall5": round(recall_hits / answerable, 4) if answerable else 0.0,
            "citationRate": round(citation_hits / answerable, 4) if answerable else 0.0,
            "refusalRate": round(refused_unanswerable / unanswerable, 4) if unanswerable else 0.0,
            "answerable": answerable,
            "unanswerable": unanswerable,
            "avgResults": round(results_total / len(QUESTIONS), 2),
        }
        if mode == "hybrid":
            summary[mode]["falseRefusalRate"] = round((answerable - answered) / answerable, 4) if answerable else 0.0

    return {
        "questions": len(QUESTIONS),
        "modes": summary,
        "rows": per_question,
        "definition": {
            "recall5": "正确答案出现在前 5 条的问题数 / 可回答问题数",
            "citationRate": "回答引用了正确文档的问题数 / 可回答问题数（仅混合模式统计）",
            "refusalRate": "无答案问题被正确拒答的比例（越高越好）",
            "falseRefusalRate": "可回答问题被拒答的比例（仅混合模式统计）",
        },
    }


# ---------------------------------------------------------------- 接口

@app.get("/api/overview")
def overview():
    return ok(
        {
            "docs": len(DOCS),
            "questions": len(QUESTIONS),
            "dim": DIM,
            "rrfK": RRF_K,
            "minVectorScore": MIN_VECTOR_SCORE,
            "embedding": "离线哈希词袋向量（demo 替身，不联网、无需 Key）",
            "python": "3.12 / uv",
            "hint": "纯向量 / 纯 BM25 / 混合+RRF 三列同屏；Tab ② 一键跑 20 题评测",
        }
    )


@app.get("/api/search")
def search(q: str = Query(default=""), topK: int = Query(default=5, ge=1, le=10)):
    if not q.strip():
        raise BizError(400, "BAD_QUERY", "缺少必填参数：q")
    if len(q.strip()) > 200:
        raise BizError(400, "BAD_QUERY", "q 不能超过 200 字")
    start = time.perf_counter()
    gold = next((item["gold"] for item in QUESTIONS if item["query"] == q.strip()), [])
    data = {
        "query": q.strip(),
        "gold": gold,
        "columns": {
            "vector": retrieve(q, "vector", topK),
            "bm25": retrieve(q, "bm25", topK),
            "hybrid": retrieve(q, "hybrid", topK),
        },
        "elapsedMs": round((time.perf_counter() - start) * 1000, 2),
    }
    return ok(data)


@app.post("/api/eval")
async def evaluate(request: Request):
    """POST 必须带 JSON Content-Type：缺了直接 415，绝不默默当成空请求。"""
    ctype = request.headers.get("content-type", "").lower()
    if "application/json" not in ctype:
        raise BizError(415, "UNSUPPORTED_MEDIA_TYPE", "请使用 Content-Type: application/json")
    start = time.perf_counter()
    if "latest" in EVAL_CACHE:
        data = dict(EVAL_CACHE["latest"])
        data["cached"] = True
    else:
        base = run_eval()
        EVAL_CACHE["latest"] = base
        data = dict(base)
        data["cached"] = False
    data["elapsedMs"] = round((time.perf_counter() - start) * 1000, 2)
    return ok(data)


@app.post("/api/reset")
def reset():
    """真实复位：清空本进程内的评测缓存（语料为只读常量，无需重建）。"""
    EVAL_CACHE.clear()
    return ok({"docs": len(DOCS), "questions": len(QUESTIONS), "cached": 0})


EVAL_CACHE: dict[str, Any] = {}


STATIC_DIR = pathlib.Path(__file__).resolve().parent / "static"
app.mount("/", StaticFiles(directory=str(STATIC_DIR), html=True), name="static")
