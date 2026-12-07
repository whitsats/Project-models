package com.example.tools.ai;

import java.util.Map;

/**
 * 决策器抽象：只负责「选工具 + 给参数」和「把工具结果说成人话」。
 * 它没有权限执行任何写操作——真正的闸门在 MCP 服务端，换模型也绕不过去。
 */
public interface ToolDecider {

    /** mock = 离线规则决策器；openai = 真实 OpenAI 兼容 function calling。 */
    String mode();

    String model();

    Decision decide(String question);

    String answer(String question, Decision decision, Map<String, Object> data);
}
