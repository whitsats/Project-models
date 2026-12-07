package com.example.rag.web;

import com.example.rag.rag.Corpus;
import com.example.rag.rag.RoleDirectory;
import com.example.rag.service.EventLogService;
import com.example.rag.service.RagService;
import com.example.rag.support.BizException;
import jakarta.servlet.http.HttpServletResponse;
import com.example.rag.web.dto.Requests;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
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
 * Controller 只做取参、校验与转发；权限过滤、召回、精排、引用拼接都在 service / rag 层。
 */
@RestController
@RequestMapping("/api")
public class RagController {

    private final RagService rag;
    private final RoleDirectory roles;
    private final Corpus corpus;
    private final EventLogService eventLog;
    private final int topK;
    private final int finalK;
    private final int rrfK;

    public RagController(RagService rag, RoleDirectory roles, Corpus corpus, EventLogService eventLog,
                         @Value("${demo.rag.top-k:5}") int topK,
                         @Value("${demo.rag.final-k:3}") int finalK,
                         @Value("${demo.rag.rrf-k:60}") int rrfK) {
        this.rag = rag;
        this.roles = roles;
        this.corpus = corpus;
        this.eventLog = eventLog;
        this.topK = topK;
        this.finalK = finalK;
        this.rrfK = rrfK;
    }

    @GetMapping("/overview")
    public ApiResult<Map<String, Object>> overview() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("chunks", corpus.all().size());
        data.put("docs", corpus.all().stream().map(c -> c.docId()).distinct().count());
        data.put("roles", roles.all());
        data.put("topK", topK);
        data.put("finalK", finalK);
        data.put("rrfK", rrfK);
        data.put("embedding", "离线哈希向量（demo 替身，不联网、无需 Key）");
        data.put("hint", "同一问题切换角色：研发问财务制度会被检索前权限过滤直接拒答");
        return ApiResult.ok(data);
    }

    @GetMapping("/roles")
    public ApiResult<List<RoleDirectory.Role>> roles() {
        return ApiResult.ok(roles.all());
    }

    @PostMapping("/search")
    public ApiResult<Map<String, Object>> search(@RequestBody(required = false) Requests.Search req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        String query = requireQuery(req.query());
        return ApiResult.ok(rag.search(query, roles.get(req.role()).id()));
    }

    /** 引用流式的第一步就是 hits 事件：页面先看召回片段，再看带 [n] 的回答。 */
    @GetMapping(value = "/answer/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@RequestParam String query, @RequestParam String role, HttpServletResponse response) {
        String q = requireQuery(query);
        SseEmitter stream = rag.stream(q, roles.get(role).id());
        response.setHeader("X-Accel-Buffering", "no");
        return stream;
    }

    @GetMapping("/events")
    public ApiResult<List<Map<String, Object>>> events(@RequestParam(defaultValue = "30") int limit) {
        return ApiResult.ok(eventLog.recent(limit));
    }

    /** 真实重置：清空事件时间线；语料与角色是内置只读数据，无需重建。 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        return ApiResult.ok(rag.reset());
    }

    private String requireQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new BizException(400, "BAD_QUERY", "缺少必填参数：query");
        }
        String q = query.trim();
        if (q.length() > 200) {
            throw new BizException(400, "BAD_QUERY", "query 不能超过 200 字");
        }
        return q;
    }
}
