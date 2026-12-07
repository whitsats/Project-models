package com.example.idem.web.dto;

/** 页面提交的请求体：全部用包装类型，缺字段时由业务层给出 400 而不是 JSON 反序列化炸 500 */
public final class Requests {

    private Requests() {
    }

    public record CreateOrder(String orderNo, Integer amount, String idemKey) {
    }

    public record PayCallback(String idemKey) {
    }

    public record Redeliver(String msgId, Integer times, Integer failuresBeforeSuccess) {
    }

    public record CreateTask(String taskNo, String idemKey) {
    }
}
