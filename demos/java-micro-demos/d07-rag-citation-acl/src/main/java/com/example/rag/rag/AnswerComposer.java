package com.example.rag.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 答案拼装：只允许拿检索到的原文片段说话，每句话都带 [n] 引用。
 * 两类拒答：① 无权限（检索前就被过滤）；② 无证据（可见范围内没有能支撑问题的原文）。
 */
@Component
public class AnswerComposer {

    public record Answer(String text, boolean refused, String bizCode, String reason, List<Chunk> cited) {
    }

    public Answer compose(HybridRetriever.Retrieval retrieval) {
// #anchor:cite
        // 两类拒答有独立依据：先看公开主题权限，再看可见证据。
        if (retrieval.denied()) {
            return new Answer("", true, "REFUSED_NO_ACCESS",
                    "当前角色无权检索该主题，已在召回前拒绝。", List.of());
        }
        if (retrieval.hits().isEmpty()) {
            return new Answer("", true, "REFUSED_NO_EVIDENCE",
                    "当前可检索范围内没有该问题的原文证据。", List.of());
        }
        // 本 Demo 每个片段很短，完整引用可以保留分号或第二句后的条件。
        StringBuilder sb = new StringBuilder("根据检索到的原文片段：\n");
        List<Chunk> cited = new ArrayList<>();
        int i = 1;
        for (Reranker.Ranked hit : retrieval.hits()) {
            Chunk c = hit.chunk();
            cited.add(c);
            sb.append("[").append(i).append("] ").append(c.text()).append("\n");
            i++;
        }
        sb.append("以上结论均来自上述原文片段，未检索到的内容不做推测；如需引用请保留 [n] 编号。");
        return new Answer(sb.toString(), false, "OK", "", cited);
// #/anchor:cite
    }
}
