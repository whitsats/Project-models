package com.example.cache.support;

/** 业务异常：带 HTTP 状态码 + 机器可读 code，由全局异常处理器统一翻译 */
public class BizException extends RuntimeException {

    private final int status;
    private final String code;

    public BizException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() {
        return status;
    }

    public String code() {
        return code;
    }
}
