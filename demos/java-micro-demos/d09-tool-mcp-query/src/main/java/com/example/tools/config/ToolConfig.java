package com.example.tools.config;

import com.example.tools.ai.MockToolDecider;
import com.example.tools.ai.OpenAiToolDecider;
import com.example.tools.ai.ToolDecider;
import com.example.tools.ai.ToolProperties;
import com.example.tools.mcp.McpClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 决策器装配：有真实 Key 走 OpenAI 兼容 function calling，没有就回退离线规则。
 * 业务层只注入 ToolDecider，换模型时 Controller / Service 一行不改。
 */
@Configuration
public class ToolConfig {

    @Bean
    public ToolDecider toolDecider(ToolProperties props, McpClient client, ObjectMapper json) {
        return props.hasRealKey() ? new OpenAiToolDecider(props, client, json) : new MockToolDecider();
    }
}
