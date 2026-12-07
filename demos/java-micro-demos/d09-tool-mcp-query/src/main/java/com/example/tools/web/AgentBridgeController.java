package com.example.tools.web;

import com.example.tools.support.BizException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/** 复用 Java 演示进程作为 D10 的入口。只转发两种固定的编排请求。 */
@RestController
@RequestMapping("/api/agent")
public class AgentBridgeController {
    private static final Logger log = LoggerFactory.getLogger(AgentBridgeController.class);
    private final RestClient python;
    private final ObjectMapper json;

    public AgentBridgeController(@Value("${demo.agent.base-url}") String baseUrl,
                                 @Value("${demo.agent.timeout-ms}") int timeoutMs, ObjectMapper json) {
        this.json = json;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        python = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @PostMapping(value = "/run", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JsonNode> run(@RequestBody JsonNode body) {
        return forward("/api/run", body);
    }

    @PostMapping(value = "/resume", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JsonNode> resume(@RequestBody JsonNode body) {
        return forward("/api/resume", body);
    }

    private ResponseEntity<JsonNode> forward(String path, JsonNode body) {
        if (!body.isObject()) {
            throw new BizException(400, "BAD_BODY", "请求体必须是 JSON 对象");
        }
        String trace = TraceIdHolder.current();
        try {
            return python.post().uri(path).header("X-Trace-Id", trace)
                    .contentType(MediaType.APPLICATION_JSON).body(body)
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        if (status >= 500) {
                            return degrade(path, "Python HTTP " + status);
                        }
                        JsonNode result = json.readTree(response.getBody());
                        if (result == null || !result.isObject() || !trace.equals(result.path("traceId").asText())
                                || !result.path("bizCode").isTextual()) {
                            return degrade(path, "Python 响应不符合契约");
                        }
                        log.info("Agent {} -> {} {}", path, status, result.path("bizCode").asText());
                        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(result);
                    });
        } catch (RestClientException e) {
            return degrade(path, e.getClass().getSimpleName());
        }
    }

    private ResponseEntity<JsonNode> degrade(String path, String reason) {
        log.warn("Agent {} 降级为人工核对: {}", path, reason);
        var result = ApiResult.failWithData(503, "AGENT_DEGRADED", "旁路调用未能确认结果，请人工核对",
                Map.of("fallback", "MANUAL_REVIEW", "outcomeUnknown", true));
        return ResponseEntity.status(503).body(json.valueToTree(result));
    }
}
