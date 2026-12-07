package com.example.ai.gateway;

import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.stream.Collectors;

/**
 * 离线 Mock 模型：不联网、不花钱、结果可复现。
 * 作用不是「假装有模型」，而是让课堂在没有 Key 的机器上也能完整演示
 * 流式打字机、会话记忆携带、结构化抽取、超时降级这四件事。
 */
public class MockChatGateway implements ModelGateway {

    @Override
    public String mode() {
        return "mock";
    }

    @Override
    public String model() {
        return "mock-local";
    }

    // 业务只认 ModelGateway 这一个接口；换成真模型时，这个方法整个被替换掉，调用方一行不用改
    @Override
    public String complete(ChatRequest request) {
        String q = request.lastUser() == null ? "" : request.lastUser().trim();
        String shortQ = q.length() > 28 ? q.substring(0, 28) + "…" : q;
        String history = request.turns().stream()
                .map(t -> t.role() + ":" + t.content())
                .collect(Collectors.joining(" | "));
        int historyChars = history.length();
        return "【本地 Mock 模型】收到问题「" + shortQ + "」。"
                + "本轮上下文携带 " + request.turns().size() + " 条历史消息（约 " + estimateTokens(history) + " tokens，"
                + historyChars + " 字符）。"
                + "回答按三步组织：① 先确认问题边界与输入资料；② 给出可执行的处理步骤；"
                + "③ 明确标注需要人工复核的不确定项。"
                + "配置 .env 里的 OPENAI_API_KEY 与 OPENAI_BASE_URL 后，这段话会替换成真实模型的回答。";
    }

    @Override
    public Flux<String> stream(ChatRequest request) {
        String answer = complete(request);
        return Flux.range(0, (answer.length() + 2) / 3)
                .map(i -> answer.substring(i * 3, Math.min(i * 3 + 3, answer.length())))
                .delayElements(Duration.ofMillis(18));
    }

    /** 粗估：中文约 1 字 1 token，英文按 4 字符 1 token，统一取 1.6 字符 ≈ 1 token。 */
    public static int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return (int) Math.ceil(text.length() / 1.6);
    }
}
