package com.example.cache.service;

import com.example.cache.support.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 四个演示：穿透（空值缓存）、击穿（重建锁）、雪崩（TTL 抖动）、双写一致性（脏读窗口）。
 * 前三个是真并发执行；第四个按真实交错顺序逐步执行，便于投屏把每个瞬间摊开讲。
 */
@Service
public class CacheDemoService {

    private static final Logger log = LoggerFactory.getLogger(CacheDemoService.class);
    private static final String HOT_KEY = "demo:product:1";

    private final CacheStore cache;
    private final ProductService products;

    public CacheDemoService(CacheStore cache, ProductService products) {
        this.cache = cache;
        this.products = products;
    }

    // #anchor:penetration
    /** 缓存穿透：查一个数据库里也不存在的 id，不缓存空值 → 每个请求都回源 */
    public Map<String, Object> penetration(long id, int times, String mode) {
        boolean nullCache = "null-cache".equals(mode);
        String key = "demo:product:" + id;
        cache.delete(key);
        int dbHits = 0;
        int cacheHits = 0;
        for (int i = 0; i < times; i++) {
            String cached = cache.get(key);
            if (cached != null) {
                cacheHits++;          // 命中缓存（包括命中「空值占位」）
                continue;
            }
            ProductService.Product product = products.findById(id);
            dbHits++;                 // 未命中才查库
            if (product == null) {
                if (nullCache) {
                    // 关键：查不到也要占位，且 TTL 要短（业务数据补录后能尽快恢复）
                    cache.set(key, CacheStore.NULL_VALUE, 30_000);
                }
            } else {
                cache.set(key, String.valueOf(product.price()), 300_000);
            }
        }
        Map<String, Object> body = base(mode, times);
        body.put("id", id);
        body.put("dbHits", dbHits);
        body.put("cacheHits", cacheHits);
        body.put("exists", products.findById(id) != null);
        return body;
    }
    // #/anchor:penetration

