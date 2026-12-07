package com.example.rag.rag;

import java.util.List;

/**
 * 知识库最小检索单元：一段原文 + 它属于哪个部门（dept 就是权限域）。
 * 生产里还要带 docId、页码、版本号，用于引用溯源与增量更新。
 */
public record Chunk(String id, String docId, String title, String dept, String text, List<String> tokens) {

    public String snippet(int max) {
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}
