package com.example.ai.web.dto;

/** 演示接口的请求体（只保留必要字段，缺字段一律 400，不隐式补默认值）。 */
public final class Requests {

    private Requests() {
    }

    public record Extract(String docType, String text) {
    }

    public record Timeout(int delayMs, int timeoutMs) {
    }
}
