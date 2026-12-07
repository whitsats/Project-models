package com.example.tools.web;

import com.example.tools.mcp.McpServer;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/** 仅在本机提供无会话 Streamable HTTP。POST 请求走 JSON 响应，服务端不主动推事件。 */
@RestController
public class McpController {

    private final McpServer server;

    public McpController(McpServer server) {
        this.server = server;
    }

    @PostMapping(value = "/mcp", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> post(@RequestBody String frame, HttpServletRequest request) {
        if (!allowedOrigin(request)) {
            return ResponseEntity.status(403).build();
        }
        String version = request.getHeader("MCP-Protocol-Version");
        if (version != null && !version.equals(McpServer.PROTOCOL_VERSION)) {
            return ResponseEntity.badRequest().build();
        }
        String response = server.handle(frame);
        if (response == null) {
            return ResponseEntity.accepted().build();
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(response);
    }

    @GetMapping("/mcp")
    public ResponseEntity<Void> get(HttpServletRequest request) {
        if (!allowedOrigin(request)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.status(405).allow(HttpMethod.POST).build();
    }

    private boolean allowedOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        int port = request.getLocalPort();
        return origin == null || Set.of("http://127.0.0.1:" + port, "http://localhost:" + port).contains(origin);
    }
}
