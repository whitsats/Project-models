/* 由 tools/gen_code_anchors.py 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "build": {
    "title": "① StateGraph 构图",
    "file": "app.py · L259–L295",
    "note": "编排不是「让模型自己决定下一步」，而是把可能路径画成图：节点是动作，边是条件。图画完，能走多远、在哪停、谁批准，全是代码说了算。",
    "lines": [
      {
        "n": 259,
        "t": "    builder = StateGraph(AgentState)",
        "c": "输入状态类型，图上的节点共享这份状态"
      },
      {
        "n": 260,
        "t": "    builder.add_node(\"route\", route_node)",
        "c": "登记分类路由"
      },
      {
        "n": 261,
        "t": "    builder.add_node(\"knowledge\", knowledge_node)",
        "c": "登记知识问答"
      },
      {
        "n": 262,
        "t": "    builder.add_node(\"prepare_ticket\", prepare_ticket_node)",
        "c": "登记工单草稿"
      },
      {
        "n": 263,
        "t": "    builder.add_node(\"human_approval\", human_approval_node)",
        "c": "登记人工审批断点"
      },
      {
        "n": 264,
        "t": "    builder.add_node(\"commit_ticket\", commit_ticket_node)",
        "c": "登记批准后才执行的提交"
      },
      {
        "n": 265,
        "t": "    builder.add_node(\"rejected\", rejected_node)",
        "c": "登记驳回处理"
      },
      {
        "n": 266,
        "t": "    builder.add_node(\"loop_scan\", loop_scan_node)",
        "c": "登记循环排查"
      },
      {
        "n": 267,
        "t": "    builder.add_node(\"guard_stop\", guard_stop_node)",
        "c": "登记终止护栏"
      },
      {
        "n": 268,
        "t": "",
        "c": ""
      },
      {
        "n": 269,
        "t": "    builder.add_edge(START, \"route\")",
        "c": "图从路由开始"
      },
      {
        "n": 270,
        "t": "    builder.add_conditional_edges(\"route\", pick_path, {",
        "c": "根据意图和剩余预算选下一跳"
      },
      {
        "n": 271,
        "t": "        \"faq\": \"knowledge\",",
        "c": "预算足够时可以查知识"
      },
      {
        "n": 272,
        "t": "        \"ticket\": \"prepare_ticket\",",
        "c": "预算足够时可以起草工单"
      },
      {
        "n": 273,
        "t": "        \"loop\": \"loop_scan\",",
        "c": "预算足够时可以开始排查"
      },
      {
        "n": 274,
        "t": "        \"stop\": \"guard_stop\",",
        "c": "预算耗尽时直接收口",
        "hl": "bad"
      },
      {
        "n": 275,
        "t": "    })",
        "c": "路由映射结束"
      },
      {
        "n": 276,
        "t": "    builder.add_edge(\"knowledge\", END)",
        "c": "问答完成后结束"
      },
      {
        "n": 277,
        "t": "    builder.add_conditional_edges(\"prepare_ticket\", budget_gate, {",
        "c": "起草后再检查还能否提交",
        "hl": "ok"
      },
      {
        "n": 278,
        "t": "        \"again\": \"human_approval\",",
        "c": "有预算则允许进入审批断点"
      },
      {
        "n": 279,
        "t": "        \"stop\": \"guard_stop\",",
        "c": "预算不足提前收口"
      },
      {
        "n": 280,
        "t": "    })",
        "c": "草稿条件边结束"
      },
      {
        "n": 281,
        "t": "    builder.add_conditional_edges(\"human_approval\", after_approval, {",
        "c": "根据人工结论和剩余预算分支",
        "hl": "ok"
      },
      {
        "n": 282,
        "t": "        \"approve\": \"commit_ticket\",",
        "c": "批准后进入提交"
      },
      {
        "n": 283,
        "t": "        \"reject\": \"rejected\",",
        "c": "驳回直接结束工单路径"
      },
      {
        "n": 284,
        "t": "        \"stop\": \"guard_stop\",",
        "c": "预算用完时终止提交"
      },
      {
        "n": 285,
        "t": "    })",
        "c": "审批分支映射结束"
      },
      {
        "n": 286,
        "t": "    builder.add_edge(\"commit_ticket\", END)",
        "c": "提交后结束本次图执行"
      },
      {
        "n": 287,
        "t": "    builder.add_edge(\"rejected\", END)",
        "c": "驳回后结束本次图执行"
      },
      {
        "n": 288,
        "t": "    builder.add_conditional_edges(\"loop_scan\", budget_gate, {",
        "c": "每次排查后判断还有没有下一步预算",
        "hl": "ok"
      },
      {
        "n": 289,
        "t": "        \"again\": \"loop_scan\",",
        "c": "还有预算时再查一轮"
      },
      {
        "n": 290,
        "t": "        \"stop\": \"guard_stop\",",
        "c": "预算用完时到护栏节点"
      },
      {
        "n": 291,
        "t": "    })",
        "c": "循环映射结束"
      },
      {
        "n": 292,
        "t": "    builder.add_edge(\"guard_stop\", END)",
        "c": "护栏收口后结束"
      },
      {
        "n": 293,
        "t": "",
        "c": ""
      },
      {
        "n": 294,
        "t": "    # 检查点：interrupt 挂起后，状态靠它保存，恢复时按 thread_id 找回来",
        "c": "内存检查点保存同一进程的挂起状态"
      },
      {
        "n": 295,
        "t": "    return builder.compile(checkpointer=MemorySaver())",
        "c": "编译图并装配内存检查点"
      }
    ]
  },
  "route": {
    "title": "② 意图路由节点",
    "file": "app.py · L116–L125",
    "note": "路由是图的第一跳：一次分类决定走只读问答、建工单还是排查循环。分流清楚，后面的节点就不用互相猜。",
    "lines": [
      {
        "n": 116,
        "t": "    q = state.get(\"question\", \"\")",
        "c": "拿到用户问题"
      },
      {
        "n": 117,
        "t": "    steps = state.get(\"steps\", 0) + 1",
        "c": "步数 +1：护栏统计的就是这个数"
      },
      {
        "n": 118,
        "t": "    if any(k in q for k in (\"工单\", \"投诉\", \"变更\", \"转人工\")):",
        "c": "命中「工单 / 投诉 / 变更 / 转人工」",
        "hl": "ok"
      },
      {
        "n": 119,
        "t": "        return {\"intent\": \"ticket\", \"steps\": steps,",
        "c": "意图=建工单：这条路必须人工审批"
      },
      {
        "n": 120,
        "t": "                \"trace\": [step(\"ROUTE\", \"OK\", f\"第 {steps} 步 · 意图=创建工单（涉及变更，需人工审批）\")]}",
        "c": "轨迹写清步数与意图，页面直接展示"
      },
      {
        "n": 121,
        "t": "    if any(k in q for k in (\"排查\", \"循环\", \"重试\", \"定位\")):",
        "c": "命中「排查 / 循环 / 重试 / 定位」",
        "hl": "ok"
      },
      {
        "n": 122,
        "t": "        return {\"intent\": \"loop\", \"steps\": steps,",
        "c": "意图=自动排查：这条路带步数护栏"
      },
      {
        "n": 123,
        "t": "                \"trace\": [step(\"ROUTE\", \"OK\", f\"第 {steps} 步 · 意图=自动排查（带最大步数护栏）\")]}",
        "c": "轨迹里注明「带护栏」，课上好解释"
      },
      {
        "n": 124,
        "t": "    return {\"intent\": \"faq\", \"steps\": steps,",
        "c": "兜底：默认走只读问答"
      },
      {
        "n": 125,
        "t": "            \"trace\": [step(\"ROUTE\", \"OK\", f\"第 {steps} 步 · 意图=知识问答（只读，直接回答）\")]}",
        "c": "只读问答不需要审批，直接答"
      }
    ]
  },
  "knowledge": {
    "title": "③ 知识问答（只读直出）",
    "file": "app.py · L132–L147",
    "note": "只读路径必须能「答不出来」：命中知识条目才答，没命中就明说没依据。拒答是能力，不是失败。",
    "lines": [
      {
        "n": 132,
        "t": "    q = state.get(\"question\", \"\")",
        "c": "拿到用户问题"
      },
      {
        "n": 133,
        "t": "    steps = state.get(\"steps\", 0) + 1",
        "c": "步数 +1"
      },
      {
        "n": 134,
        "t": "    hit = next((item for item in KNOWLEDGE if any(k in q for k in item[\"keywords\"])), None)",
        "c": "关键词命中第一条知识：真实项目里换成向量召回"
      },
      {
        "n": 135,
        "t": "    if hit is None:",
        "c": "一条都没命中",
        "hl": "bad"
      },
      {
        "n": 136,
        "t": "        return {",
        "c": "没命中也要给结构化结果，不能只返回空"
      },
      {
        "n": 137,
        "t": "            \"answer\": \"知识库里没有找到明确依据，我不会猜测回答；可以转人工工单进一步确认。\",",
        "c": "明确说「没有依据」，不编答案"
      },
      {
        "n": 138,
        "t": "            \"status\": \"NO_EVIDENCE\",",
        "c": "状态标记为无证据"
      },
      {
        "n": 139,
        "t": "            \"steps\": steps,",
        "c": "步数照样累计"
      },
      {
        "n": 140,
        "t": "            \"trace\": [step(\"ANSWER\", \"BLOCKED\", f\"第 {steps} 步 · 未命中知识条目，安全拒答\")],",
        "c": "轨迹记录「安全拒答」"
      },
      {
        "n": 141,
        "t": "        }",
        "c": "未命中分支收口"
      },
      {
        "n": 142,
        "t": "    return {",
        "c": "命中：组装带出处的回答",
        "hl": "ok"
      },
      {
        "n": 143,
        "t": "        \"answer\": f\"【{hit['title']}】{hit['text']}（来源 {hit['id']}）\",",
        "c": "答案里带标题、正文和来源编号"
      },
      {
        "n": 144,
        "t": "        \"status\": \"COMPLETED\",",
        "c": "状态 COMPLETED"
      },
      {
        "n": 145,
        "t": "        \"steps\": steps,",
        "c": "步数累计"
      },
      {
        "n": 146,
        "t": "        \"trace\": [step(\"ANSWER\", \"OK\", f\"第 {steps} 步 · 命中 {hit['id']}：{hit['title']}\")],",
        "c": "轨迹记录命中了哪一条"
      },
      {
        "n": 147,
        "t": "    }",
        "c": "返回：只读路径到此结束"
      }
    ]
  },
  "approval": {
    "title": "④ HITL 人工审批断点",
    "file": "app.py · L170–L190",
    "note": "interrupt() 把图挂起并释放线程，人工给结论后按 thread_id 恢复。注意注释里的坑：恢复时整个节点会重跑，副作用不能写在 interrupt 之前。",
    "lines": [
      {
        "n": 170,
        "t": "    # interrupt 必须放在节点最前面：恢复时整个节点会重跑，前面的副作用会重复执行",
        "c": "坑：恢复时整个节点重跑，副作用不能写在 interrupt 之前",
        "hl": "bad"
      },
      {
        "n": 171,
        "t": "    decision = interrupt({",
        "c": "interrupt：把当前状态挂起，等人工结论",
        "hl": "ok"
      },
      {
        "n": 172,
        "t": "        \"type\": \"approval\",",
        "c": "告诉审批人这是什么类型的断点"
      },
      {
        "n": 173,
        "t": "        \"draft\": draft,",
        "c": "把草稿完整交给审批人"
      },
      {
        "n": 174,
        "t": "        \"reason\": \"创建工单属于变更操作，按流程必须人工确认后才能落库\",",
        "c": "写清为什么必须人工确认"
      },
      {
        "n": 175,
        "t": "        \"actions\": [\"approve\", \"reject\"],",
        "c": "给前端两个可选动作"
      },
      {
        "n": 176,
        "t": "    })",
        "c": "阻塞点：没有 resume 就一直停在这里，但不占线程"
      },
      {
        "n": 177,
        "t": "    verdict = (decision or {}).get(\"decision\", \"reject\")",
        "c": "恢复后拿到人工结论"
      },
      {
        "n": 178,
        "t": "    note = (decision or {}).get(\"note\", \"\")",
        "c": "备注可选，用来解释批准或驳回原因"
      },
      {
        "n": 179,
        "t": "    if verdict == \"approve\":",
        "c": "批准分支",
        "hl": "ok"
      },
      {
        "n": 180,
        "t": "        return {",
        "c": "批准后返回状态更新"
      },
      {
        "n": 181,
        "t": "            \"decision\": \"approve\",",
        "c": "记下决策，条件边据此选下一跳"
      },
      {
        "n": 182,
        "t": "            \"status\": \"APPROVED\",",
        "c": "状态标记 APPROVED"
      },
      {
        "n": 183,
        "t": "            \"trace\": [step(\"APPROVAL\", \"OK\", \"人工批准\" + (f\"：{note}\" if note else \"\"))],",
        "c": "轨迹记录人工批准"
      },
      {
        "n": 184,
        "t": "        }",
        "c": "批准分支收口"
      },
      {
        "n": 185,
        "t": "    return {",
        "c": "其余情况一律按驳回处理（默认安全）"
      },
      {
        "n": 186,
        "t": "        \"decision\": \"reject\",",
        "c": "记下决策为 reject"
      },
      {
        "n": 187,
        "t": "        \"status\": \"REJECTED\",",
        "c": "状态标记 REJECTED"
      },
      {
        "n": 188,
        "t": "        \"answer\": f\"工单 {draft.get('id', '')} 已被人工驳回\" + (f\"：{note}\" if note else \"，未落库。\"),",
        "c": "回答里说明草稿未落库"
      },
      {
        "n": 189,
        "t": "        \"trace\": [step(\"APPROVAL\", \"BLOCKED\", \"人工驳回\" + (f\"：{note}\" if note else \"，草稿丢弃\"))],",
        "c": "轨迹记录人工驳回"
      },
      {
        "n": 190,
        "t": "    }",
        "c": "返回：节点结束，条件边决定走 rejected"
      }
    ]
  },
  "guard": {
    "title": "⑤ 最大步数护栏",
    "file": "app.py · L247–L251",
    "note": "进入下一业务节点前检查步数。路由、问答、起草、排查、提交计步，审批和护栏收口不计步。",
    "lines": [
      {
        "n": 247,
        "t": "    steps = state.get(\"steps\", 0)",
        "c": "当前已经走了几步"
      },
      {
        "n": 248,
        "t": "    limit = state.get(\"max_steps\", MAX_STEPS_DEFAULT)",
        "c": "上限来自请求参数，默认 4"
      },
      {
        "n": 249,
        "t": "    if steps >= limit:",
        "c": "到上限了",
        "hl": "ok"
      },
      {
        "n": 250,
        "t": "        return \"stop\"",
        "c": "转向护栏节点：不抛异常、不死循环",
        "hl": "ok"
      },
      {
        "n": 251,
        "t": "    return \"again\"",
        "c": "没到上限：再跑一轮"
      }
    ]
  },
  "resume": {
    "title": "⑥ 恢复执行与契约",
    "file": "app.py · L356–L360",
    "note": "恢复只做一件事：把人工结论通过 Command(resume=...) 送回 interrupt 的返回值位置。Java 主后端调 Python 时，也就是一个 HTTP 请求 + 一个 threadId。",
    "lines": [
      {
        "n": 356,
        "t": "def resume_graph(thread_id: str, verdict: str, note: str) -> dict[str, Any]:",
        "c": "恢复入口：只需要 threadId + 人工结论"
      },
      {
        "n": 357,
        "t": "    \"\"\"恢复执行：Command(resume=...) 把人工结论送回 interrupt 的返回值位置。\"\"\"",
        "c": "恢复的本质是把结论送回 interrupt 的返回值"
      },
      {
        "n": 358,
        "t": "    config = {\"configurable\": {\"thread_id\": thread_id}}",
        "c": "用 threadId 找回那条挂起的执行"
      },
      {
        "n": 359,
        "t": "    out = GRAPH.invoke(Command(resume={\"decision\": verdict, \"note\": note}), config=config)",
        "c": "Command(resume=...)：langgraph 从这个断点继续",
        "hl": "ok"
      },
      {
        "n": 360,
        "t": "    return snapshot(thread_id, out, pending_interrupt(thread_id, out))",
        "c": "恢复后的状态与首次执行完全同构"
      }
    ]
  }
};
