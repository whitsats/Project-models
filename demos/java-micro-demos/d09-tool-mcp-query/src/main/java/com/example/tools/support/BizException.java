package com.example.tools.support;

/** 业务异常：带上 HTTP 状态与业务码，交给全局异常出口统一转成响应壳。 */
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