    /** 缓存击穿：热点 key 过期瞬间，没有重建锁 → 100 个线程一起回源；有锁 → 只有 1 个 */
    public Map<String, Object> breakdown(int threads, String mode) {
        int n = clamp(threads, 1, 200);
        boolean mutex = "mutex".equals(mode);
        cache.delete(HOT_KEY);
        AtomicInteger dbHits = new AtomicInteger();
        AtomicInteger cacheHits = new AtomicInteger();
        AtomicInteger fallbacks = new AtomicInteger();
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch go = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(n);
        // 线程数必须等于任务数：否则拿不到线程的任务连 ready.countDown() 都执行不到，发令枪永远等不齐
        ExecutorService pool = Executors.newFixedThreadPool(n);
        long start = System.currentTimeMillis();
        for (int i = 0; i < n; i++) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    // #anchor:breakdown
                    String cached = cache.get(HOT_KEY);
                    if (cached != null) {
                        cacheHits.incrementAndGet();
                        return;
                    }
                    boolean locked = false;
                    if (mutex) {
                        locked = cache.setIfAbsent("demo:lock:product:1", "1", 3_000);
                        if (!locked) {
                            // 没抢到重建权：短暂等待赢家回填，期间不断读缓存（绝不一起压库）
                            for (int w = 0; w < 60; w++) {
                                sleep(10);
                                if (cache.get(HOT_KEY) != null) {
                                    cacheHits.incrementAndGet();
                                    return;
                                }
                            }
                            fallbacks.incrementAndGet();   // 兜底：等到超时仍为空才自己查（绝不误删别人的锁）
                        }
                    }
                    try {
                        dbHits.incrementAndGet();
                        ProductService.Product product = products.findByIdSlow(1);
                        if (product != null) {
                            cache.set(HOT_KEY, String.valueOf(product.price()), 300_000);
                        }
                    } finally {
                        if (locked) {
                            cache.delete("demo:lock:product:1");   // 仅由锁持有者在 finally 释放
                        }
                    }
                    // #/anchor:breakdown
                } catch (Exception e) {
                    log.warn("击穿演示线程异常：{}", e.getMessage());
                } finally {
                    done.countDown();
                }
            });
        }
        try {
            // 双保险：即使有任务意外没起来，也不能让整个请求永远挂住
            ready.await(10, TimeUnit.SECONDS);
            go.countDown();
            done.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        pool.shutdownNow();
        Map<String, Object> body = base(mode, n);
        body.put("threads", n);
        body.put("dbHits", dbHits.get());
        body.put("cacheHits", cacheHits.get());
        body.put("fallbacks", fallbacks.get());
        body.put("elapsedMs", System.currentTimeMillis() - start);
        return body;
    }

    // #anchor:avalanche
    /** 缓存雪崩：大批 key 同一秒过期 → 回源流量在这一秒叠成尖峰；TTL 加抖动把尖峰摊平 */
    public Map<String, Object> avalanche(int keys, String mode) {
        int n = clamp(keys, 10, 5_000);
        boolean jitter = "jitter".equals(mode);
        cache.clearProductCache();
        int windowSeconds = 60;
        int[] buckets = new int[windowSeconds];
        for (int i = 0; i < n; i++) {
            int offset = jitter ? ThreadLocalRandom.current().nextInt(windowSeconds) : 0;
            buckets[offset]++;
            long ttl = (10 + offset) * 1_000L;   // 基线 10 秒 + 随机抖动
            cache.set("demo:product:" + (1000 + i), "{}", ttl);
        }
        int peak = Arrays.stream(buckets).max().orElse(0);
        Map<String, Object> body = base(mode, n);
        body.put("keys", n);
        body.put("windowSeconds", windowSeconds);
        body.put("peakPerSecond", peak);
        body.put("avgPerSecond", Math.round((float) n / windowSeconds));
        body.put("savedPercent", Math.round(100.0 * (n - peak) / n));
        return body;
    }
    // #/anchor:avalanche

    /** 双写一致性：把「更新库」和「删缓存」的先后顺序，以及并发读回填的瞬间逐步摊开 */
    public Map<String, Object> writeConsistency(String strategy, boolean racy) {
        long id = 1;
        int oldPrice = 100;
        int newPrice = 200;
        products.updatePrice(id, oldPrice);
        cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);   // 预热：缓存里是旧价
        List<Map<String, Object>> steps = new ArrayList<>();
        boolean stale = false;
        String windowNote = "";
        switch (strategy) {
            // #anchor:write
            case "delete-first" -> {
                cache.delete(HOT_KEY);
                step(steps, "T1 写线程", "先删除缓存", products.price(id), cache.get(HOT_KEY), "缓存暂时为空，窗口打开");
                if (racy) {
                    step(steps, "T2 读线程", "缓存未命中 → 读库（读到旧价 100）", products.price(id), null, "读线程拿到了旧值，还没回填");
                    products.updatePrice(id, newPrice);
                    step(steps, "T1 写线程", "再更新数据库为 200", products.price(id), null, "库已是新值，缓存仍为空");
                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);
                    step(steps, "T2 读线程", "把旧值回填进缓存", products.price(id), cache.get(HOT_KEY), "脏数据落进缓存，且不会自愈");
                    stale = true;
                    windowNote = "窗口 = 删缓存 → 库更新完成；期间任何一次读都可能把旧值永久写回缓存";
                } else {
                    products.updatePrice(id, newPrice);
                    step(steps, "T1 写线程", "更新数据库为 200", products.price(id), null, "先删后写，但没有并发读插进来");
                    Long loaded = null;
                    if (cache.get(HOT_KEY) == null) {
                        loaded = Long.valueOf(products.price(id));
                        cache.set(HOT_KEY, String.valueOf(loaded), 300_000);
                    }
                    step(steps, "T2 读线程", "下一次读回源并回填新值", products.price(id), cache.get(HOT_KEY), "没有并发时结果正确——问题只在并发窗口里");
                    stale = false;
                    windowNote = "无并发读时先删缓存也能正确；一旦有读插进窗口就会永久脏";
                }
            }
            // #/anchor:write
            // #anchor:write2
            case "update-first" -> {
                products.updatePrice(id, newPrice);
                step(steps, "T1 写线程", "先更新数据库为 200", products.price(id), cache.get(HOT_KEY), "库里已是新值，缓存还是旧值 100");
                if (racy) {
                    step(steps, "T2 读线程", "缓存过期 → 读库（在更新前读到 100）", oldPrice, null, "读线程读完库还没回填");
                    cache.delete(HOT_KEY);
                    step(steps, "T1 写线程", "提交后删除缓存", products.price(id), null, "缓存被清空");
                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);
                    step(steps, "T2 读线程", "把更早读到的旧值回填", products.price(id), cache.get(HOT_KEY), "仍有一个很小的脏窗口，靠 TTL 兜底");
                    stale = true;
                    windowNote = "窗口 = 读请求读库 → 写请求删缓存 → 读请求回填；概率比「先删缓存」小得多";
                } else {
                    cache.delete(HOT_KEY);
                    step(steps, "T1 写线程", "提交后删除缓存", products.price(id), null, "推荐顺序：先更新库，再删缓存");
                    cache.set(HOT_KEY, String.valueOf(products.price(id)), 300_000);
                    step(steps, "T2 读线程", "下一次读回源并回填新值", products.price(id), cache.get(HOT_KEY), "缓存与库一致");
                    stale = false;
                    windowNote = "这是工程默认答案：先更新库再删缓存，脏窗口最小";
                }
            }
            case "double-delete" -> {
                products.updatePrice(id, newPrice);
                cache.delete(HOT_KEY);
                step(steps, "T1 写线程", "更新库 200 后删除缓存", products.price(id), null, "第一次删除");
                if (racy) {
                    cache.set(HOT_KEY, String.valueOf(oldPrice), 300_000);
                    step(steps, "T2 读线程", "并发读把旧值 100 回填", products.price(id), cache.get(HOT_KEY), "此时确实脏了");
                }
                sleep(200);
                cache.delete(HOT_KEY);
                step(steps, "T1 写线程", "延迟 200ms 再删一次", products.price(id), null,
                        racy ? "第二次删除把脏值清掉" : "无并发读时二次删除幂等兜底");
                cache.set(HOT_KEY, String.valueOf(products.price(id)), 300_000);
                step(steps, "T2 读线程", "后续读回源拿到新值", products.price(id), cache.get(HOT_KEY),
                        racy ? "脏值最多存活一个延迟窗口" : "缓存与库保持一致");
                stale = false;
                windowNote = racy
                        ? "延迟双删：脏值只活一个延迟窗口（通常 200ms~1s），之后自愈"
                        : "无并发读插队，二次删除兜底后缓存与库一致";
            }
            // #/anchor:write2
            default -> throw new BizException(400, "BAD_STRATEGY",
                    "strategy 只能是 delete-first / update-first / double-delete");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("strategy", strategy);
        body.put("racy", racy);
        body.put("steps", steps);
        body.put("dbPrice", products.price(id));
        body.put("cachePrice", cache.get(HOT_KEY));
        body.put("stale", stale);
        body.put("windowNote", windowNote);
        return body;
    }

    public Map<String, Object> cacheStatus() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("backend", cache.usingRedis() ? "redis" : "local");
        body.put("backendText", cache.usingRedis() ? "Redis（demos/infra 6380）" : "进程内模拟缓存（Redis 未连接）");
        return body;
    }

    public Map<String, Object> reset() {
        products.reset();
        cache.clearProductCache();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("products", products.list().size());
        return body;
    }

    private Map<String, Object> base(String mode, int times) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", mode);
        body.put("backend", cache.usingRedis() ? "redis" : "local");
        return body;
    }

    private void step(List<Map<String, Object>> steps, String actor, String action,
                      Integer dbPrice, String cachePrice, String note) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("seq", steps.size() + 1);
        row.put("actor", actor);
        row.put("action", action);
        row.put("dbPrice", dbPrice);
        row.put("cachePrice", cachePrice == null ? null : ("__NULL__".equals(cachePrice) ? "空值占位" : cachePrice));
        row.put("note", note);
        steps.add(row);
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
