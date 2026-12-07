# -*- coding: utf-8 -*-
"""D10：Java 主后端 + Python 轻旁路的最小 Agent 编排（M13）。

真实使用 langgraph 的 StateGraph 构图：
  意图路由 → 知识问答（只读直出）
           → 建工单状态机 → HITL 人工审批断点（interrupt）→ 批准/驳回
           → 排查循环 + 最大步数护栏（MAX_STEPS_EXCEEDED 安全收口）

默认离线确定性节点：不调任何模型、不需要 API Key，结果可复现。
启动：uv run uvicorn d10_langgraph_agent.app:app --host 127.0.0.1 --port 18090
"""
from __future__ import annotations

import json
import operator
import pathlib
import re
import time
import uuid
from contextvars import ContextVar
from typing import Annotated, Any, TypedDict

from fastapi import FastAPI, Request
from fastapi.exceptions import RequestValidationError
from fastapi.responses import FileResponse, JSONResponse
from fastapi.staticfiles import StaticFiles
from langgraph.checkpoint.memory import MemorySaver
from langgraph.graph import END, START, StateGraph
from langgraph.types import Command, interrupt
from starlette.exceptions import HTTPException as StarletteHTTPException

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


# ---------------------------------------------------------------- 演示数据

KNOWLEDGE = [
    {
        "id": "KB-01",
        "keywords": ["退货", "退款"],
        "title": "退货时限与退款到账",
        "text": "签收后 7 天内可申请无理由退货；退款在仓库验收后 1~3 个工作日原路退回。",
    },
    {
        "id": "KB-02",
        "keywords": ["发票", "开票"],
        "title": "电子发票开具",
        "text": "订单完成后 24 小时内自动开具电子发票，可在订单详情页下载，支持换开一次。",
    },
    {
        "id": "KB-03",
        "keywords": ["账号", "登录", "密码"],
        "title": "账号异常处理",
        "text": "连续 5 次密码错误会锁定 30 分钟；可走短信验证重置，无需联系客服。",
    },
]

TICKETS: list[dict[str, Any]] = []
TICKET_SEQ = {"n": 1000}
MAX_STEPS_DEFAULT = 4


def new_ticket_id() -> str:
    TICKET_SEQ["n"] += 1
    return f"TK-{TICKET_SEQ['n']}"


def step(phase: str, status: str, detail: str) -> dict[str, str]:
    return {"phase": phase, "status": status, "detail": detail}


# ---------------------------------------------------------------- 状态

class AgentState(TypedDict, total=False):
    question: str
    intent: str
    answer: str
    status: str
    steps: int
    max_steps: int
    draft: dict[str, Any]
    decision: str
    ticket: dict[str, Any]
    note: str
    trace: Annotated[list[dict[str, str]], operator.add]


# ---------------------------------------------------------------- 节点

def route_node(state: AgentState) -> dict[str, Any]:
    """意图路由：一次分类决定走哪条子图路径，避免让模型自由发挥。"""
    # #anchor:route
    q = state.get("question", "")
    steps = state.get("steps", 0) + 1
    if any(k in q for k in ("工单", "投诉", "变更", "转人工")):
        return {"intent": "ticket", "steps": steps,
                "trace": [step("ROUTE", "OK", f"第 {steps} 步 · 意图=创建工单（涉及变更，需人工审批）")]}
    if any(k in q for k in ("排查", "循环", "重试", "定位")):
        return {"intent": "loop", "steps": steps,
                "trace": [step("ROUTE", "OK", f"第 {steps} 步 · 意图=自动排查（带最大步数护栏）")]}
    return {"intent": "faq", "steps": steps,
            "trace": [step("ROUTE", "OK", f"第 {steps} 步 · 意图=知识问答（只读，直接回答）")]}
    # #/anchor:route


