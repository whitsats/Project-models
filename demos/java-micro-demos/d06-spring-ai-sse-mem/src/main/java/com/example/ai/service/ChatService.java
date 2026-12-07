package com.example.ai.service;

import com.example.ai.gateway.AiProperties;
import com.example.ai.gateway.ChatRequest;
import com.example.ai.gateway.ChatTurn;
import com.example.ai.gateway.ModelGateway;
import com.example.ai.support.BizException;
import com.example.ai.web.TraceIdHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Sinks;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 流式问答编排：拿窗口历史 → 推 meta → 边生成边推 token → 落记忆。
 * 三个关键边界：① 客户端断连要真的停下（省 token）；② 中断不写半截答案进记忆；③ 错误也要以 SSE 事件收口。
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String SYSTEM_PROMPT = """
            你是企业内部的 AI 助理。回答要求：
            1) 先确认问题边界，资料不足时明确说「不确定」，不要编造；
            2) 给可执行步骤，不要空泛口号；
            3) 涉及金额、日期、权限的结论必须能被原文佐证。
            """;

    private final ModelGateway gateway;
    private final MemoryService memory;
    private final AiProperties props;
    private final EventLogService eventLog;
    private final Map<String, Sinks.One<Boolean>> activeStreams = new ConcurrentHashMap<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public ChatService(ModelGateway gateway, MemoryService memory, AiProperties props, EventLogService eventLog) {
        this.gateway = gateway;
        this.memory = memory;
        this.props = props;
        this.eventLog = eventLog;
    }

    public SseEmitter stream(String sessionId, String message, Integer requestedWindow) {
// #anchor:stream
        // 每个会话只允许一次生成。收到取消信号时撤销上游订阅。
        SseEmitter emitter = new SseEmitter(60_000L);
        Sinks.One<Boolean> outcome = Sinks.one();
        if (activeStreams.putIfAbsent(sessionId, outcome) != null) {
            throw new BizException(409, "CHAT_IN_PROGRESS", "当前会话还有一条回答正在生成");
        }
        emitter.onCompletion(() -> outcome.tryEmitValue(true));
        emitter.onError(error -> outcome.tryEmitValue(true));
        emitter.onTimeout(() -> outcome.tryEmitValue(true));

        int windowSize = requestedWindow == null ? props.windowSize() : requestedWindow;
        List<ChatTurn> carried = memory.window(sessionId, windowSize);
        int droppedTurns = memory.dropped(sessionId, windowSize).size();
        String traceId = TraceIdHolder.current();

        // 在工作线程等待流结束，HTTP 线程释放。每收到一段正文便推给浏览器。
        pool.submit(() -> {
            long start = System.currentTimeMillis();
            StringBuilder answer = new StringBuilder();
            try {
                emitter.send(SseEmitter.event().name("meta").data(meta(sessionId, windowSize, carried, droppedTurns, traceId),
                        MediaType.APPLICATION_JSON));
                gateway.stream(new ChatRequest(SYSTEM_PROMPT, carried, message, 600))
                    .takeUntilOther(outcome.asMono())
                    .doOnNext(token -> {
                        answer.append(token);
                        try {
                            emitter.send(SseEmitter.event().name("token")
                                    .data(Map.of("t", token), MediaType.APPLICATION_JSON));
                        } catch (IOException | IllegalStateException e) {
                            outcome.tryEmitValue(true);
                        }
                    })
                    .blockLast();
// #/anchor:stream
// #anchor:persist
                boolean completed = outcome.tryEmitValue(false).isSuccess();
                if (!completed) {
                    eventLog.record("CHAT", "STOPPED", "用户中断，已生成 " + answer.length() + " 字，未写入记忆");
                    activeStreams.remove(sessionId, outcome);
                    emitter.send(SseEmitter.event().name("stopped")
                            .data(Map.of("answer", answer.toString(), "saved", false), MediaType.APPLICATION_JSON));
                } else {
                    memory.appendRound(sessionId, ChatTurn.user(message), ChatTurn.assistant(answer.toString()));
                    Map<String, Object> done = new LinkedHashMap<>();
                    done.put("answer", answer.toString());
                    done.put("tokens", Tokens.estimate(answer.toString()));
                    done.put("elapsedMs", System.currentTimeMillis() - start);
                    done.put("carriedTurns", carried.size());
                    eventLog.record("CHAT", "APPLIED", "第 " + (carried.size() / 2 + 1) + " 轮，携带 "
                            + carried.size() + " 条历史，回答 " + answer.length() + " 字");
                    activeStreams.remove(sessionId, outcome);
                    emitter.send(SseEmitter.event().name("done").data(done, MediaType.APPLICATION_JSON));
                }
                emitter.complete();
// #/anchor:persist
            } catch (BizException e) {
                activeStreams.remove(sessionId, outcome);
                sendError(emitter, e.status(), e.code(), e.getMessage(), traceId);
            } catch (IOException | IllegalStateException e) {
                // SSE 已关闭，结束后释放该会话的生成状态。
                emitter.complete();
            } catch (Exception e) {
                log.error("[{}] 流式问答异常", traceId, e);
                activeStreams.remove(sessionId, outcome);
                sendError(emitter, 500, "INTERNAL_ERROR", "生成失败，请重试", traceId);
            } finally {
                activeStreams.remove(sessionId, outcome);
            }
        });
        return emitter;
    }

    /** 显式停止会取消模型流，终止事件由生成线程发送。 */
    public Map<String, Object> stop(String sessionId) {
        Sinks.One<Boolean> outcome = activeStreams.get(sessionId);
        boolean stopped = outcome != null && outcome.tryEmitValue(true).isSuccess();
        eventLog.record("CHAT", stopped ? "STOP_REQUESTED" : "NOOP",
                stopped ? "已通知生成线程停止" : "当前没有正在生成的回答");
        return Map.of("stopped", stopped, "sessionId", sessionId);
    }

    private Map<String, Object> meta(String sessionId, int windowSize, List<ChatTurn> carried,
                                     int droppedTurns, String traceId) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("sessionId", sessionId);
        meta.put("mode", gateway.mode());
        meta.put("model", gateway.model());
        meta.put("windowSize", windowSize);
        meta.put("carriedTurns", carried.size());
        meta.put("droppedTurns", droppedTurns);
        meta.put("carriedTokens", Tokens.estimateTurns(carried));
        meta.put("summary", memory.compress(memory.dropped(sessionId, windowSize)));
        meta.put("traceId", traceId);
        return meta;
    }

    private void sendError(SseEmitter emitter, int status, String bizCode, String message, String traceId) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("status", status);
            payload.put("bizCode", bizCode);
            payload.put("message", message);
            payload.put("traceId", traceId);
            emitter.send(SseEmitter.event().name("error").data(payload, MediaType.APPLICATION_JSON));
            emitter.complete();
        } catch (IOException | IllegalStateException ignored) {
            emitter.completeWithError(new IllegalStateException(message));
        }
    }
}
