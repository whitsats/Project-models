/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "acl": {
    "title": "① 检索前权限过滤",
    "file": "rag/HybridRetriever.java · L60–L67",
    "note": "先确定可见范围。明确无权的公开主题直接拒绝，其余问题只召回可见片段。",
    "lines": [
      {
        "n": 60,
        "t": "        // 任何召回之前先确定角色能检索的片段，只展示匿名计数。",
        "c": "在任何召回前计算访问范围"
      },
      {
        "n": 61,
        "t": "        List<Chunk> visible = corpus.visibleTo(role.scopes());",
        "c": "可见片段才可能参与向量和 BM25",
        "hl": "ok"
      },
      {
        "n": 62,
        "t": "        int blockedChunks = corpus.all().size() - visible.size();",
        "c": "阶段面板只展示过滤数量",
        "hl": "ok"
      },
      {
        "n": 63,
        "t": "        // 能从公开主题规则确定无权时，直接拒绝，跳过两路召回。",
        "c": "公开主题权限无需查询隐藏文档"
      },
      {
        "n": 64,
        "t": "        if (roles.deniesTopic(role, query)) {",
        "c": "判断该角色能否查询这个主题",
        "hl": "bad"
      },
      {
        "n": 65,
        "t": "            return new Retrieval(role, query, corpus.all().size(), visible.size(), blockedChunks,",
        "c": "拒绝时提前返回"
      },
      {
        "n": 66,
        "t": "                    true, List.of(), List.of(), List.of(), List.of());",
        "c": "检索分数和候选全部为空"
      },
      {
        "n": 67,
        "t": "        }",
        "c": "有权访问才进入后续召回"
      }
    ]
  },
  "bm25": {
    "title": "② BM25 关键词召回",
    "file": "rag/Bm25Index.java · L43–L53",
    "note": "BM25 的本质是「越少见的词越值钱，词出现太多次也不额外加分，长文档要扣分」。它擅长「600」「差旅」这类精确词，但不懂近义词。",
    "lines": [
      {
        "n": 43,
        "t": "            double score = 0;",
        "c": "单个片段的得分从 0 开始"
      },
      {
        "n": 44,
        "t": "            for (String q : queryTokens) {",
        "c": "只对问题里的词逐个累加"
      },
      {
        "n": 45,
        "t": "                int f = tf.getOrDefault(q, 0);",
        "c": "这个词在本片段里出现几次"
      },
      {
        "n": 46,
        "t": "                if (f == 0) {",
        "c": "没出现就跳过"
      },
      {
        "n": 47,
        "t": "                    continue;",
        "c": "跳过"
      },
      {
        "n": 48,
        "t": "                }",
        "c": "分支收口"
      },
      {
        "n": 49,
        "t": "                int n = df.getOrDefault(q, 0);",
        "c": "有多少片段包含这个词（算 IDF 用）"
      },
      {
        "n": 50,
        "t": "                // IDF：越少见的词权重越高——「600」比「的」有信息量",
        "c": "IDF：越少见的词权重越高——「600」比「的」有信息量",
        "hl": "ok"
      },
      {
        "n": 51,
        "t": "                double idf = Math.log(1 + (corpus.size() - n + 0.5) / (n + 0.5));",
        "c": "对数压缩：避免生僻词一家独大"
      },
      {
        "n": 52,
        "t": "                // TF 饱和 + 长度归一：同一个词出现 10 次不会比 3 次重要 3 倍",
        "c": "TF 饱和 + 长度归一：同一个词出现 10 次不比 3 次重要 3 倍",
        "hl": "ok"
      },
      {
        "n": 53,
        "t": "                score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * c.tokens().size() / avgLen));",
        "c": "得分 = IDF × 饱和 TF，命中多个词就累加"
      }
    ]
  },
  "vector": {
    "title": "③ 向量语义召回",
    "file": "rag/VectorIndex.java · L36–L48",
    "note": "向量召回先看「意思像不像」，而不是「字一样不一样」。Demo 用哈希词袋做离线替身，但保留了余弦相似度这个核心行为；生产换成 embedding 模型，接口与流程不变。",
    "lines": [
      {
        "n": 36,
        "t": "        // 问题也编成同维度向量：只有同一套坐标系的向量才能比相似度",
        "c": "问题也编成同维度向量：只有同一套坐标系才能比相似度"
      },
      {
        "n": 37,
        "t": "        double[] q = vector(queryTokens);",
        "c": "同一套坐标系是前提"
      },
      {
        "n": 38,
        "t": "        List<Scored> scored = new ArrayList<>();",
        "c": "收集候选结果"
      },
      {
        "n": 39,
        "t": "        for (Chunk c : corpus) {",
        "c": "遍历可见片段（权限已在上一步裁剪）"
      },
      {
        "n": 40,
        "t": "            // 片段向量缓存起来：语料不变时不需要重复算",
        "c": "片段向量缓存：语料不变时不重复算"
      },
      {
        "n": 41,
        "t": "            double[] v = cache.computeIfAbsent(c.id(), k -> vector(c.tokens()));",
        "c": "缓存是性能手段，不影响语义"
      },
      {
        "n": 42,
        "t": "            // 余弦相似度：只看方向不看长度，所以长片段不会天然占便宜",
        "c": "余弦相似度：只看方向不看长度",
        "hl": "ok"
      },
      {
        "n": 43,
        "t": "            double score = cosine(q, v);",
        "c": "所以长片段不会天然占便宜"
      },
      {
        "n": 44,
        "t": "            // 低于阈值视为噪声：检索要有下限，否则「随便一段话」也会被当成证据",
        "c": "阈值：低于它的相似度视为噪声，不算证据"
      },
      {
        "n": 45,
        "t": "            if (score >= minScore) {",
        "c": "过线才入榜"
      },
      {
        "n": 46,
        "t": "                scored.add(new Scored(c, score, 0));",
        "c": "入榜并保留原始分"
      },
      {
        "n": 47,
        "t": "            }",
        "c": "循环收口"
      },
      {
        "n": 48,
        "t": "        }",
        "c": "后面交给 RRF 只看名次"
      }
    ]
  },
  "rrf": {
    "title": "④ RRF 融合",
    "file": "rag/Rrf.java · L18–L26",
    "note": "RRF 只认名次、不认分数：向量分和 BM25 分的量纲根本不同，直接相加没有意义；换成「1/(60+名次)」就能把两路召回安全地拼成一张榜。",
    "lines": [
      {
        "n": 18,
        "t": "        Map<String, Double> fused = new HashMap<>();",
        "c": "融合结果：chunkId → 融合分"
      },
      {
        "n": 19,
        "t": "        // 每一路召回各投一票：k=60 是平滑常数，名次越靠前贡献越大",
        "c": "每一路召回各投一票"
      },
      {
        "n": 20,
        "t": "        for (Map<String, Integer> ranks : rankedLists) {",
        "c": "遍历每一路的名次表"
      },
      {
        "n": 21,
        "t": "            for (Map.Entry<String, Integer> e : ranks.entrySet()) {",
        "c": "遍历该路里的每个片段"
      },
      {
        "n": 22,
        "t": "                // 只加「1 / (60 + 名次)」：自己和自己比没有意义，跨路比名次才稳定",
        "c": "只加「1 / (60 + 名次)」：跨路比名次才稳定",
        "hl": "ok"
      },
      {
        "n": 23,
        "t": "                fused.merge(e.getKey(), 1.0 / (k + e.getValue()), Double::sum);",
        "c": "名次越靠前贡献越大，k=60 是平滑常数"
      },
      {
        "n": 24,
        "t": "            }",
        "c": "merge 累加：两路都靠前的片段自然排前面"
      },
      {
        "n": 25,
        "t": "        }",
        "c": "循环收口"
      },
      {
        "n": 26,
        "t": "        return fused;",
        "c": "返回融合后的榜单"
      }
    ]
  },
  "rerank": {
    "title": "⑤ 精排 Rerank",
    "file": "rag/Reranker.java · L30–L39",
    "note": "粗排看共识，精排看贴合：把「两路都靠前」和「问题的词真出现在原文里」加权合成，再取 Top-N 拼答案。生产里这一层换成 Cross-Encoder 模型，位置不变。",
    "lines": [
      {
        "n": 30,
        "t": "        List<Ranked> scored = new ArrayList<>();",
        "c": "精排结果"
      },
      {
        "n": 31,
        "t": "        for (Chunk c : candidates) {",
        "c": "遍历融合后的候选"
      },
      {
        "n": 32,
        "t": "            // 融合分归一化：不同查询的 RRF 绝对分值不可比，先除最大值",
        "c": "融合分归一化：不同查询的 RRF 分值不可比"
      },
      {
        "n": 33,
        "t": "            double f = fused.getOrDefault(c.id(), 0.0);",
        "c": "取该片段的融合分"
      },
      {
        "n": 34,
        "t": "            // 覆盖度：问题的词有多少真的出现在这段原文里",
        "c": "覆盖度：问题的词有多少真的出现在这段原文里"
      },
      {
        "n": 35,
        "t": "            double coverage = coverage(c, queryTokens);",
        "c": "覆盖度由 Reranker 自己算"
      },
      {
        "n": 36,
        "t": "            // 0.55 给召回共识，0.45 给字面覆盖；生产里这一层是 Cross-Encoder 模型",
        "c": "权重：0.55 给召回共识，0.45 给字面覆盖",
        "hl": "ok"
      },
      {
        "n": 37,
        "t": "            double score = 0.55 * (f / maxFusion) + 0.45 * coverage;",
        "c": "综合得分"
      },
      {
        "n": 38,
        "t": "            scored.add(new Ranked(c, score, f, coverage, 0));",
        "c": "入榜"
      },
      {
        "n": 39,
        "t": "        }",
        "c": "循环收口，后面统一排序取 Top-N"
      }
    ]
  },
  "cite": {
    "title": "⑥ 引用作答与拒答",
    "file": "rag/AnswerComposer.java · L20–L40",
    "note": "区分显式主题权限和可见证据。对课堂的短片段保留完整条款与对应引用。",
    "lines": [
      {
        "n": 20,
        "t": "        // 两类拒答有独立依据：先看公开主题权限，再看可见证据。",
        "c": "两类拒答分别依据权限与证据"
      },
      {
        "n": 21,
        "t": "        if (retrieval.denied()) {",
        "c": "公开主题规则已经确认无权",
        "hl": "bad"
      },
      {
        "n": 22,
        "t": "            return new Answer(\"\", true, \"REFUSED_NO_ACCESS\",",
        "c": "给出权限拒答码"
      },
      {
        "n": 23,
        "t": "                    \"当前角色无权检索该主题，已在召回前拒绝。\", List.of());",
        "c": "提示此请求在召回前结束"
      },
      {
        "n": 24,
        "t": "        }",
        "c": "结束权限判断"
      },
      {
        "n": 25,
        "t": "        if (retrieval.hits().isEmpty()) {",
        "c": "可见范围没有可用的片段",
        "hl": "bad"
      },
      {
        "n": 26,
        "t": "            return new Answer(\"\", true, \"REFUSED_NO_EVIDENCE\",",
        "c": "给出证据拒答码"
      },
      {
        "n": 27,
        "t": "                    \"当前可检索范围内没有该问题的原文证据。\", List.of());",
        "c": "提示无法在可见范围找到依据"
      },
      {
        "n": 28,
        "t": "        }",
        "c": "结束证据判断"
      },
      {
        "n": 29,
        "t": "        // 本 Demo 每个片段很短，完整引用可以保留分号或第二句后的条件。",
        "c": "短片段保留完整条件"
      },
      {
        "n": 30,
        "t": "        StringBuilder sb = new StringBuilder(\"根据检索到的原文片段：\\n\");",
        "c": "开始组织答案"
      },
      {
        "n": 31,
        "t": "        List<Chunk> cited = new ArrayList<>();",
        "c": "建立与引用编号对应的片段表"
      },
      {
        "n": 32,
        "t": "        int i = 1;",
        "c": "引用从一开始"
      },
      {
        "n": 33,
        "t": "        for (Reranker.Ranked hit : retrieval.hits()) {",
        "c": "按精排顺序逐个处理片段"
      },
      {
        "n": 34,
        "t": "            Chunk c = hit.chunk();",
        "c": "取得待引用的原文片段"
      },
      {
        "n": 35,
        "t": "            cited.add(c);",
        "c": "记录对应的引用来源"
      },
      {
        "n": 36,
        "t": "            sb.append(\"[\").append(i).append(\"] \").append(c.text()).append(\"\\n\");",
        "c": "用编号加上完整原文",
        "hl": "ok"
      },
      {
        "n": 37,
        "t": "            i++;",
        "c": "下一个引用编号递增"
      },
      {
        "n": 38,
        "t": "        }",
        "c": "结束片段遍历"
      },
      {
        "n": 39,
        "t": "        sb.append(\"以上结论均来自上述原文片段，未检索到的内容不做推测；如需引用请保留 [n] 编号。\");",
        "c": "提示答案依据来自可见片段"
      },
      {
        "n": 40,
        "t": "        return new Answer(sb.toString(), false, \"OK\", \"\", cited);",
        "c": "返回正文与引用"
      }
    ]
  }
};
