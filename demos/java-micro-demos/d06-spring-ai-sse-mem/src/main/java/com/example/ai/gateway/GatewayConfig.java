package com.example.ai.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 网关装配：有真实 Key 走 OpenAI 兼容接口，没有就回退离线 Mock。
 * 业务层只注入 ModelGateway，完全不知道背后是哪一个实现。
 */
@Configuration
public class GatewayConfig {

    @Bean
    public ModelGateway modelGateway(AiProperties props) {
        return props.hasRealKey()
                ? new OpenAiCompatGateway(props)
                : new MockChatGateway();
    }
}
