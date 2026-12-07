package com.example.ai.service;

import com.example.ai.gateway.AiProperties;
import com.example.ai.support.BizException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 超时降级：模型慢不等于系统坏。到达超时点立刻放弃本次调用，
 * 返回「规则兜底答案 + 明确的降级标识」，页面用黄色提示而不是红色报错。
 */
@Service
public class TimeoutDemoService {

    private final AiProperties props;
    private final EventLogService eventLog;

    public TimeoutDemoService(AiProperties props, EventLogService eventLog) {
        this.props = props;
        this.eventLog = eventLog;
    }

    public Map<String, Object> simulate(int delayMs, int timeoutMs) {
        if (delayMs < 0 || delayMs > 3000) {
            throw new BizException(400, "BAD_DELAY", "delayMs 必须在 0~3000 之间");
        }
        if (timeoutMs < 100 || timeoutMs > 3000) {
            throw new BizException(400, "BAD_TIMEOUT", "timeoutMs 必须在 100~3000 之间");
        }
        long start = System.currentTimeMillis();
        Map<String, Object> result = new LinkedHashMap<>();

// #anchor:degrade
        // 超时阈值从配置来（OPENAI_TIMEOUT_MS），绝不写死在业务代码里
        boolean willTimeout = delayMs > timeoutMs;
        if (willTimeout) {
            // 只等到超时点就放弃，不陪模型继续等：HTTP 线程和用户都不该被拖住
            sleep(timeoutMs);
            result.put("degraded", true);
            result.put("fallback", "RULE_BASED_ANSWER");
            result.put("bizCode", "AI_TIMEOUT_DEGRADED");
            result.put("answer", "【降级回答】模型在 " + timeoutMs + "ms 内没有返回，先给你规则兜底结论："
                    + "本单合同金额超过 100 万，按制度必须二次复核后才能进入付款流程。");
            result.put("nextStep", "已把本次超时计入监控；用户可点「重试」，后台会在熔断窗口后恢复真实模型调用");
            eventLog.record("AI", "DEGRADED", "模型延迟 " + delayMs + "ms > 超时 " + timeoutMs + "ms，已降级为规则答案");
        } else {
            sleep(delayMs);
            result.put("degraded", false);
            result.put("fallback", "NONE");
            result.put("bizCode", "OK");
            result.put("answer", "【模型正常返回】本轮耗时 " + delayMs + "ms，未超过 " + timeoutMs + "ms 阈值。"
                    + "真实项目里这里就是模型原文，超时阈值与重试次数都来自配置中心。");
            result.put("nextStep", "无需降级");
            eventLog.record("AI", "APPLIED", "模型 " + delayMs + "ms 返回，未触发降级");
        }
        result.put("thresholdMs", timeoutMs);
        result.put("configuredTimeoutMs", props.timeoutMs());
        result.put("elapsedMs", System.currentTimeMillis() - start);
// #/anchor:degrade
        return result;
    }

    private void sleep(int ms) {
        if (ms <= 0) {
            return;
        }
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException(500, "INTERRUPTED", "演示被中断");
        }
    }
}
