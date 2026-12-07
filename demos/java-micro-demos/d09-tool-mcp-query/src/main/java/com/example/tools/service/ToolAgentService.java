package com.example.tools.service;

import com.example.tools.ai.Decision;
import com.example.tools.ai.MockToolDecider;
import com.example.tools.ai.ToolDecider;
import com.example.tools.mcp.McpClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工具编排：把「模型选工具 → 参数校验 → 白名单 → 执行 → 结果回填」串成一条可讲解的轨迹。
 * 轨迹本身就是教学资产：每一步的 phase / status / detail 都由真实执行产生，不是页面写的假日志。
 */
@Service
public class ToolAgentService {

    public record AskOutcome(int status, String bizCode, String message, Map<String, Object> data) {
    }

    private final ToolDecider decider;
    private final McpClient client;
    private final EventLog eventLog;

    public ToolAgentService(ToolDecider decider, McpClient client, EventLog eventLog) {
        this.decider = decider;
        this.client = client;
        this.eventLog = eventLog;
    }

    // #anchor:ask
    public AskOutcome ask(String question) {
        List<Map<String, Object>> trace = new ArrayList<>();
        Decision decision = decider.decide(question);
        if (!decision.matched()) {
            trace.add(step("INTENT", "BLOCKED", "没有匹配到只读工具：" + decision.reason()));
            Map<String, Object> data = envelope(question, trace);
            data.put("answer", "这个问题没有可用的只读工具，我不会凭空给出业务数据。");
            eventLog.record("ASK", "NO_TOOL_MATCH", question);
            return new AskOutcome(200, "NO_TOOL_MATCH", "没有匹配到工具", data);
        }
        trace.add(step("INTENT", "OK", "模型选择 " + decision.tool() + "，参数 "
                + decision.arguments() + "（" + decider.mode() + " 决策器）"));

        // 工具选择只是「提议」：能不能执行由 MCP 服务端按 Schema 与白名单裁决
        McpClient.CallResult result = client.callTool(decision.tool(), decision.arguments());
        trace.addAll(result.trace());

        Map<String, Object> data = envelope(question, trace);
        data.put("tool", decision.tool());
        data.put("arguments", decision.arguments());
        data.put("frames", Map.of("request", result.requestFrame(), "response", result.responseFrame()));

        if (!result.ok()) {
            // 被拦截不是服务器故障：4xx + bizCode，轨迹照样回传，页面照着讲
            data.put("answer", "工具调用被拦截：" + result.message());
            data.put("blocked", true);
            eventLog.record("ASK", result.bizCode(), question);
            return new AskOutcome(result.status(), result.bizCode(), result.message(), data);
        }
        String answer = decider.answer(question, decision, result.data());
        trace.add(step("ANSWER", "OK", "基于工具结果回填作答（" + decider.mode() + "）"));
        data.put("toolResult", result.data());
        data.put("answer", answer);
        data.put("blocked", false);
        eventLog.record("ASK", "OK", question + " → " + decision.tool());
        return new AskOutcome(200, "OK", "ok", data);
    }
    // #/anchor:ask

    /** 直接调用工具（不经过决策器）：用来单独演示「危险写操作」和「非法参数」两道闸门。 */
    public AskOutcome call(String name, Map<String, Object> arguments) {
        McpClient.CallResult result = client.callTool(name, arguments == null ? Map.of() : arguments);
        List<Map<String, Object>> trace = new ArrayList<>(result.trace());
        Map<String, Object> data = envelope("直接调用工具 " + name, trace);
        data.put("tool", name);
        data.put("arguments", arguments == null ? Map.of() : arguments);
        data.put("frames", Map.of("request", result.requestFrame(), "response", result.responseFrame()));
        if (!result.ok()) {
            data.put("answer", "工具调用被拦截：" + result.message());
            data.put("blocked", true);
            eventLog.record("TOOL", result.bizCode(), name);
            return new AskOutcome(result.status(), result.bizCode(), result.message(), data);
        }
        data.put("toolResult", result.data());
        data.put("answer", MockToolDecider.summarize(name, result.data()));
        data.put("blocked", false);
        eventLog.record("TOOL", "OK", name);
        return new AskOutcome(200, "OK", "ok", data);
    }

    private Map<String, Object> envelope(String question, List<Map<String, Object>> trace) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("question", question);
        data.put("mode", decider.mode());
        data.put("model", decider.model());
        data.put("trace", trace);
        data.put("phaseOrder", List.of("INTENT", "SCHEMA", "WHITELIST", "EXECUTE", "ANSWER"));
        return data;
    }

    private Map<String, Object> step(String phase, String status, String detail) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("phase", phase);
        node.put("status", status);
        node.put("detail", detail);
        return node;
    }
}
