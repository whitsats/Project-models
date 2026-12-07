package com.example.tools.mcp;

import com.example.tools.support.BizException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/** D9 的本机客户端，使用 Streamable HTTP 上的 JSON 应答。 */
@Component
public class McpClient {
    public record CallResult(boolean ok, String bizCode, String message, int status,
                             List<Map<String, Object>> trace, Map<String, Object> data,
                             String requestFrame, String responseFrame) {}

    private record Exchange(String request, String response, Map<String, Object> decoded) {}

    private final ServletWebServerApplicationContext web;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final AtomicInteger seq = new AtomicInteger();
    private volatile String protocolVersion;

    public McpClient(ServletWebServerApplicationContext web, ObjectMapper json) {
        this.web = web;
        this.json = json;
    }

    // #anchor:frame
    public CallResult callTool(String name, Map<String, Object> arguments) {
        connect();
        // JSON-RPC 的 id 串起请求与响应，工具名称和参数留在 params。
        var exchange = exchange("tools/call", Map.of("name", name, "arguments", arguments), protocolVersion);
        var response = exchange.decoded();
        if (response.get("error") instanceof Map<?, ?> rawError) {
            var error = asMap(rawError);
            var data = asMap(error.get("data"));
            return new CallResult(false, String.valueOf(data.getOrDefault("bizCode", "TOOL_ERROR")),
                    String.valueOf(error.getOrDefault("message", "工具调用失败")),
                    data.get("status") instanceof Number n ? n.intValue() : 400,
                    asTrace(data.get("trace")), Map.of(), exchange.request(), exchange.response());
        }
        var result = asMap(response.get("result"));
        if (result.isEmpty() || Boolean.TRUE.equals(result.get("isError"))) {
            throw transportError();
        }
        var meta = asMap(result.get("_meta"));
        return new CallResult(true, "OK", "ok", 200, asTrace(meta.get("demoTrace")),
                asMap(result.get("structuredContent")), exchange.request(), exchange.response());
    }
    // #/anchor:frame

    public List<Map<String, Object>> listTools() {
        connect();
        var response = exchange("tools/list", Map.of(), protocolVersion).decoded();
        var result = asMap(response.get("result"));
        if (!(result.get("tools") instanceof List<?> tools)) {
            throw transportError();
        }
        return tools.stream().map(this::asMap).toList();
    }

    private synchronized void connect() {
        if (protocolVersion != null) {
            return;
        }
        var response = exchange("initialize", Map.of("protocolVersion", McpServer.PROTOCOL_VERSION,
                "capabilities", Map.of(), "clientInfo", Map.of("name", "d09-client", "version", "1.0.0")), null);
        var result = asMap(response.decoded().get("result"));
        if (!McpServer.PROTOCOL_VERSION.equals(result.get("protocolVersion"))) {
            throw new BizException(502, "MCP_VERSION_MISMATCH", "MCP 服务协议版本不匹配");
        }
        send(write(Map.of("jsonrpc", "2.0", "method", "notifications/initialized")),
                McpServer.PROTOCOL_VERSION, 202);
        protocolVersion = McpServer.PROTOCOL_VERSION;
    }

    private Exchange exchange(String method, Map<String, Object> params, String version) {
        int id = seq.incrementAndGet();
        String request = write(Map.of("jsonrpc", "2.0", "id", id, "method", method, "params", params));
        String response = send(request, version, 200);
        try {
            var decoded = json.readValue(response, new TypeReference<Map<String, Object>>() {});
            if (decoded == null || !"2.0".equals(decoded.get("jsonrpc")) || !Objects.equals(id, decoded.get("id"))) {
                throw transportError();
            }
            return new Exchange(request, response, decoded);
        } catch (JsonProcessingException e) {
            throw transportError();
        }
    }

    private String send(String body, String version, int expectedStatus) {
        URI endpoint = URI.create("http://127.0.0.1:" + web.getWebServer().getPort() + "/mcp");
        var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(4))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream");
        if (version != null) {
            request.header("MCP-Protocol-Version", version);
        }
        try {
            var response = http.send(request.POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != expectedStatus) {
                throw transportError();
            }
            return response.body();
        } catch (IOException e) {
            throw transportError();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw transportError();
        }
    }

    private String write(Map<String, Object> data) {
        try {
            return json.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            throw transportError();
        }
    }

    private Map<String, Object> asMap(Object raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (raw instanceof Map<?, ?> map) {
            map.forEach((k, v) -> out.put(String.valueOf(k), v));
        }
        return out;
    }

    private List<Map<String, Object>> asTrace(Object raw) {
        return raw instanceof List<?> list ? list.stream().map(this::asMap).toList() : List.of();
    }

    private BizException transportError() {
        return new BizException(502, "MCP_TRANSPORT_ERROR", "本机 MCP 请求失败或返回无效响应");
    }
}
