package com.example.ai.gateway;

import com.example.ai.support.BizException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.RestClient;
import reactor.core.publisher.Flux;

import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;

/** 在线模式通过 Spring AI 调用 OpenAI 兼容服务。 */
public class OpenAiCompatGateway implements ModelGateway {

    private final AiProperties props;
    private final ChatClient client;

    public OpenAiCompatGateway(AiProperties props) {
        this.props = props;
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(props.timeoutMs());
        requestFactory.setReadTimeout(props.timeoutMs());
        OpenAiApi api = OpenAiApi.builder()
                .baseUrl(props.baseUrl().strip().replaceAll("/+$", ""))
                .completionsPath("/chat/completions")
                .apiKey(props.apiKey())
                .restClientBuilder(RestClient.builder().requestFactory(requestFactory))
                .build();
        OpenAiChatModel model = OpenAiChatModel.builder()
                .openAiApi(api)
                .defaultOptions(OpenAiChatOptions.builder().model(props.model()).build())
                .retryTemplate(RetryTemplate.builder().maxAttempts(1).build())
                .build();
        client = ChatClient.create(model);
    }

    @Override
    public String mode() {
        return "openai";
    }

    @Override
    public String model() {
        return props.model();
    }

// #anchor:gateway
    @Override
    public String complete(ChatRequest request) {
        try {
            return client.prompt(prompt(request)).call().content();
        } catch (RuntimeException e) {
            if (NestedExceptionUtils.getMostSpecificCause(e) instanceof SocketTimeoutException) {
                throw timeout();
            }
            throw upstreamError();
        }
    }

    @Override
    public Flux<String> stream(ChatRequest request) {
        return Flux.defer(() -> client.prompt(prompt(request)).stream().content())
                .filter(text -> !text.isEmpty())
                .timeout(Duration.ofMillis(props.timeoutMs()))
                .onErrorMap(error -> error instanceof TimeoutException ? timeout() : upstreamError())
                .switchIfEmpty(Flux.error(new BizException(502, "AI_EMPTY_RESPONSE", "模型未返回正文")));
    }
// #/anchor:gateway

    private Prompt prompt(ChatRequest request) {
        List<Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(request.system()));
        for (ChatTurn turn : request.turns()) {
            messages.add("assistant".equals(turn.role())
                    ? new AssistantMessage(turn.content()) : new UserMessage(turn.content()));
        }
        messages.add(new UserMessage(request.lastUser()));
        return new Prompt(messages, OpenAiChatOptions.builder().maxTokens(request.maxTokens()).build());
    }

    private BizException timeout() {
        return new BizException(504, "AI_TIMEOUT", "模型响应超过 " + props.timeoutMs() + "ms");
    }

    private BizException upstreamError() {
        return new BizException(502, "AI_UPSTREAM_ERROR", "OpenAI 兼容服务调用失败，请检查地址、模型名和凭据");
    }
}
