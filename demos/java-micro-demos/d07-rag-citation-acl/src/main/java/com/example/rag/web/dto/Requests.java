package com.example.rag.web.dto;

/** 演示接口请求体：query 与 role 都必须显式给出。 */
public final class Requests {

    private Requests() {
    }

    public record Search(String query, String role) {
    }
}
