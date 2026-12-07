package com.example.rag.rag;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * RRF（Reciprocal Rank Fusion）：只认「名次」不认「分数」，把多路召回拼成一张榜。
 * score = Σ 1 / (k + rank)，k 一般取 60：名次越靠前贡献越大，且不会被某一路的高分绑架。
 */
@Component
public class Rrf {

    public Map<String, Double> fuse(List<Map<String, Integer>> rankedLists, int k) {
// #anchor:rrf
        Map<String, Double> fused = new HashMap<>();
        // 每一路召回各投一票：k=60 是平滑常数，名次越靠前贡献越大
        for (Map<String, Integer> ranks : rankedLists) {
            for (Map.Entry<String, Integer> e : ranks.entrySet()) {
                // 只加「1 / (60 + 名次)」：自己和自己比没有意义，跨路比名次才稳定
                fused.merge(e.getKey(), 1.0 / (k + e.getValue()), Double::sum);
            }
        }
        return fused;
// #/anchor:rrf
    }
}
