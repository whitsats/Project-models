package com.example.tools.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 模型接入配置：只认三项（base-url / api-key / model），全部来自环境变量。
 * api-key 为空 → 自动进入离线 Mock 决策器，页头显式标注，绝不静默假装调了模型。
 */
@Component
public class ToolProperties {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutMs;

    public ToolProperties(@Value("${demo.ai.base-url:http://127.0.0.1:11434/v1}") String baseUrl,
                          @Value("${demo.ai.api-key:}") String apiKey,
                          @Value("${demo.ai.model:mock-local}") String model,
                          @Value("${demo.ai.timeout-ms:8000}") int timeoutMs) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.timeoutMs = timeoutMs;
    }

    public boolean hasRealKey() {
        if (apiKey == null || apiKey.isBlank()) {
            return false;
        }
        return !apiKey.startsWith("sk-please-replace") && !apiKey.equals("your-key-here");
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String apiKey() {
        return apiKey;
    }

    public String model() {
        return model;
    }

    public int timeoutMs() {
        return timeoutMs;
    }
}
