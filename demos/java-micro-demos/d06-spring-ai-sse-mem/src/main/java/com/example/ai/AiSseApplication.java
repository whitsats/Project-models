package com.example.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * D6 入口：AI 能力接入层 + 多轮会话记忆 + SSE 流式。
 * 单进程、零外部依赖即可启动（默认离线 Mock 模型）。
 */
@SpringBootApplication
public class AiSseApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiSseApplication.class, args);
    }
}
