package com.example.tools.ai;

import org.springframework.ai.chat.messages.AssistantMessage;

import java.util.Map;

/** 模型（或离线规则）给出的「选哪个工具、带什么参数」，工具本身还没执行。 */
public record Decision(String tool, Map<String, Object> arguments, String reason, AssistantMessage proposal) {

    public Decision(String tool, Map<String, Object> arguments, String reason) {
        this(tool, arguments, reason, null);
    }

    public static Decision none(String reason) {
        return new Decision("", Map.of(), reason);
    }

    public boolean matched() {
        return tool != null && !tool.isBlank();
    }
}
