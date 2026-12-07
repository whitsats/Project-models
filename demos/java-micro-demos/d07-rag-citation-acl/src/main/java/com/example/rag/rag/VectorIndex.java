package com.example.rag.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 向量召回的离线替身：把 token 哈希到固定维度，再做余弦相似度。
 * 它不联网、不需要 embedding Key，但保留了「语义相近的片段向量也相近」这一核心行为，
 * 课堂用来演示「向量和 BM25 召回的结果不一样，所以要融合」。
 */
@Component
public class VectorIndex {

    private static final int DIM = 256;
    private final Map<String, double[]> cache = new ConcurrentHashMap<>();
    private final double minScore;

    public VectorIndex(@Value("${demo.rag.min-vector-score:0.15}") double minScore) {
        this.minScore = minScore;
    }

    public record Scored(Chunk chunk, double score, int rank) {
    }

    public List<Scored> search(List<Chunk> corpus, List<String> queryTokens, int topK) {
        if (corpus.isEmpty() || queryTokens.isEmpty()) {
            return List.of();
        }
// #anchor:vector
        // 问题也编成同维度向量：只有同一套坐标系的向量才能比相似度
        double[] q = vector(queryTokens);
        List<Scored> scored = new ArrayList<>();
        for (Chunk c : corpus) {
            // 片段向量缓存起来：语料不变时不需要重复算
            double[] v = cache.computeIfAbsent(c.id(), k -> vector(c.tokens()));
            // 余弦相似度：只看方向不看长度，所以长片段不会天然占便宜
            double score = cosine(q, v);
            // 低于阈值视为噪声：检索要有下限，否则「随便一段话」也会被当成证据
            if (score >= minScore) {
                scored.add(new Scored(c, score, 0));
            }
        }
// #/anchor:vector
        scored.sort(Comparator.comparingDouble(Scored::score).reversed());
        List<Scored> top = scored.size() > topK ? scored.subList(0, topK) : scored;
        List<Scored> ranked = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            ranked.add(new Scored(top.get(i).chunk(), top.get(i).score(), i + 1));
        }
        return ranked;
    }

    private double[] vector(List<String> tokens) {
        double[] v = new double[DIM];
        for (String t : tokens) {
            v[Math.floorMod(t.hashCode(), DIM)] += 1;
        }
        double norm = 0;
        for (double x : v) {
            norm += x * x;
        }
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < DIM; i++) {
                v[i] /= norm;
            }
        }
        return v;
    }

    private double cosine(double[] a, double[] b) {
        double dot = 0;
        for (int i = 0; i < DIM; i++) {
            dot += a[i] * b[i];
        }
        return dot;
    }
}