def knowledge_node(state: AgentState) -> dict[str, Any]:
    """只读问答：命中知识条目就答，没命中就明说没依据，不编。"""
    # #anchor:knowledge
    q = state.get("question", "")
    steps = state.get("steps", 0) + 1
    hit = next((item for item in KNOWLEDGE if any(k in q for k in item["keywords"])), None)
    if hit is None:
        return {
            "answer": "知识库里没有找到明确依据，我不会猜测回答；可以转人工工单进一步确认。",
            "status": "NO_EVIDENCE",
            "steps": steps,
            "trace": [step("ANSWER", "BLOCKED", f"第 {steps} 步 · 未命中知识条目，安全拒答")],
        }
    return {
        "answer": f"【{hit['title']}】{hit['text']}（来源 {hit['id']}）",
        "status": "COMPLETED",
        "steps": steps,
        "trace": [step("ANSWER", "OK", f"第 {steps} 步 · 命中 {hit['id']}：{hit['title']}")],
    }
    # #/anchor:knowledge


def prepare_ticket_node(state: AgentState) -> dict[str, Any]:
    """把用户诉求整理成工单草稿：只造草稿，不落库。"""
    q = state.get("question", "")
    steps = state.get("steps", 0) + 1
    draft = {
        "id": new_ticket_id(),
        "title": q[:40] or "未命名工单",
        "type": "变更",
        "priority": "P2",
        "status": "DRAFT",
    }
    return {"draft": draft, "status": "DRAFT", "steps": steps,
            "trace": [step("DRAFT", "OK", f"第 {steps} 步 · 生成工单草稿 {draft['id']}（尚未落库）")]}


def human_approval_node(state: AgentState) -> dict[str, Any]:
    """HITL 断点：interrupt() 把图挂起，进程不占线程，等人工给结论再恢复。"""
    draft = state.get("draft") or {}
    # #anchor:approval
    # interrupt 必须放在节点最前面：恢复时整个节点会重跑，前面的副作用会重复执行
    decision = interrupt({
        "type": "approval",
        "draft": draft,
        "reason": "创建工单属于变更操作，按流程必须人工确认后才能落库",
        "actions": ["approve", "reject"],
    })
    verdict = (decision or {}).get("decision", "reject")
    note = (decision or {}).get("note", "")
    if verdict == "approve":
        return {
            "decision": "approve",
            "status": "APPROVED",
            "trace": [step("APPROVAL", "OK", "人工批准" + (f"：{note}" if note else ""))],
        }
    return {
        "decision": "reject",
        "status": "REJECTED",
        "answer": f"工单 {draft.get('id', '')} 已被人工驳回" + (f"：{note}" if note else "，未落库。"),
        "trace": [step("APPROVAL", "BLOCKED", "人工驳回" + (f"：{note}" if note else "，草稿丢弃"))],
    }
    # #/anchor:approval


def commit_ticket_node(state: AgentState) -> dict[str, Any]:
    """批准之后才真正落库：写操作永远发生在人工确认之后。"""
    draft = dict(state.get("draft") or {})
    steps = state.get("steps", 0) + 1
    draft["status"] = "OPEN"
    TICKETS.append(draft)
    return {
        "ticket": draft,
        "status": "COMPLETED",
        "steps": steps,
        "answer": f"已创建工单 {draft['id']}（{draft['title']}），状态 OPEN，已进入客服队列。",
        "trace": [step("COMMIT", "OK", f"第 {steps} 步 · 工单 {draft['id']} 已落库")],
    }


def rejected_node(state: AgentState) -> dict[str, Any]:
    return {"status": "REJECTED",
            "trace": [step("COMMIT", "BLOCKED", "人工驳回，未登记工单")]}


def loop_scan_node(state: AgentState) -> dict[str, Any]:
    """模拟「一次查不出根因、需要再来一轮」的排查循环。"""
    steps = state.get("steps", 0) + 1
    return {"steps": steps,
            "trace": [step("SCAN", "OK", f"第 {steps} 步 · 扫描日志未定位根因，准备再试一轮")]}


def guard_stop_node(state: AgentState) -> dict[str, Any]:
    """护栏收口：不抛异常、不死循环，给一个可解释的终态。"""
    steps = state.get("steps", 0)
    return {
        "status": "MAX_STEPS_EXCEEDED",
        "steps": steps,
        "answer": f"已用完 {steps} 个业务步骤，剩余任务转人工处理。",
        "trace": [step("GUARD", "BLOCKED", f"已达到 {steps} 个业务步骤，终止本轮")],
    }


# ---------------------------------------------------------------- 条件边

