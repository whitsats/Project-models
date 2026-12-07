package com.example.tools.web;

import com.example.tools.ai.ToolDecider;
import com.example.tools.domain.Catalogue;
import com.example.tools.mcp.McpClient;
import com.example.tools.mcp.McpServer;
import com.example.tools.service.EventLog;
import com.example.tools.service.ToolAgentService;
import com.example.tools.support.BizException;
import com.example.tools.web.dto.Requests;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Controller 只做三件事：取参数 → 校验必填与长度 → 交给 service。 */
@RestController
@RequestMapping("/api")
public class ToolController {

    private final ToolAgentService agent;
    private final McpServer server;
    private final McpClient client;
    private final ToolDecider decider;
    private final Catalogue catalogue;
    private final EventLog eventLog;

    public ToolController(ToolAgentService agent, McpServer server, McpClient client,
                          ToolDecider decider, Catalogue catalogue, EventLog eventLog) {
        this.agent = agent;
        this.server = server;
        this.client = client;
        this.decider = decider;
        this.catalogue = catalogue;
        this.eventLog = eventLog;
    }

    @GetMapping("/overview")
    public ApiResult<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mode", decider.mode());
        data.put("model", decider.model());
        data.put("mock", "mock".equals(decider.mode()));
        data.put("protocolVersion", server.protocolVersion());
        data.put("tools", server.describeAll());
        data.put("exposed", server.exposedTools().size());
        data.put("registered", server.allSpecs().size());
        data.put("orders", catalogue.orderCount());
        data.put("stocks", catalogue.stockCount());
        data.put("approvals", catalogue.approvalCount());
        data.put("hint", "mock".equals(decider.mode())
                ? "未配置 OPENAI_API_KEY：规则负责选工具，经本机 MCP HTTP 执行，不请求外部模型"
                : "已配置 Spring AI 与 OpenAI 兼容接口，工具执行由 MCP 白名单控制");
        return ApiResult.ok(data);
    }

    @GetMapping("/tools")
    public ApiResult<List<Map<String, Object>>> tools() {
        return ApiResult.ok(server.describeAll());
    }

    /** MCP tools/list 的真实往返：页面用它证明「模型能看到什么」不是编的。 */
    @GetMapping("/mcp/tools")
    public ApiResult<Map<String, Object>> mcpTools() {
        Map<String, Object> data = new LinkedHashMap<>();
        var tools = client.listTools();
        data.put("tools", tools);
        data.put("count", tools.size());
        data.put("transport", "streamable-http");
        data.put("protocolVersion", server.protocolVersion());
        return ApiResult.ok(data);
    }

    @PostMapping("/ask")
    public ResponseEntity<ApiResult<Map<String, Object>>> ask(@RequestBody(required = false) Requests.Ask req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        String question = req.question() == null ? "" : req.question().trim();
        if (question.isEmpty()) {
            throw new BizException(400, "BAD_QUESTION", "缺少必填参数：question");
        }
        if (question.length() > 200) {
            throw new BizException(400, "BAD_QUESTION", "question 不能超过 200 字");
        }
        return reply(agent.ask(question));
    }

    @PostMapping("/tool")
    public ResponseEntity<ApiResult<Map<String, Object>>> tool(@RequestBody(required = false) Requests.ToolCall req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        if (req.name() == null || req.name().isBlank()) {
            throw new BizException(400, "BAD_TOOL_NAME", "缺少必填参数：name");
        }
        return reply(agent.call(req.name().trim(), req.arguments()));
    }

    @GetMapping("/events")
    public ApiResult<List<Map<String, Object>>> events(@RequestParam(defaultValue = "12") int limit) {
        if (limit < 1 || limit > 50) {
            throw new BizException(400, "BAD_PARAM", "limit 必须在 1~50 之间");
        }
        return ApiResult.ok(eventLog.recent(limit));
    }

    /** 恢复种子数据与事件时间线。MCP 请求编号继续递增。 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        catalogue.reset();
        eventLog.clear();
        eventLog.record("SYSTEM", "RESET", "演示数据已复位：订单/库存/审批单恢复种子数据");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orders", catalogue.orderCount());
        data.put("stocks", catalogue.stockCount());
        data.put("approvals", catalogue.approvalCount());
        data.put("mode", decider.mode());
        return ApiResult.ok(data);
    }

    /** 拦截也走 4xx：响应体里带轨迹，页面能把「被哪道闸门挡下」讲清楚。 */
    private ResponseEntity<ApiResult<Map<String, Object>>> reply(ToolAgentService.AskOutcome outcome) {
        if (outcome.status() == 200) {
            return ResponseEntity.ok(new ApiResult<>(0, outcome.bizCode(), outcome.message(),
                    outcome.data(), TraceIdHolder.current()));
        }
        return ResponseEntity.status(outcome.status())
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResult.failWithData(outcome.status(), outcome.bizCode(), outcome.message(), outcome.data()));
    }
}
