package com.example.rag.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BM25：关键词召回，擅长「差旅」「600」这类精确词。
 * 它不知道近义词，也不理解语义；所以必须和向量召回互补，而不是二选一。
 */
@Component
public class Bm25Index {

    private static final double K1 = 1.5;
    private static final double B = 0.75;

    public record Scored(Chunk chunk, double score, int rank) {
    }

    public List<Scored> search(List<Chunk> corpus, List<String> queryTokens, int topK) {
        if (corpus.isEmpty() || queryTokens.isEmpty()) {
            return List.of();
        }
        // 平均文档长度：用来惩罚「长文档天然更容易命中」的偏差
        double avgLen = corpus.stream().mapToInt(c -> c.tokens().size()).average().orElse(1);
        Map<String, Integer> df = new HashMap<>();
        for (Chunk c : corpus) {
            for (String t : c.tokens()) {
                df.merge(t, 1, Integer::sum);
            }
        }
        List<Scored> scored = new ArrayList<>();
        for (Chunk c : corpus) {
            Map<String, Integer> tf = new HashMap<>();
            for (String t : c.tokens()) {
                tf.merge(t, 1, Integer::sum);
            }
// #anchor:bm25
            double score = 0;
            for (String q : queryTokens) {
                int f = tf.getOrDefault(q, 0);
                if (f == 0) {
                    continue;
                }
                int n = df.getOrDefault(q, 0);
                // IDF：越少见的词权重越高——「600」比「的」有信息量
                double idf = Math.log(1 + (corpus.size() - n + 0.5) / (n + 0.5));
                // TF 饱和 + 长度归一：同一个词出现 10 次不会比 3 次重要 3 倍
                score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * c.tokens().size() / avgLen));
// #/anchor:bm25
            }
            if (score > 0) {
                scored.add(new Scored(c, score, 0));
            }
        }
        scored.sort(Comparator.comparingDouble(Scored::score).reversed());
        List<Scored> top = scored.size() > topK ? scored.subList(0, topK) : scored;
        List<Scored> ranked = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            ranked.add(new Scored(top.get(i).chunk(), top.get(i).score(), i + 1));
        }
        return ranked;
    }
}
