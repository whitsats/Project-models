package com.example.paging.web.dto;

/** 页面请求体：包装类型 + 业务层校验 */
public final class Requests {

    private Requests() {
    }

    public record Export(Integer rows, String mode) {
    }
}
