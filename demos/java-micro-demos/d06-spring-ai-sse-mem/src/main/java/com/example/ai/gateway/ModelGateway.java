package com.example.ai.gateway;

import reactor.core.publisher.Flux;

/**
 * 模型网关抽象（Demo 只保留两个动作：一次问答 / 一次流式问答）。
 *
 * 它对应 Spring AI 里 ChatClient 的语义：
 *   chatClient.prompt().system(...).messages(...).call().content()
 *   chatClient.prompt().stream().content()   → Flux<String>
 * 业务代码只依赖这个接口，换模型只换实现，Controller / Service 一行不改。
 */
public interface ModelGateway {

    /** mock = 本地离线；openai = 真实 OpenAI 兼容接口。 */
    String mode();

    String model();

    String complete(ChatRequest request);

    Flux<String> stream(ChatRequest request);
}
