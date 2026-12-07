package com.example.ai.gateway;

import java.util.List;

/**
 * 一次模型调用的入参：system 提示词 + 历史消息 + 本轮用户问题。
 * 生产里无论用 Spring AI 的 ChatClient 还是直接打协议，最终都会收敛成这一份结构。
 */
public record ChatRequest(String system, List<ChatTurn> turns, String prompt, int maxTokens) {

    public String lastUser() {
        return prompt == null ? "" : prompt;
    }
}
