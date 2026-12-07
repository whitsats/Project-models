package com.example.tools.web.dto;

import java.util.Map;

/** 请求体只放「调用方真正要给的东西」，校验在 Controller / MCP 服务端各做一层。 */
public final class Requests {

    private Requests() {
    }

    public record Ask(String question) {
    }

    public record ToolCall(String name, Map<String, Object> arguments) {
    }
}
