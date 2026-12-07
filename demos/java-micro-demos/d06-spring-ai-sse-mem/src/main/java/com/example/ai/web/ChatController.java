package com.example.ai.web;

import com.example.ai.gateway.AiProperties;
import com.example.ai.gateway.ModelGateway;
import com.example.ai.service.ChatService;
import com.example.ai.service.EventLogService;
import com.example.ai.service.ExtractionService;
import com.example.ai.service.MemoryService;
import com.example.ai.service.TimeoutDemoService;
import com.example.ai.support.BizException;
import jakarta.servlet.http.HttpServletResponse;
import com.example.ai.web.dto.Requests;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller 只做三件事：取参数 → 校验必填与范围 → 交给 service。
 * 模型调用、记忆裁剪、降级规则都不写在这里。
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chat;
    private final MemoryService memory;
    private final ExtractionService extraction;
    private final TimeoutDemoService timeout;
    private final EventLogService eventLog;
    private final ModelGateway gateway;
    private final AiProperties props;

    public ChatController(ChatService chat, MemoryService memory, ExtractionService extraction,
                          TimeoutDemoService timeout, EventLogService eventLog,
                          ModelGateway gateway, AiProperties props) {
        this.chat = chat;
        this.memory = memory;
        this.extraction = extraction;
        this.timeout = timeout;
        this.eventLog = eventLog;
        this.gateway = gateway;
        this.props = props;
    }

    /** 模式表示启动配置，模型是否可用以实际请求结果为准。 */
    @GetMapping("/overview")
    public ApiResult<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mode", gateway.mode());
        data.put("model", gateway.model());
        data.put("mock", "mock".equals(gateway.mode()));
        data.put("baseUrl", props.baseUrl());
        data.put("apiKeyConfigured", props.hasRealKey());
        data.put("timeoutMs", props.timeoutMs());
        data.put("defaultWindow", props.windowSize());
        data.put("sessions", memory.sessionCount());
        data.put("hint", "mock".equals(gateway.mode())
                ? "未配置 OPENAI_API_KEY：当前为本地 Mock 模型，回答由规则模板生成，不联网、不产生费用"
                : "已配置 Spring AI 的 OpenAI 兼容接口，模型可用性以实际调用结果为准");
        return ApiResult.ok(data);
    }

    @GetMapping("/session/{sessionId}")
    public ApiResult<Map<String, Object>> session(@PathVariable String sessionId,
                                                  @RequestParam(defaultValue = "4") int window) {
        requireText(sessionId, "sessionId", "BAD_SESSION");
        requireRange(window, 1, 20, "window", "BAD_WINDOW");
        return ApiResult.ok(memory.stats(sessionId, window));
    }

    @PostMapping("/session/{sessionId}/clear")
    public ApiResult<Map<String, Object>> clearSession(@PathVariable String sessionId) {
        requireText(sessionId, "sessionId", "BAD_SESSION");
        memory.clear(sessionId);
        eventLog.record("MEMORY", "CLEARED", "会话 " + sessionId + " 的记忆已清空");
        return ApiResult.ok(Map.of("sessionId", sessionId, "cleared", true));
    }

    /** SSE：EventSource 只能 GET，所以参数走查询串；校验失败会在建连前抛 400。 */
    @GetMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam String sessionId,
                             @RequestParam String message,
                             @RequestParam(required = false) Integer window,
                             HttpServletResponse response) {
        requireText(sessionId, "sessionId", "BAD_SESSION");
        requireText(message, "message", "BAD_MESSAGE");
        if (message.length() > 2000) {
            throw new BizException(400, "BAD_MESSAGE", "单条问题不能超过 2000 字");
        }
        if (window != null) {
            requireRange(window, 1, 20, "window", "BAD_WINDOW");
        }
        SseEmitter stream = chat.stream(sessionId.trim(), message.trim(), window);
        response.setHeader("X-Accel-Buffering", "no");
        return stream;
    }

    @PostMapping("/chat/stop")
    public ApiResult<Map<String, Object>> stop(@RequestParam String sessionId) {
        requireText(sessionId, "sessionId", "BAD_SESSION");
        return ApiResult.ok(chat.stop(sessionId.trim()));
    }

    @GetMapping("/extraction/samples")
    public ApiResult<List<Map<String, Object>>> samples() {
        return ApiResult.ok(extraction.samples());
    }

    /** 结构化抽取：模型给候选值 + 置信度，规则决定能不能入库。 */
    @PostMapping("/extract")
    public ApiResult<Map<String, Object>> extract(@RequestBody(required = false) Requests.Extract req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        return ApiResult.ok(extraction.extract(req.docType(), req.text()));
    }

    /** 超时降级：降级不是错误，HTTP 200 + bizCode=AI_TIMEOUT_DEGRADED。 */
    @PostMapping("/timeout-demo")
    public ApiResult<Map<String, Object>> timeoutDemo(@RequestBody(required = false) Requests.Timeout req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        Map<String, Object> data = timeout.simulate(req.delayMs(), req.timeoutMs());
        if (Boolean.TRUE.equals(data.get("degraded"))) {
            return ApiResult.degraded(data, "AI_TIMEOUT_DEGRADED", "模型超时，已返回规则兜底答案");
        }
        return ApiResult.ok(data);
    }

    @GetMapping("/events")
    public ApiResult<List<Map<String, Object>>> events(@RequestParam(defaultValue = "30") int limit) {
        return ApiResult.ok(eventLog.recent(limit));
    }

    /** 真实重置：清空全部会话记忆与事件时间线，页面一键回到初始状态。 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        memory.clearAll();
        eventLog.clear();
        eventLog.record("SYSTEM", "RESET", "演示数据已重置：会话记忆与事件时间线已清空");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sessions", 0);
        data.put("mode", gateway.mode());
        data.put("model", gateway.model());
        return ApiResult.ok(data);
    }

    static void requireText(String value, String name, String bizCode) {
        if (value == null || value.isBlank()) {
            throw new BizException(400, bizCode, "缺少必填参数：" + name);
        }
        if (value.length() > 4000) {
            throw new BizException(400, bizCode, name + " 过长");
        }
    }

    static void requireRange(int value, int min, int max, String name, String bizCode) {
        if (value < min || value > max) {
            throw new BizException(400, bizCode, name + " 必须在 " + min + "~" + max + " 之间");
        }
    }
}
