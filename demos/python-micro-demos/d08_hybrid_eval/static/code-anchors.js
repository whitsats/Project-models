/* 由 tools/gen_code_anchors.py 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "tokenize": {
    "title": "① 中文分词与切分",
    "file": "app.py · L117–L130",
    "note": "中文检索第一步是切词：没有空格，就按「二元字组」切。切得太粗会漏召回，切得太细会引入噪声——这一步决定了后面 BM25 和向量能不能对上。",
    "lines": [
      {
        "n": 117,
        "t": "    for ch in text.lower():",
        "c": "逐字符扫描：中文、英文、标点分开处理",
        "hl": "ok"
      },
      {
        "n": 118,
        "t": "        if \"\\u4e00\" <= ch <= \"\\u9fff\":",
        "c": "落在 CJK 统一表意文字区间，判为中文"
      },
      {
        "n": 119,
        "t": "            flush_ascii()",
        "c": "进入中文前先把英文缓冲冲掉"
      },
      {
        "n": 120,
        "t": "            cjk.append(ch)",
        "c": "收集中文字符，遇到边界再统一切二元组"
      },
      {
        "n": 121,
        "t": "        elif ch.isalnum():",
        "c": "elif：英文或数字，先攒进缓冲"
      },
      {
        "n": 122,
        "t": "            ascii_buf += ch",
        "c": "英文/数字先攒成一个词"
      },
      {
        "n": 123,
        "t": "        else:",
        "c": "其他字符（标点、空格）就是天然边界"
      },
      {
        "n": 124,
        "t": "            flush_ascii()",
        "c": "边界到了：先冲英文",
        "hl": "ok"
      },
      {
        "n": 125,
        "t": "            flush_cjk()",
        "c": "再冲中文二元组"
      },
      {
        "n": 126,
        "t": "    flush_ascii()",
        "c": "文本结束，冲掉剩余英文"
      },
      {
        "n": 127,
        "t": "    flush_cjk()",
        "c": "冲掉剩余中文"
      },
      {
        "n": 128,
        "t": "    # 去重但保留首次出现的顺序：同一个词不重复计分",
        "c": "去重但保留首次出现顺序：同一个词不重复计分"
      },
      {
        "n": 129,
        "t": "    seen: set[str] = set()",
        "c": "seen 集合 + set.add 返回 None 的短路技巧"
      },
      {
        "n": 130,
        "t": "    return [t for t in out if not (t in seen or seen.add(t))]",
        "c": "同一查询里重复的词只算一次"
      }
    ]
  },
  "bm25": {
    "title": "② BM25 关键词打分",
    "file": "app.py · L151–L167",
    "note": "BM25 = IDF × 饱和 TF × 长度归一。它只认字面，所以「差旅」能命中、「出差」不一定；这正是需要向量召回互补的原因。",
    "lines": [
      {
        "n": 151,
        "t": "    scored: list[tuple[str, float]] = []",
        "c": "候选结果从空列表开始"
      },
      {
        "n": 152,
        "t": "    for doc in DOCS:",
        "c": "逐篇文档打分"
      },
      {
        "n": 153,
        "t": "        tokens = DOC_TOKENS[doc[\"id\"]]",
        "c": "取这篇文档的 token 列表"
      },
      {
        "n": 154,
        "t": "        tf = Counter(tokens)",
        "c": "统计词频"
      },
      {
        "n": 155,
        "t": "        score = 0.0",
        "c": "单篇得分从 0 开始"
      },
      {
        "n": 156,
        "t": "        for q in query_tokens:",
        "c": "只对查询里的词累加"
      },
      {
        "n": 157,
        "t": "            f = tf.get(q, 0)",
        "c": "这个词在本篇出现几次"
      },
      {
        "n": 158,
        "t": "            if f == 0:",
        "c": "没出现就跳过"
      },
      {
        "n": 159,
        "t": "                continue",
        "c": "跳过"
      },
      {
        "n": 160,
        "t": "            # IDF：越少见的词权重越高",
        "c": "IDF：越少见的词权重越高",
        "hl": "ok"
      },
      {
        "n": 161,
        "t": "            idf = math.log(1 + (n_docs - df[q] + 0.5) / (df[q] + 0.5))",
        "c": "对数压缩，避免生僻词一家独大"
      },
      {
        "n": 162,
        "t": "            # TF 饱和 + 长度归一：词频不是线性加分",
        "c": "TF 饱和 + 长度归一：词频不是线性加分",
        "hl": "ok"
      },
      {
        "n": 163,
        "t": "            score += idf * (f * (K1 + 1)) / (f + K1 * (1 - B + B * len(tokens) / avg_len))",
        "c": "得分 = IDF × 饱和 TF，命中多个词就累加"
      },
      {
        "n": 164,
        "t": "        if score > 0:",
        "c": "只保留有命中的文档"
      },
      {
        "n": 165,
        "t": "            scored.append((doc[\"id\"], score))",
        "c": "入榜"
      },
      {
        "n": 166,
        "t": "    scored.sort(key=lambda x: x[1], reverse=True)",
        "c": "按分数倒序"
      },
      {
        "n": 167,
        "t": "    return scored",
        "c": "返回排名（名次从 1 开始，供 RRF 使用）"
      }
    ]
  },
  "vector": {
    "title": "③ 向量召回与阈值",
    "file": "app.py · L199–L207",
    "note": "向量召回先看「意思像不像」。Demo 用哈希词袋做离线替身，保留余弦相似度的核心行为；阈值是必需的下限，否则任何片段都能被当成证据。",
    "lines": [
      {
        "n": 199,
        "t": "    qv = embed(query_tokens)",
        "c": "问题也编成同维度向量：同一套坐标系才能比相似度"
      },
      {
        "n": 200,
        "t": "    scored: list[tuple[str, float]] = []",
        "c": "收集候选"
      },
      {
        "n": 201,
        "t": "    for doc_id, dv in DOC_VECTORS.items():",
        "c": "遍历所有文档向量（真实项目走向量库 ANN 检索）"
      },
      {
        "n": 202,
        "t": "        score = cosine(qv, dv)",
        "c": "余弦相似度：只看方向不看长度",
        "hl": "ok"
      },
      {
        "n": 203,
        "t": "        # 低于阈值视为噪声：检索必须有下限，否则任何片段都能当证据",
        "c": "低于阈值视为噪声，不算证据",
        "hl": "ok"
      },
      {
        "n": 204,
        "t": "        if score >= MIN_VECTOR_SCORE:",
        "c": "过线才入榜"
      },
      {
        "n": 205,
        "t": "            scored.append((doc_id, score))",
        "c": "入榜并保留原始分"
      },
      {
        "n": 206,
        "t": "    scored.sort(key=lambda x: x[1], reverse=True)",
        "c": "按相似度倒序"
      },
      {
        "n": 207,
        "t": "    return scored",
        "c": "返回排名（供 RRF 使用）"
      }
    ]
  },
  "rrf": {
    "title": "④ RRF 融合",
    "file": "app.py · L218–L223",
    "note": "两路召回的分数量纲不同，不能直接相加。RRF 只认名次：1/(60+rank)，两路都靠前的文档自然浮上来。",
    "lines": [
      {
        "n": 218,
        "t": "    fused: dict[str, float] = {}",
        "c": "融合分表：docId → 分数"
      },
      {
        "n": 219,
        "t": "    for ranked in ranked_lists:",
        "c": "每一路召回各投一票"
      },
      {
        "n": 220,
        "t": "        for rank, (doc_id, _score) in enumerate(ranked, start=1):",
        "c": "enumerate 从 1 开始，名次就是 rank"
      },
      {
        "n": 221,
        "t": "            # 只认名次：1 / (60 + rank)，不同路的分数不可比",
        "c": "只认名次：1 / (60 + rank)",
        "hl": "ok"
      },
      {
        "n": 222,
        "t": "            fused[doc_id] = fused.get(doc_id, 0.0) + 1.0 / (k + rank)",
        "c": "累加：两路都靠前就更高"
      },
      {
        "n": 223,
        "t": "    return sorted(fused.items(), key=lambda x: x[1], reverse=True)",
        "c": "按融合分倒序返回"
      }
    ]
  },
  "eval": {
    "title": "⑤ Recall@5 / 引用率 / 拒答率",
    "file": "app.py · L306–L322",
    "note": "评测不是「感觉答得不错」：Recall@5 看检索有没有把正确文档捞进前五，引用率看回答有没有真的引用它，拒答率看无答案问题有没有被挡住。",
    "lines": [
      {
        "n": 306,
        "t": "            if q[\"gold\"]:",
        "c": "可回答问题：进入召回统计"
      },
      {
        "n": 307,
        "t": "                # 可回答问题：只要正确文档在 Top-5 里，就算这次召回成功",
        "c": "只要正确文档在 Top-5 里，这次召回就算成功",
        "hl": "ok"
      },
      {
        "n": 308,
        "t": "                answerable += 1",
        "c": "可回答问题计数"
      },
      {
        "n": 309,
        "t": "                hit = bool(set(q[\"gold\"]) & set(ids))",
        "c": "命中判定：gold 与返回 docId 有交集"
      },
      {
        "n": 310,
        "t": "                recall_hits += 1 if hit else 0",
        "c": "命中累加"
      },
      {
        "n": 311,
        "t": "                if mode == \"hybrid\":",
        "c": "只对混合模式统计引用率（它才生成回答）"
      },
      {
        "n": 312,
        "t": "                    # 引用率：回答里真的引用了正确文档，而不只是“检索到了”",
        "c": "引用率：回答里真的引用了正确文档",
        "hl": "ok"
      },
      {
        "n": 313,
        "t": "                    ans = build_answer(q[\"query\"], rows)",
        "c": "build_answer：生成带 [n] 引用的回答"
      },
      {
        "n": 314,
        "t": "                    if not ans[\"refused\"]:",
        "c": "真正生成了回答"
      },
      {
        "n": 315,
        "t": "                        answered += 1",
        "c": "失败/正常都要能解释，所以统计 answered"
      },
      {
        "n": 316,
        "t": "                        cited = {c[\"docId\"] for c in ans[\"citations\"]}",
        "c": "引用集合"
      },
      {
        "n": 317,
        "t": "                        citation_hits += 1 if set(q[\"gold\"]) & cited else 0",
        "c": "引用了正确文档才算引用成功"
      },
      {
        "n": 318,
        "t": "            else:",
        "c": "无答案问题：必须拒答",
        "hl": "ok"
      },
      {
        "n": 319,
        "t": "                # 无答案问题：系统必须拒答，拒答率越高说明防幻觉越好",
        "c": "拒答率越高说明防幻觉越好"
      },
      {
        "n": 320,
        "t": "                unanswerable += 1",
        "c": "无答案问题计数"
      },
      {
        "n": 321,
        "t": "                if is_refused(rows):",
        "c": "未召回或 Top-3 查询词覆盖率低于阈值，判定为拒答成功"
      },
      {
        "n": 322,
        "t": "                    refused_unanswerable += 1",
        "c": "拒答累加"
      }
    ]
  }
};