def pick_path(state: AgentState) -> str:
    return "stop" if budget_gate(state) == "stop" else state.get("intent", "faq")


def after_approval(state: AgentState) -> str:
    if state.get("decision") != "approve":
        return "reject"
    return "stop" if budget_gate(state) == "stop" else "approve"


def budget_gate(state: AgentState) -> str:
    """进入下一业务节点之前检查预算。人工审批与终止状态不扣步数。"""
    # #anchor:guard
    steps = state.get("steps", 0)
    limit = state.get("max_steps", MAX_STEPS_DEFAULT)
    if steps >= limit:
        return "stop"
    return "again"
    # #/anchor:guard


# ---------------------------------------------------------------- 构图

def build_graph() -> Any:
    # #anchor:build
    builder = StateGraph(AgentState)
    builder.add_node("route", route_node)
    builder.add_node("knowledge", knowledge_node)
    builder.add_node("prepare_ticket", prepare_ticket_node)
    builder.add_node("human_approval", human_approval_node)
    builder.add_node("commit_ticket", commit_ticket_node)
    builder.add_node("rejected", rejected_node)
    builder.add_node("loop_scan", loop_scan_node)
    builder.add_node("guard_stop", guard_stop_node)

    builder.add_edge(START, "route")
    builder.add_conditional_edges("route", pick_path, {
        "faq": "knowledge",
        "ticket": "prepare_ticket",
        "loop": "loop_scan",
        "stop": "guard_stop",
    })
    builder.add_edge("knowledge", END)
    builder.add_conditional_edges("prepare_ticket", budget_gate, {
        "again": "human_approval",
        "stop": "guard_stop",
    })
    builder.add_conditional_edges("human_approval", after_approval, {
        "approve": "commit_ticket",
        "reject": "rejected",
        "stop": "guard_stop",
    })
    builder.add_edge("commit_ticket", END)
    builder.add_edge("rejected", END)
    builder.add_conditional_edges("loop_scan", budget_gate, {
        "again": "loop_scan",
        "stop": "guard_stop",
    })
    builder.add_edge("guard_stop", END)

    # 检查点：interrupt 挂起后，状态靠它保存，恢复时按 thread_id 找回来
    return builder.compile(checkpointer=MemorySaver())
    # #/anchor:build


GRAPH = build_graph()

RUNS: dict[str, dict[str, Any]] = {}


def pending_interrupt(thread_id: str, out: dict[str, Any]) -> dict[str, Any] | None:
    """取挂起信息：有的小版本把 __interrupt__ 放在返回体，有的只在检查点的 tasks 里。"""
    raw = out.get("__interrupt__") if isinstance(out, dict) else None
    if raw:
        first = list(raw)[0]
        value = getattr(first, "value", None)
        return value if isinstance(value, dict) else {"raw": str(value)}
    snap = GRAPH.get_state({"configurable": {"thread_id": thread_id}})
    for task in getattr(snap, "tasks", ()) or ():
        for intr in getattr(task, "interrupts", ()) or ():
            value = getattr(intr, "value", None)
            if isinstance(value, dict):
                return value
    return None


def snapshot(thread_id: str, out: dict[str, Any], pending: dict[str, Any] | None) -> dict[str, Any]:
    state = dict(out or {})
    state.pop("__interrupt__", None)
    status = "PENDING_APPROVAL" if pending else state.get("status", "COMPLETED")
    data = {
        "threadId": thread_id,
        "status": status,
        "intent": state.get("intent"),
        "steps": state.get("steps"),
        "maxSteps": state.get("max_steps"),
        "answer": state.get("answer", ""),
        "draft": state.get("draft") or {},
        "ticket": state.get("ticket") or {},
        "trace": state.get("trace") or [],
    }
    if pending:
        data["interrupt"] = pending
    RUNS[thread_id] = data
    return data


# ---------------------------------------------------------------- 图执行

def run_graph(question: str, max_steps: int) -> dict[str, Any]:
    thread_id = "agent-" + uuid.uuid4().hex
    init: AgentState = {
        "question": question,
        "steps": 0,
        "max_steps": max_steps,
        "trace": [],
    }
    out = GRAPH.invoke(init, config={"configurable": {"thread_id": thread_id}})
    return snapshot(thread_id, out, pending_interrupt(thread_id, out))


