package com.example.ai.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 模型接入配置：只认三项（base-url / api-key / model），全部来自环境变量。
 * api-key 为空 → 自动进入离线 Mock 模式，页面顶部会显式标注，绝不静默假装调用了真模型。
 */
@Component
public class AiProperties {

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final int timeoutMs;
    private final int windowSize;

    public AiProperties(@Value("${demo.ai.base-url:}") String baseUrl,
                        @Value("${demo.ai.api-key:}") String apiKey,
                        @Value("${demo.ai.model:mock-local}") String model,
                        @Value("${demo.ai.timeout-ms:3000}") int timeoutMs,
                        @Value("${demo.ai.window-size:4}") int windowSize) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.timeoutMs = timeoutMs;
        this.windowSize = windowSize;
    }

    /** 只有当 key 是真实值时才走真模型；占位符 / 空值一律回退 Mock。 */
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

    public int windowSize() {
        return windowSize;
    }
}
