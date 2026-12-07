package com.example.rag.service;

import com.example.rag.rag.AnswerComposer;
import com.example.rag.rag.HybridRetriever;
import com.example.rag.rag.Reranker;
import com.example.rag.web.TraceIdHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 检索 → 拼答案 → 流式推送。
 * 注意顺序：权限过滤发生在 retrieve 的第一步，拼答案时拿到的已经只有「有权看」的片段。
 */
@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    private final HybridRetriever retriever;
    private final AnswerComposer composer;
    private final EventLogService eventLog;
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public RagService(HybridRetriever retriever, AnswerComposer composer, EventLogService eventLog) {
        this.retriever = retriever;
        this.composer = composer;
        this.eventLog = eventLog;
    }

    public Map<String, Object> search(String query, String role) {
        HybridRetriever.Retrieval retrieval = retriever.retrieve(query, role);
        AnswerComposer.Answer answer = composer.compose(retrieval);
        Map<String, Object> view = retriever.view(retrieval);
        view.put("refused", answer.refused());
        view.put("bizCode", answer.bizCode());
        view.put("reason", answer.reason());
        view.put("answer", answer.text());
        eventLog.record("RETRIEVE", answer.refused() ? "REFUSED" : "APPLIED",
                "角色 " + retrieval.role().label() + " · 可见 " + retrieval.visibleChunks() + " / 拦截 "
                        + retrieval.blockedChunks() + " · 命中 " + retrieval.hits().size()
                        + (answer.refused() ? " · " + answer.bizCode() : ""));
        return view;
    }

    public SseEmitter stream(String query, String role) {
        HybridRetriever.Retrieval retrieval = retriever.retrieve(query, role);
        AnswerComposer.Answer answer = composer.compose(retrieval);
        eventLog.record("STREAM", answer.refused() ? "REFUSED" : "APPLIED",
                "角色 " + retrieval.role().label() + " · 可见 " + retrieval.visibleChunks() + " / 拦截 "
                        + retrieval.blockedChunks() + " · 命中 " + retrieval.hits().size()
                        + (answer.refused() ? " · " + answer.bizCode() : ""));
        String traceId = TraceIdHolder.current();
        SseEmitter emitter = new SseEmitter(60_000L);
        pool.submit(() -> {
            try {
                Map<String, Object> hitsPayload = retriever.view(retrieval);
                hitsPayload.put("refused", answer.refused());
                hitsPayload.put("bizCode", answer.bizCode());
                hitsPayload.put("reason", answer.reason());
                emitter.send(SseEmitter.event().name("hits").data(hitsPayload, MediaType.APPLICATION_JSON));

                if (answer.refused()) {
                    Map<String, Object> refused = new LinkedHashMap<>();
                    refused.put("bizCode", answer.bizCode());
                    refused.put("reason", answer.reason());
                    refused.put("traceId", traceId);
                    emitter.send(SseEmitter.event().name("refused").data(refused, MediaType.APPLICATION_JSON));
                } else {
                    String text = answer.text();
                    int i = 0;
                    while (i < text.length()) {
                        int step = Math.min(3, text.length() - i);
                        emitter.send(SseEmitter.event().name("token")
                                .data(Map.of("t", text.substring(i, i + step)), MediaType.APPLICATION_JSON));
                        i += step;
                        Thread.sleep(12);
                    }
                    Map<String, Object> done = new LinkedHashMap<>();
                    done.put("answer", text);
                    done.put("citations", answer.cited().stream().map(c -> Map.of(
                            "docId", c.docId(), "title", c.title(), "dept", c.dept())).toList());
                    done.put("traceId", traceId);
                    emitter.send(SseEmitter.event().name("done").data(done, MediaType.APPLICATION_JSON));
                }
                emitter.complete();
            } catch (IOException e) {
                emitter.completeWithError(e);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                emitter.completeWithError(e);
            } catch (Exception e) {
                log.error("[{}] 流式作答异常", traceId, e);
                try {
                    emitter.send(SseEmitter.event().name("error")
                            .data(Map.of("bizCode", "INTERNAL_ERROR", "message", "生成失败"), MediaType.APPLICATION_JSON));
                } catch (IOException ignored) {
                    // 连接已断，无需再写
                }
                emitter.complete();
            }
        });
        return emitter;
    }

    public Map<String, Object> reset() {
        eventLog.clear();
        eventLog.record("SYSTEM", "RESET", "事件时间线已清空；语料与角色为内置只读数据");
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("docs", 7);
        data.put("roles", 3);
        return data;
    }
}
