/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "penetration": {
    "title": "① 缓存穿透",
    "file": "service/CacheDemoService.java · L39–L69",
    "note": "穿透 = 查一个数据库里也不存在的 key，缓存永远不命中，每个请求都打到库。兜底是「空值也缓存」：查不到就把 null 占位写进缓存（TTL 要短），后续同 key 直接命中缓存。",
    "lines": [
      {
        "n": 39,
        "t": "    /** 缓存穿透：查一个数据库里也不存在的 id，不缓存空值 → 每个请求都回源 */",
        "c": "方法说明：穿透 = 查一个「数据库里也没有」的 key，缓存永远不命中"
      },
      {
        "n": 40,
        "t": "    public Map<String, Object> penetration(long id, int times, String mode) {",
        "c": "入口：商品 id、请求次数、策略（是否缓存空值）"
      },
      {
        "n": 41,
        "t": "        boolean nullCache = \"null-cache\".equals(mode);",
        "c": "策略开关：true = 查不到也写空值占位"
      },
      {
        "n": 42,
        "t": "        String key = \"demo:product:\" + id;",
        "c": "缓存 key 按商品 id 拼"
      },
      {
        "n": 43,
        "t": "        cache.delete(key);",
        "c": "先清掉这个 key，保证每次演示从「未命中」开始"
      },
      {
        "n": 44,
        "t": "        int dbHits = 0;",
        "c": "回源 DB 次数（本演示的核心指标）"
      },
      {
        "n": 45,
        "t": "        int cacheHits = 0;",
        "c": "缓存命中次数"
      },
      {
        "n": 46,
        "t": "        for (int i = 0; i < times; i++) {",
        "c": "模拟连续 times 次请求"
      },
      {
        "n": 47,
        "t": "            String cached = cache.get(key);",
        "c": "第一步永远是读缓存"
      },
      {
        "n": 48,
        "t": "            if (cached != null) {",
        "c": "缓存有值（包括空值占位）就是命中"
      },
      {
        "n": 49,
        "t": "                cacheHits++;          // 命中缓存（包括命中「空值占位」）",
        "c": "命中直接返回，不碰数据库"
      },
      {
        "n": 50,
        "t": "                continue;",
        "c": "continue 进入下一次请求"
      },
      {
        "n": 51,
        "t": "            }",
        "c": "未命中分支结束"
      },
      {
        "n": 52,
        "t": "            ProductService.Product product = products.findById(id);",
        "c": "只有未命中才查库——这句就是穿透问题的根"
      },
      {
        "n": 53,
        "t": "            dbHits++;                 // 未命中才查库",
        "c": "回源计数 +1"
      },
      {
        "n": 54,
        "t": "            if (product == null) {",
        "c": "数据库也没有这条数据",
        "hl": "bad"
      },
      {
        "n": 55,
        "t": "                if (nullCache) {",
        "c": "如果开了空值缓存策略"
      },
      {
        "n": 56,
        "t": "                    // 关键：查不到也要占位，且 TTL 要短（业务数据补录后能尽快恢复）",
        "c": "空值占位的 TTL 要短：业务补录后能尽快恢复可见"
      },
      {
        "n": 57,
        "t": "                    cache.set(key, CacheStore.NULL_VALUE, 30_000);",
        "c": "关键一行：把「查过、确实没有」也缓存下来",
        "hl": "ok"
      },
      {
        "n": 58,
        "t": "                }",
        "c": "分支收口"
      },
      {
        "n": 59,
        "t": "            } else {",
        "c": "数据库里有数据的分支"
      },
      {
        "n": 60,
        "t": "                cache.set(key, String.valueOf(product.price()), 300_000);",
        "c": "正常回填缓存，TTL 可以长一些",
        "hl": "ok"
      },
      {
        "n": 61,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 62,
        "t": "        }",
        "c": "循环结束"
      },
      {
        "n": 63,
        "t": "        Map<String, Object> body = base(mode, times);",
        "c": "组装返回体"
      },
      {
        "n": 64,
        "t": "        body.put(\"id\", id);",
        "c": "商品 id"
      },
      {
        "n": 65,
        "t": "        body.put(\"dbHits\", dbHits);",
        "c": "回源次数：naive 模式等于请求次数"
      },
      {
        "n": 66,
        "t": "        body.put(\"cacheHits\", cacheHits);",
        "c": "命中次数：null-cache 模式等于请求次数 - 1"
      },
      {
        "n": 67,
        "t": "        body.put(\"exists\", products.findById(id) != null);",
        "c": "额外确认这个 id 在库里确实不存在"
      },
      {
        "n": 68,
        "t": "        return body;",
        "c": "返回给页面"
      },
      {
        "n": 69,
        "t": "    }",
        "c": "同样 100 次请求，回源从 100 次降到 1 次"
      }
    ]
  },
  "breakdown": {
    "title": "② 缓存击穿",
    "file": "service/CacheDemoService.java · L92–L122",
    "note": "击穿 = 单个热点 key 过期瞬间，所有请求同时回源。兜底是「只放一个人去重建」：用 SETNX 抢重建锁，抢到的查库回填并在 finally 释放锁；没抢到的短暂等待后读缓存，绝不一起压库，也不误删别人的锁。",
    "lines": [
      {
        "n": 92,
        "t": "                    String cached = cache.get(HOT_KEY);",
        "c": "先读缓存：正常情况 99% 的请求走这里就返回了"
      },
      {
        "n": 93,
        "t": "                    if (cached != null) {",
        "c": "缓存有值"
      },
      {
        "n": 94,
        "t": "                        cacheHits.incrementAndGet();",
        "c": "命中计数 +1"
      },
      {
        "n": 95,
        "t": "                        return;",
        "c": "直接返回，不查库"
      },
      {
        "n": 96,
        "t": "                    }",
        "c": "分支收口"
      },
      {
        "n": 97,
        "t": "                    boolean locked = false;",
        "c": "记录当前线程是否真的抢到了重建锁（防止兜底线程误删别人的锁）"
      },
      {
        "n": 98,
        "t": "                    if (mutex) {",
        "c": "开启互斥锁模式"
      },
      {
        "n": 99,
        "t": "                        locked = cache.setIfAbsent(\"demo:lock:product:1\", \"1\", 3_000);",
        "c": "SETNX 抢重建锁（带 3 秒超时，防持锁线程崩溃死锁）",
        "hl": "ok"
      },
      {
        "n": 100,
        "t": "                        if (!locked) {",
        "c": "没抢到锁：等待赢家回填，绝不一起压库"
      },
      {
        "n": 101,
        "t": "                            // 没抢到重建权：短暂等待赢家回填，期间不断读缓存（绝不一起压库）",
        "c": "等待注释"
      },
      {
        "n": 102,
        "t": "                            for (int w = 0; w < 60; w++) {",
        "c": "最多等 60 × 10ms = 600ms"
      },
      {
        "n": 103,
        "t": "                                sleep(10);",
        "c": "每 10ms 轮询一次"
      },
      {
        "n": 104,
        "t": "                                if (cache.get(HOT_KEY) != null) {",
        "c": "赢家已经把缓存回填好了"
      },
      {
        "n": 105,
        "t": "                                    cacheHits.incrementAndGet();",
        "c": "命中计数 +1"
      },
      {
        "n": 106,
        "t": "                                    return;",
        "c": "直接返回"
      },
      {
        "n": 107,
        "t": "                                }",
        "c": "命中分支收口"
      },
      {
        "n": 108,
        "t": "                            }",
        "c": "等待循环结束"
      },
      {
        "n": 109,
        "t": "                            fallbacks.incrementAndGet();   // 兜底：等到超时仍为空才自己查（绝不误删别人的锁）",
        "c": "兜底：等到超时仍为空才自己回源，并单独计数（locked 为 false 不会误删锁）"
      },
      {
        "n": 110,
        "t": "                        }",
        "c": "未抢锁分支收口"
      },
      {
        "n": 111,
        "t": "                    }",
        "c": "mutex 分支收口"
      },
      {
        "n": 112,
        "t": "                    try {",
        "c": "try/finally 保护：保证无论查库成败，持锁者都会释放锁",
        "hl": "ok"
      },
      {
        "n": 113,
        "t": "                        dbHits.incrementAndGet();",
        "c": "只有抢到重建权（或无锁模式）的线程才走到这里"
      },
      {
        "n": 114,
        "t": "                        ProductService.Product product = products.findByIdSlow(1);",
        "c": "模拟慢查询回源"
      },
      {
        "n": 115,
        "t": "                        if (product != null) {",
        "c": "判空保护：避免外接未初始化库时出现空指针"
      },
      {
        "n": 116,
        "t": "                            cache.set(HOT_KEY, String.valueOf(product.price()), 300_000);",
        "c": "回填缓存，后续请求重新命中"
      },
      {
        "n": 117,
        "t": "                        }",
        "c": "判空收口"
      },
      {
        "n": 118,
        "t": "                    } finally {",
        "c": "finally 块：异常也不漏释锁"
      },
      {
        "n": 119,
        "t": "                        if (locked) {",
        "c": "仅锁持有者才执行删锁，防止超时兜底线程误删别人的锁"
      },
      {
        "n": 120,
        "t": "                            cache.delete(\"demo:lock:product:1\");   // 仅由锁持有者在 finally 释放",
        "c": "释放重建锁",
        "hl": "ok"
      },
      {
        "n": 121,
        "t": "                        }",
        "c": "判断收口"
      },
      {
        "n": 122,
        "t": "                    }",
        "c": "100 个线程里只有 1 个真的查了库，且锁在 finally 安全释放"
      }
    ]
  },
  "avalanche": {
    "title": "③ 缓存雪崩",
    "file": "service/CacheDemoService.java · L150–L171",
    "note": "雪崩 = 大批 key 同一秒过期（或 Redis 整体挂掉），回源流量瞬间打满数据库。兜底是给 TTL 加随机抖动，把「同一秒一起过期」摊平成一条斜线。",
    "lines": [
      {
        "n": 150,
        "t": "    /** 缓存雪崩：大批 key 同一秒过期 → 回源流量在这一秒叠成尖峰；TTL 加抖动把尖峰摊平 */",
        "c": "方法说明：雪崩 = 大批 key 同一时刻过期"
      },
      {
        "n": 151,
        "t": "    public Map<String, Object> avalanche(int keys, String mode) {",
        "c": "入口：key 数量 + 策略"
      },
      {
        "n": 152,
        "t": "        int n = clamp(keys, 10, 5_000);",
        "c": "数量上限保护"
      },
      {
        "n": 153,
        "t": "        boolean jitter = \"jitter\".equals(mode);",
        "c": "是否启用抖动"
      },
      {
        "n": 154,
        "t": "        cache.clearProductCache();",
        "c": "清掉本 Demo 的商品缓存"
      },
      {
        "n": 155,
        "t": "        int windowSeconds = 60;",
        "c": "观察窗口 60 秒"
      },
      {
        "n": 156,
        "t": "        int[] buckets = new int[windowSeconds];",
        "c": "按秒分桶，统计「第几秒有多少 key 过期」"
      },
      {
        "n": 157,
        "t": "        for (int i = 0; i < n; i++) {",
        "c": "创建 n 个 key"
      },
      {
        "n": 158,
        "t": "            int offset = jitter ? ThreadLocalRandom.current().nextInt(windowSeconds) : 0;",
        "c": "抖动：TTL 随机摊到 60 秒；固定：全部落在同一秒",
        "hl": "ok"
      },
      {
        "n": 159,
        "t": "            buckets[offset]++;",
        "c": "对应秒的过期计数 +1"
      },
      {
        "n": 160,
        "t": "            long ttl = (10 + offset) * 1_000L;   // 基线 10 秒 + 随机抖动",
        "c": "TTL = 基线 10 秒 + 随机偏移"
      },
      {
        "n": 161,
        "t": "            cache.set(\"demo:product:\" + (1000 + i), \"{}\", ttl);",
        "c": "真的写进缓存（TTL 就是刚算出的值）"
      },
      {
        "n": 162,
        "t": "        }",
        "c": "循环结束"
      },
      {
        "n": 163,
        "t": "        int peak = Arrays.stream(buckets).max().orElse(0);",
        "c": "峰值 = 同一秒过期最多的数量，就是瞬时回源压力",
        "hl": "ok"
      },
      {
        "n": 164,
        "t": "        Map<String, Object> body = base(mode, n);",
        "c": "返回体"
      },
      {
        "n": 165,
        "t": "        body.put(\"keys\", n);",
        "c": "key 总数"
      },
      {
        "n": 166,
        "t": "        body.put(\"windowSeconds\", windowSeconds);",
        "c": "观察窗口"
      },
      {
        "n": 167,
        "t": "        body.put(\"peakPerSecond\", peak);",
        "c": "每秒过期峰值"
      },
      {
        "n": 168,
        "t": "        body.put(\"avgPerSecond\", Math.round((float) n / windowSeconds));",
        "c": "平均每秒过期数量"
      },
      {
        "n": 169,
        "t": "        body.put(\"savedPercent\", Math.round(100.0 * (n - peak) / n));",
        "c": "抖动把峰值削掉多少"
      },
      {
        "n": 170,
        "t": "        return body;",
        "c": "返回给页面"
      },
      {
        "n": 171,
        "t": "    }",
        "c": "同一批 key：固定 TTL 峰值 = n，抖动后峰值 ≈ n/60"
      }
    ]
  },
  "write": {
    "title": "④ 双写一致性（先删反例）",
    "file": "service/CacheDemoService.java · L186–L209",
    "note": "先删缓存再更新库，脏读窗口极大：删完缓存到库更新完成之间，任何读请求都会把旧值回填进缓存，且永久脏。先更新库再删缓存窗口小得多；再配一次延迟双删，把「读请求回填旧值」的窗口也补上。",
    "lines": [
      {
        "n": 186,
        "t": "            case \"delete-first\" -> {",
        "c": "反例：先删缓存，再更新库"
      },
      {
        "n": 187,
        "t": "                cache.delete(HOT_KEY);",
        "c": "T1 先删缓存：此刻缓存为空"
      },
      {
        "n": 188,
        "t": "                step(steps, \"T1 写线程\", \"先删除缓存\", products.price(id), cache.get(HOT_KEY), \"缓存暂时为空，窗口打开\");",
        "c": "记录快照：库还是旧价 100，缓存为空"
      },
      {
        "n": 189,
        "t": "                if (racy) {",
        "c": "如果有并发读插进窗口"
      },
      {
        "n": 190,
        "t": "                    step(steps, \"T2 读线程\", \"缓存未命中 → 读库（读到旧价 100）\", products.price(id), null, \"读线程拿到了旧值，还没回填\");",
        "c": "T2 读库，读到旧价 100（还没回填）"
      },
      {
        "n": 191,
        "t": "                    products.updatePrice(id, newPrice);",
        "c": "T1 更新库为 200"
      },
      {
        "n": 192,
        "t": "                    step(steps, \"T1 写线程\", \"再更新数据库为 200\", products.price(id), null, \"库已是新值，缓存仍为空\");",
        "c": "记录：库已新，缓存仍空"
      },
      {
        "n": 193,
        "t": "                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);",
        "c": "T2 把刚才读到的旧值 100 写入缓存",
        "hl": "bad"
      },
      {
        "n": 194,
        "t": "                    step(steps, \"T2 读线程\", \"把旧值回填进缓存\", products.price(id), cache.get(HOT_KEY), \"脏数据落进缓存，且不会自愈\");",
        "c": "记录：缓存 100、库 200 —— 脏数据已落缓存",
        "hl": "bad"
      },
      {
        "n": 195,
        "t": "                    stale = true;",
        "c": "标记为脏"
      },
      {
        "n": 196,
        "t": "                    windowNote = \"窗口 = 删缓存 → 库更新完成；期间任何一次读都可能把旧值永久写回缓存\";",
        "c": "窗口说明：删缓存 → 库更新完成，这期间任何读都会永久写脏"
      },
      {
        "n": 197,
        "t": "                } else {",
        "c": "没有并发读的分支"
      },
      {
        "n": 198,
        "t": "                    products.updatePrice(id, newPrice);",
        "c": "更新库为 200"
      },
      {
        "n": 199,
        "t": "                    step(steps, \"T1 写线程\", \"更新数据库为 200\", products.price(id), null, \"先删后写，但没有并发读插进来\");",
        "c": "记录"
      },
      {
        "n": 200,
        "t": "                    Long loaded = null;",
        "c": "（无并发时）缓存空着，下一次读会回源"
      },
      {
        "n": 201,
        "t": "                    if (cache.get(HOT_KEY) == null) {",
        "c": "缓存仍未命中"
      },
      {
        "n": 202,
        "t": "                        loaded = Long.valueOf(products.price(id));",
        "c": "读库拿到新值"
      },
      {
        "n": 203,
        "t": "                        cache.set(HOT_KEY, String.valueOf(loaded), 300_000);",
        "c": "回填新值"
      },
      {
        "n": 204,
        "t": "                    }",
        "c": "分支收口"
      },
      {
        "n": 205,
        "t": "                    step(steps, \"T2 读线程\", \"下一次读回源并回填新值\", products.price(id), cache.get(HOT_KEY), \"没有并发时结果正确——问题只在并发窗口里\");",
        "c": "记录：这次结果正确"
      },
      {
        "n": 206,
        "t": "                    stale = false;",
        "c": "干净"
      },
      {
        "n": 207,
        "t": "                    windowNote = \"无并发读时先删缓存也能正确；一旦有读插进窗口就会永久脏\";",
        "c": "说明：问题只在并发窗口里"
      },
      {
        "n": 208,
        "t": "                }",
        "c": "分支收口"
      },
      {
        "n": 209,
        "t": "            }",
        "c": "策略分支结束"
      }
    ]
  },
  "write2": {
    "title": "⑤ 双写一致性（推荐做法）",
    "file": "service/CacheDemoService.java · L212–L251",
    "note": "工程默认答案：先更新库、再删缓存，脏窗口小得多（读请求必须恰好在写前读库、又在删缓存后回填）；再加一次延迟双删，把这个小窗口也补上。脏数据靠 TTL 与二次删除自愈，不存在「永久脏」。",
    "lines": [
      {
        "n": 212,
        "t": "            case \"update-first\" -> {",
        "c": "推荐做法：先更新库，再删缓存"
      },
      {
        "n": 213,
        "t": "                products.updatePrice(id, newPrice);",
        "c": "T1 更新库为 200（提交）"
      },
      {
        "n": 214,
        "t": "                step(steps, \"T1 写线程\", \"先更新数据库为 200\", products.price(id), cache.get(HOT_KEY), \"库里已是新值，缓存还是旧值 100\");",
        "c": "记录快照：库 200，缓存仍是旧值 100"
      },
      {
        "n": 215,
        "t": "                if (racy) {",
        "c": "如果有并发读插进窗口",
        "hl": "bad"
      },
      {
        "n": 216,
        "t": "                    step(steps, \"T2 读线程\", \"缓存过期 → 读库（在更新前读到 100）\", oldPrice, null, \"读线程读完库还没回填\");",
        "c": "T2 在更新前读到旧价 100（还没回填）"
      },
      {
        "n": 217,
        "t": "                    cache.delete(HOT_KEY);",
        "c": "T1 提交后删缓存"
      },
      {
        "n": 218,
        "t": "                    step(steps, \"T1 写线程\", \"提交后删除缓存\", products.price(id), null, \"缓存被清空\");",
        "c": "记录：缓存已清空"
      },
      {
        "n": 219,
        "t": "                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);",
        "c": "T2 把更早读到的 100 回填"
      },
      {
        "n": 220,
        "t": "                    step(steps, \"T2 读线程\", \"把更早读到的旧值回填\", products.price(id), cache.get(HOT_KEY), \"仍有一个很小的脏窗口，靠 TTL 兜底\");",
        "c": "记录：缓存 100、库 200 —— 仍然脏"
      },
      {
        "n": 221,
        "t": "                    stale = true;",
        "c": "标记为脏"
      },
      {
        "n": 222,
        "t": "                    windowNote = \"窗口 = 读请求读库 → 写请求删缓存 → 读请求回填；概率比「先删缓存」小得多\";",
        "c": "窗口 = 读库 → 删缓存 → 回填；概率很小，靠 TTL 兜底"
      },
      {
        "n": 223,
        "t": "                } else {",
        "c": "没有并发读的分支"
      },
      {
        "n": 224,
        "t": "                    cache.delete(HOT_KEY);",
        "c": "T1 提交后删缓存"
      },
      {
        "n": 225,
        "t": "                    step(steps, \"T1 写线程\", \"提交后删除缓存\", products.price(id), null, \"推荐顺序：先更新库，再删缓存\");",
        "c": "记录：缓存已清空"
      },
      {
        "n": 226,
        "t": "                    cache.set(HOT_KEY, String.valueOf(products.price(id)), 300_000);",
        "c": "下一次读回源并回填新值"
      },
      {
        "n": 227,
        "t": "                    step(steps, \"T2 读线程\", \"下一次读回源并回填新值\", products.price(id), cache.get(HOT_KEY), \"缓存与库一致\");",
        "c": "记录：缓存与库一致"
      },
      {
        "n": 228,
        "t": "                    stale = false;",
        "c": "不再脏"
      },
      {
        "n": 229,
        "t": "                    windowNote = \"这是工程默认答案：先更新库再删缓存，脏窗口最小\";",
        "c": "这是工程默认答案：脏窗口最小"
      },
      {
        "n": 230,
        "t": "                }",
        "c": "分支收口"
      },
      {
        "n": 231,
        "t": "            }",
        "c": "update-first 分支收口"
      },
      {
        "n": 232,
        "t": "            case \"double-delete\" -> {",
        "c": "第三种策略：更新库 → 删缓存 → 延迟再删"
      },
      {
        "n": 233,
        "t": "                products.updatePrice(id, newPrice);",
        "c": "T1 更新库为 200"
      },
      {
        "n": 234,
        "t": "                cache.delete(HOT_KEY);",
        "c": "第一次删除缓存"
      },
      {
        "n": 235,
        "t": "                step(steps, \"T1 写线程\", \"更新库 200 后删除缓存\", products.price(id), null, \"第一次删除\");",
        "c": "记录第一次删除"
      },
      {
        "n": 236,
        "t": "                if (racy) {",
        "c": "仅在勾选「模拟并发读」时插入并发读回填旧值"
      },
      {
        "n": 237,
        "t": "                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);",
        "c": "模拟并发读把旧值 100 回填"
      },
      {
        "n": 238,
        "t": "                    step(steps, \"T2 读线程\", \"并发读把旧值 100 回填\", products.price(id), cache.get(HOT_KEY), \"此时确实脏了\");",
        "c": "记录：此时确实脏了"
      },
      {
        "n": 239,
        "t": "                }",
        "c": "并发读分支收口"
      },
      {
        "n": 240,
        "t": "                sleep(200);",
        "c": "延迟 200ms（真实项目通常 200ms~1s）",
        "hl": "ok"
      },
      {
        "n": 241,
        "t": "                cache.delete(HOT_KEY);",
        "c": "第二次删缓存",
        "hl": "ok"
      },
      {
        "n": 242,
        "t": "                step(steps, \"T1 写线程\", \"延迟 200ms 再删一次\", products.price(id), null,",
        "c": "记录第二次删除"
      },
      {
        "n": 243,
        "t": "                        racy ? \"第二次删除把脏值清掉\" : \"无并发读时二次删除幂等兜底\");",
        "c": "区分有无并发读时的说明文案"
      },
      {
        "n": 244,
        "t": "                cache.set(HOT_KEY, String.valueOf(products.price(id)), 300_000);",
        "c": "后续读回源拿到新值"
      },
      {
        "n": 245,
        "t": "                step(steps, \"T2 读线程\", \"后续读回源拿到新值\", products.price(id), cache.get(HOT_KEY),",
        "c": "记录自愈结果"
      },
      {
        "n": 246,
        "t": "                        racy ? \"脏值最多存活一个延迟窗口\" : \"缓存与库保持一致\");",
        "c": "区分有无并发读时的说明文案"
      },
      {
        "n": 247,
        "t": "                stale = false;",
        "c": "不再脏"
      },
      {
        "n": 248,
        "t": "                windowNote = racy",
        "c": "按是否并发读给出窗口结论"
      },
      {
        "n": 249,
        "t": "                        ? \"延迟双删：脏值只活一个延迟窗口（通常 200ms~1s），之后自愈\"",
        "c": "有并发读：脏值最多活一个延迟窗口"
      },
      {
        "n": 250,
        "t": "                        : \"无并发读插队，二次删除兜底后缓存与库一致\";",
        "c": "无并发读：二次删除兜底保持一致"
      },
      {
        "n": 251,
        "t": "            }",
        "c": "策略分支结束"
      }
    ]
  },
  "cache": {
    "title": "⑥ 缓存访问骨架",
    "file": "service/CacheStore.java · L43–L61",
    "note": "缓存读写全部收口在一个组件里：能连 Redis 就用 Redis，连不上就退回进程内模拟缓存并明确标注，绝不静默假装命中。调用方永远不需要知道底层是什么。",
    "lines": [
      {
        "n": 43,
        "t": "    /** 读缓存：Redis 优先，任何异常都退回本地模拟缓存，并明确记录「已降级」 */",
        "c": "方法说明：缓存读写必须收口在一个组件里"
      },
      {
        "n": 44,
        "t": "    public String get(String key) {",
        "c": "读缓存入口"
      },
      {
        "n": 45,
        "t": "        if (redisUp()) {",
        "c": "能连 Redis 就走真 Redis"
      },
      {
        "n": 46,
        "t": "            try {",
        "c": "try 保护：网络抖动不能把业务带崩"
      },
      {
        "n": 47,
        "t": "                return redis.opsForValue().get(key);",
        "c": "Redis 读到就返回（null 也如实返回未命中）",
        "hl": "ok"
      },
      {
        "n": 48,
        "t": "            } catch (Exception e) {",
        "c": "异常分支"
      },
      {
        "n": 49,
        "t": "                markDown(e);",
        "c": "标记降级，接下来走本地模拟缓存"
      },
      {
        "n": 50,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 51,
        "t": "        }",
        "c": "本地模拟缓存兜底"
      },
      {
        "n": 52,
        "t": "        Entry entry = local.get(key);",
        "c": "没有这个 key"
      },
      {
        "n": 53,
        "t": "        if (entry == null) {",
        "c": "未命中：与 Redis 返回 null 的语义一致"
      },
      {
        "n": 54,
        "t": "            return null;",
        "c": "分支收口"
      },
      {
        "n": 55,
        "t": "        }",
        "c": "过期判断：本地缓存要自己实现 TTL"
      },
      {
        "n": 56,
        "t": "        if (entry.expireAt() < System.currentTimeMillis()) {",
        "c": "过期就删掉"
      },
      {
        "n": 57,
        "t": "            local.remove(key);",
        "c": "过期 = 未命中，绝不能返回旧值"
      },
      {
        "n": 58,
        "t": "            return null;   // 过期 = 未命中，和 Redis 的语义保持一致",
        "c": "分支收口"
      },
      {
        "n": 59,
        "t": "        }",
        "c": "未过期：返回真实值"
      },
      {
        "n": 60,
        "t": "        return entry.value();",
        "c": "调用方不需要区分 Redis / 本地"
      },
      {
        "n": 61,
        "t": "    }",
        "c": "降级是显式的，不会静默把未命中当命中"
      }
    ]
  }
};