# #anchor:resume
def resume_graph(thread_id: str, verdict: str, note: str) -> dict[str, Any]:
    """恢复执行：Command(resume=...) 把人工结论送回 interrupt 的返回值位置。"""
    config = {"configurable": {"thread_id": thread_id}}
    out = GRAPH.invoke(Command(resume={"decision": verdict, "note": note}), config=config)
    return snapshot(thread_id, out, pending_interrupt(thread_id, out))
# #/anchor:resume


# ---------------------------------------------------------------- FastAPI

app = FastAPI(title="D10 LangGraph Agent", version="1.0.0")


TRACE_ID_RE = re.compile(r"^[A-Za-z0-9._-]{1,64}$")


@app.middleware("http")
async def trace_middleware(request: Request, call_next):
    # traceId 透传：Java 主后端带了合法 X-Trace-Id 就沿用，整条链路才能串起来
    incoming = (request.headers.get("x-trace-id") or "").strip()
    tid = incoming if TRACE_ID_RE.match(incoming) else ("tr-" + uuid.uuid4().hex[:8])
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
    errors = exc.errors()
    loc = ".".join(str(x) for x in (errors[0].get("loc", []) if errors else []))
    return fail(400, "BAD_PARAM", f"请求参数格式不正确：{loc}")


@app.exception_handler(StarletteHTTPException)
async def on_http(_: Request, exc: StarletteHTTPException):
    biz = "METHOD_NOT_ALLOWED" if exc.status_code == 405 else "HTTP_" + str(exc.status_code)
    return fail(exc.status_code, biz, str(exc.detail))


async def read_json(request: Request) -> dict[str, Any]:
    ctype = (request.headers.get("content-type") or "").lower()
    if "application/json" not in ctype:
        raise BizError(415, "UNSUPPORTED_MEDIA_TYPE", "请使用 Content-Type: application/json")
    try:
        body = await request.json()
    except (json.JSONDecodeError, UnicodeDecodeError):
        raise BizError(400, "BAD_JSON", "请求体格式不正确（JSON 解析失败）")
    if not isinstance(body, dict):
        raise BizError(400, "BAD_JSON", "请求体必须是 JSON 对象")
    return body


@app.get("/api/overview")
def overview():
    return ok({
        "mode": "offline",
        "engine": "langgraph StateGraph",
        "graph": {
            "nodes": ["route", "knowledge", "prepare_ticket", "human_approval",
                      "commit_ticket", "rejected", "loop_scan", "guard_stop"],
            "edges": [
                "START → route",
                "route →{faq} knowledge → END",
                "route →{ticket} prepare_ticket → human_approval →{approve} commit_ticket → END",
                "human_approval →{reject} rejected → END",
                "route →{loop} loop_scan →{again} loop_scan / {stop} guard_stop → END",
            ],
        },
        "maxStepsDefault": MAX_STEPS_DEFAULT,
        "tickets": len(TICKETS),
        "threads": len(RUNS),
        "pending": [tid for tid, run in RUNS.items() if run.get("status") == "PENDING_APPROVAL"],
        "hint": "默认离线确定性节点：路由/问答/工单都是规则实现，不联网、无需 API Key；HITL 与步数护栏是真实 langgraph 行为",
    })


@app.post("/api/run")
async def run_agent(request: Request):
    body = await read_json(request)
    message = body.get("message")
    if not isinstance(message, str) or not message.strip():
        raise BizError(400, "BAD_MESSAGE", "缺少必填参数：message")
    message = message.strip()
    if len(message) > 200:
        raise BizError(400, "BAD_MESSAGE", "message 不能超过 200 字")
    if "threadId" in body:
        raise BizError(400, "THREAD_ID_SERVER_ASSIGNED", "发起时由 Python 分配 threadId，恢复时再传入")
    max_steps = body.get("maxSteps", MAX_STEPS_DEFAULT)
    if not isinstance(max_steps, int) or isinstance(max_steps, bool):
        raise BizError(400, "BAD_PARAM", "maxSteps 必须是整数")
    if max_steps < 1 or max_steps > 10:
        raise BizError(400, "BAD_PARAM", "maxSteps 必须在 1~10 之间")

    start = time.perf_counter()
    data = run_graph(message, max_steps)
    data["elapsedMs"] = round((time.perf_counter() - start) * 1000, 2)
    if data["status"] == "PENDING_APPROVAL":
        return JSONResponse(status_code=200, content=shell(0, "PENDING_APPROVAL", "已挂起，等待人工审批", data))
    if data["status"] == "MAX_STEPS_EXCEEDED":
        return JSONResponse(status_code=200, content=shell(0, "MAX_STEPS_EXCEEDED", "触发最大步数护栏，已安全收口", data))
    return ok(data)


