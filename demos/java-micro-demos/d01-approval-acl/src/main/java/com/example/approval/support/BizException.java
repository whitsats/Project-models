package com.example.approval.support;

/**
 * 业务异常：带上 HTTP 状态码 + 机器可读 code，由 GlobalExceptionHandler 统一翻译成响应。
 * 好处是业务代码只管 throw「什么错了」，不用自己拼 ResponseEntity。
 */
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
