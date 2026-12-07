package com.example.ai.service;

import com.example.ai.gateway.ChatTurn;

import java.util.List;

/**
 * Token 粗估：真实计费用模型自带的分词器，课堂用「字符数 / 1.6」足够比较相对大小。
 * 记住结论即可：上下文越长，成本线性上涨，且长到一定程度后回答质量反而下降。
 */
public final class Tokens {

    private Tokens() {
    }

    public static int estimate(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return (int) Math.ceil(text.length() / 1.6);
    }

    public static int estimateTurns(List<ChatTurn> turns) {
        int sum = 0;
        for (ChatTurn turn : turns) {
            sum += estimate(turn.content()) + 4;
        }
        return sum;
    }
}
