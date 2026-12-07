package com.example.cache.web.dto;

/** 页面请求体：包装类型 + 业务层校验，缺字段返回 400 而不是 500 */
public final class Requests {

    private Requests() {
    }

    public record Penetration(Long id, Integer times, String mode) {
    }

    public record Breakdown(Integer threads, String mode) {
    }

    public record Avalanche(Integer keys, String mode) {
    }

    public record WriteConsistency(String strategy, Boolean racy) {
    }
}
