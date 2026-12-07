package com.example.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * D7 入口：企业知识库一镜双演（混合检索 → RRF → 精排 → 引用流式 → 检索前权限拒答）。
 * 语料全部内置，零外部依赖即可启动，不需要向量库或 API Key。
 */
@SpringBootApplication
public class RagApplication {

    public static void main(String[] args) {
        SpringApplication.run(RagApplication.class, args);
    }
}
