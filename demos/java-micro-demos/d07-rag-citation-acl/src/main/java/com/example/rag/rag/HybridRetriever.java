package com.example.rag.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 检索编排：先按角色裁剪可见范围 → 向量召回 + BM25 召回 → RRF 融合 → 精排 → 取 Top-N。
 * 顺序不能反：「先检索再过滤」意味着无权文档已经进了模型上下文，删结果也来不及防泄露。
 */
@Component
public class HybridRetriever {

    private final Corpus corpus;
    private final RoleDirectory roles;
    private final VectorIndex vector;
    private final Bm25Index bm25;
    private final Rrf rrf;
    private final Reranker reranker;
    private final int topK;
    private final int finalK;
    private final int rrfK;

    public HybridRetriever(Corpus corpus, RoleDirectory roles, VectorIndex vector, Bm25Index bm25,
                           Rrf rrf, Reranker reranker,
                           @Value("${demo.rag.top-k:5}") int topK,
                           @Value("${demo.rag.final-k:3}") int finalK,
                           @Value("${demo.rag.rrf-k:60}") int rrfK) {
        this.corpus = corpus;
        this.roles = roles;
        this.vector = vector;
        this.bm25 = bm25;
        this.rrf = rrf;
        this.reranker = reranker;
        this.topK = topK;
        this.finalK = finalK;
        this.rrfK = rrfK;
    }

    public record BeforeRerank(Chunk chunk, double fusion, int rank) {
    }

    public record Retrieval(RoleDirectory.Role role, String query, int totalChunks, int visibleChunks,
                            int blockedChunks, boolean denied,
                            List<VectorIndex.Scored> vectorHits, List<Bm25Index.Scored> bm25Hits,
                            List<BeforeRerank> before, List<Reranker.Ranked> hits) {
    }

    public Retrieval retrieve(String query, String roleId) {
        RoleDirectory.Role role = roles.get(roleId);
        List<String> tokens = TextTokenizer.tokenize(query);

// #anchor:acl
        // 任何召回之前先确定角色能检索的片段，只展示匿名计数。
        List<Chunk> visible = corpus.visibleTo(role.scopes());
        int blockedChunks = corpus.all().size() - visible.size();
        // 能从公开主题规则确定无权时，直接拒绝，跳过两路召回。
        if (roles.deniesTopic(role, query)) {
            return new Retrieval(role, query, corpus.all().size(), visible.size(), blockedChunks,
                    true, List.of(), List.of(), List.of(), List.of());
        }
// #/anchor:acl

        // 两路召回各取前 topK：向量擅长语义相近，BM25 擅长精确词
        List<VectorIndex.Scored> vectorHits = vector.search(visible, tokens, topK);
        List<Bm25Index.Scored> bm25Hits = bm25.search(visible, tokens, topK);

        // RRF 只看名次：两路都靠前的片段得分最高，避免被某一路的高分绑架
        Map<String, Integer> vectorRank = new HashMap<>();
        vectorHits.forEach(s -> vectorRank.put(s.chunk().id(), s.rank()));
        Map<String, Integer> bm25Rank = new HashMap<>();
        bm25Hits.forEach(s -> bm25Rank.put(s.chunk().id(), s.rank()));
        Map<String, Double> fused = rrf.fuse(List.of(vectorRank, bm25Rank), rrfK);

        List<Chunk> candidates = visible.stream().filter(c -> fused.containsKey(c.id())).toList();
        List<BeforeRerank> before = new ArrayList<>();
        for (Chunk c : candidates) {
            before.add(new BeforeRerank(c, fused.get(c.id()), 0));
        }
        before.sort(Comparator.comparingDouble(BeforeRerank::fusion).reversed());
        List<BeforeRerank> rankedBefore = new ArrayList<>();
        for (int i = 0; i < before.size(); i++) {
            rankedBefore.add(new BeforeRerank(before.get(i).chunk(), before.get(i).fusion(), i + 1));
        }

        // 精排：融合分 + 字面覆盖度，Top-N 才拿去拼答案
        List<Reranker.Ranked> hits = reranker.rerank(candidates, fused, tokens, finalK);

        return new Retrieval(role, query, corpus.all().size(), visible.size(), blockedChunks,
                false, vectorHits, bm25Hits, rankedBefore, hits);
    }

    /** 把一次检索摊平成页面需要的结构（分数保留 4 位，便于对比）。 */
    public Map<String, Object> view(Retrieval r) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", r.query());
        out.put("role", Map.of("id", r.role().id(), "label", r.role().label(),
                "scopes", r.role().scopes(), "description", r.role().description()));
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("totalChunks", r.totalChunks());
        stage.put("visibleChunks", r.visibleChunks());
        stage.put("blockedChunks", r.blockedChunks());
        stage.put("vectorHits", r.vectorHits().size());
        stage.put("bm25Hits", r.bm25Hits().size());
        stage.put("fused", r.before().size());
        stage.put("final", r.hits().size());
        out.put("stage", stage);
        out.put("vectorHits", r.vectorHits().stream().map(s -> Map.of(
                "chunkId", s.chunk().id(), "title", s.chunk().title(),
                "score", round(s.score()), "rank", s.rank())).toList());
        out.put("bm25Hits", r.bm25Hits().stream().map(s -> Map.of(
                "chunkId", s.chunk().id(), "title", s.chunk().title(),
                "score", round(s.score()), "rank", s.rank())).toList());
        out.put("beforeRerank", r.before().stream().map(b -> Map.of(
                "chunkId", b.chunk().id(), "title", b.chunk().title(),
                "fusion", round(b.fusion()), "rank", b.rank())).toList());
        List<Map<String, Object>> hits = new ArrayList<>();
        for (Reranker.Ranked h : r.hits()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("chunkId", h.chunk().id());
            m.put("docId", h.chunk().docId());
            m.put("title", h.chunk().title());
            m.put("dept", h.chunk().dept());
            m.put("snippet", h.chunk().snippet(150));
            m.put("score", round(h.score()));
            m.put("fusion", round(h.fusion()));
            m.put("coverage", round(h.coverage()));
            m.put("rank", h.rank());
            hits.add(m);
        }
        out.put("hits", hits);
        return out;
    }

    public static double round(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }
}