@app.post("/api/resume")
async def resume_agent(request: Request):
    body = await read_json(request)
    thread_id = str(body.get("threadId") or "").strip()
    if not thread_id:
        raise BizError(400, "BAD_THREAD", "缺少必填参数：threadId")
    verdict = str(body.get("decision") or "").strip().lower()
    if verdict not in ("approve", "reject"):
        raise BizError(400, "BAD_DECISION", "decision 只支持 approve / reject")
    note = str(body.get("note") or "")[:100]
    if thread_id not in RUNS:
        raise BizError(404, "THREAD_NOT_FOUND", "没有这个会话：threadId 不存在或已重置")
    if RUNS[thread_id].get("status") != "PENDING_APPROVAL":
        raise BizError(409, "NOT_PENDING", "这个会话当前不在待审批状态，无需恢复")

    start = time.perf_counter()
    data = resume_graph(thread_id, verdict, note)
    data["elapsedMs"] = round((time.perf_counter() - start) * 1000, 2)
    return ok(data)


@app.get("/api/tickets")
def tickets():
    return ok({"tickets": list(TICKETS), "count": len(TICKETS)})


@app.get("/api/contract")
def contract():
    """Java 主后端 → Python Agent 的最小请求/响应契约（页面直接展示，免得课上口述失真）。"""
    return ok({
        "request": {
            "method": "POST",
            "url": "http://127.0.0.1:18089/api/agent/run",
            "forwardedTo": "http://127.0.0.1:18090/api/run",
            "headers": {"Content-Type": "application/json", "X-Trace-Id": "tr-java-8f2c1a"},
            "body": {"message": "帮客户把这单投诉转成工单", "maxSteps": 4},
        },
        "response": {
            "code": 0,
            "bizCode": "PENDING_APPROVAL",
            "message": "已挂起，等待人工审批",
            "data": {"threadId": "agent-8f2c1a", "status": "PENDING_APPROVAL",
                     "interrupt": {"type": "approval", "draft": {"id": "TK-1001", "status": "DRAFT"}}},
            "traceId": "tr-java-8f2c1a",
        },
        "rules": [
            "traceId 由 Java 侧生成并通过 X-Trace-Id 透传，Python 原样回写，日志可串成一条链",
            "Java 保留业务码，超时或 5xx 返回 AGENT_DEGRADED，请人工核对结果",
            "首次运行由 Python 分配 threadId，审批时回传。课堂内存检查点只支持同一 Python 进程内恢复",
        ],
    })


@app.post("/api/reset")
async def reset():
    """真实复位：清空工单、会话登记与检查点存储，让三条路径都能重新演示。"""
    TICKETS.clear()
    for thread_id in RUNS:
        GRAPH.checkpointer.delete_thread(thread_id)
    RUNS.clear()
    TICKET_SEQ["n"] = 1000
    return ok({"tickets": 0, "threads": 0, "maxStepsDefault": MAX_STEPS_DEFAULT})


STATIC_DIR = pathlib.Path(__file__).resolve().parent / "static"


# 不用 mount("/")：那会把 /api 之外的所有路径（包括错方法）都吃成静态 404，
# 导致 GET /api/run 本应 405 却变成 404。这里显式给两个静态入口，其余交给框架判断。
@app.get("/", include_in_schema=False)
def index_page():
    return FileResponse(STATIC_DIR / "index.html")


@app.get("/code-anchors.js", include_in_schema=False)
def anchors_js():
    return FileResponse(STATIC_DIR / "code-anchors.js", media_type="application/javascript")
