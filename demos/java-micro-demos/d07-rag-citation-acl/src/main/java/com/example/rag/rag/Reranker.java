package com.example.rag.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 精排（Rerank）：融合后的粗排只看名次，精排再按「和问题的字面覆盖度」重排一次。
 * 生产用交叉编码器（Cross-Encoder）模型；这里用可复现的覆盖率替代，讲清「精排是第二道排序」这件事。
 */
@Component
public class Reranker {

    public record Ranked(Chunk chunk, double score, double fusion, double coverage, int rank) {
    }

    public List<Ranked> rerank(List<Chunk> candidates, Map<String, Double> fused,
                               List<String> queryTokens, int topK) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        double maxFusion = fused.values().stream().mapToDouble(Double::doubleValue).max().orElse(1);
        if (maxFusion <= 0) {
            maxFusion = 1;
        }
// #anchor:rerank
        List<Ranked> scored = new ArrayList<>();
        for (Chunk c : candidates) {
            // 融合分归一化：不同查询的 RRF 绝对分值不可比，先除最大值
            double f = fused.getOrDefault(c.id(), 0.0);
            // 覆盖度：问题的词有多少真的出现在这段原文里
            double coverage = coverage(c, queryTokens);
            // 0.55 给召回共识，0.45 给字面覆盖；生产里这一层是 Cross-Encoder 模型
            double score = 0.55 * (f / maxFusion) + 0.45 * coverage;
            scored.add(new Ranked(c, score, f, coverage, 0));
        }
// #/anchor:rerank
        scored.sort(Comparator.comparingDouble(Ranked::score).reversed());
        List<Ranked> top = scored.size() > topK ? scored.subList(0, topK) : scored;
        List<Ranked> ranked = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            Ranked r = top.get(i);
            ranked.add(new Ranked(r.chunk(), r.score(), r.fusion(), r.coverage(), i + 1));
        }
        return ranked;
    }

    private double coverage(Chunk chunk, List<String> queryTokens) {
        if (queryTokens.isEmpty()) {
            return 0;
        }
        long hit = queryTokens.stream().filter(chunk.tokens()::contains).count();
        return (double) hit / queryTokens.size();
    }
}
