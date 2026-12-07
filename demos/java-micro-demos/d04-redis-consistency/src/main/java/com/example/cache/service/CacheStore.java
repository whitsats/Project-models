package com.example.cache.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 缓存访问统一收口：能连 Redis 就用真 Redis，连不上就退回进程内模拟缓存（页面顶部会明确标注）。
 * 这样课堂「一键启动」不被中间件卡住，又不会静默假装缓存命中。
 */
@Component
public class CacheStore {

    private static final Logger log = LoggerFactory.getLogger(CacheStore.class);

    /** 空值占位：Redis 存不了 null，但「查过、确实没有」这件事必须能被缓存住（防穿透） */
    public static final String NULL_VALUE = "__NULL__";

    private final StringRedisTemplate redis;
    private final Map<String, Entry> local = new ConcurrentHashMap<>();

    private volatile boolean up = false;
    private volatile long nextProbeAt = 0;

    public CacheStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    private record Entry(String value, long expireAt) {
    }

    // #anchor:cache
    /** 读缓存：Redis 优先，任何异常都退回本地模拟缓存，并明确记录「已降级」 */
    public String get(String key) {
        if (redisUp()) {
            try {
                return redis.opsForValue().get(key);
            } catch (Exception e) {
                markDown(e);
            }
        }
        Entry entry = local.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt() < System.currentTimeMillis()) {
            local.remove(key);
            return null;   // 过期 = 未命中，和 Redis 的语义保持一致
        }
        return entry.value();
    }
    // #/anchor:cache

    /** 写缓存并带 TTL：穿透兜底写空值、击穿回填、雪崩抖动都走这一个口 */
    public void set(String key, String value, long ttlMillis) {
        if (redisUp()) {
            try {
                redis.opsForValue().set(key, value, Duration.ofMillis(ttlMillis));
                return;
            } catch (Exception e) {
                markDown(e);
            }
        }
        local.put(key, new Entry(value, System.currentTimeMillis() + ttlMillis));
    }

    /** SETNX：抢「重建热点 key」的锁，抢不到的人绝不去查库（防击穿的核心动作） */
    public boolean setIfAbsent(String key, String value, long ttlMillis) {
        if (redisUp()) {
            try {
                return Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(key, value, Duration.ofMillis(ttlMillis)));
            } catch (Exception e) {
                markDown(e);
            }
        }
        long now = System.currentTimeMillis();
        boolean[] acquired = {false};
        local.compute(key, (k, prev) -> {
            if (prev == null || prev.expireAt() < now) {
                acquired[0] = true;
                return new Entry(value, now + ttlMillis);
            }
            return prev;
        });
        return acquired[0];
    }

    public void delete(String key) {
        if (redisUp()) {
            try {
                redis.delete(key);
                return;
            } catch (Exception e) {
                markDown(e);
            }
        }
        local.remove(key);
    }

    /** 清掉本 Demo 的所有商品缓存与重建锁（使用 SCAN 避免 KEYS * 阻塞 Redis） */
    public void clearProductCache() {
        local.clear();
        if (redisUp()) {
            try {
                List<String> keys = new ArrayList<>();
                ScanOptions opts = ScanOptions.scanOptions().match("demo:product:*").count(500).build();
                try (Cursor<String> cursor = redis.scan(opts)) {
                    cursor.forEachRemaining(keys::add);
                }
                keys.add("demo:lock:product:1");
                if (!keys.isEmpty()) {
                    redis.delete(keys);
                }
            } catch (Exception e) {
                markDown(e);
            }
        }
    }

    public boolean usingRedis() {
        return redisUp();
    }

    /** 探测 Redis：成功缓存 10 秒、失败缓存 3 秒，避免每个请求都等一次连接超时 */
    private boolean redisUp() {
        long now = System.currentTimeMillis();
        if (now < nextProbeAt) {
            return up;
        }
        synchronized (this) {
            if (now < nextProbeAt) {
                return up;
            }
            try {
                String pong = redis.execute((RedisCallback<String>) connection -> connection.ping());
                up = pong != null && pong.equalsIgnoreCase("PONG");
            } catch (Exception e) {
                up = false;
            }
            nextProbeAt = now + (up ? 10_000 : 3_000);
            return up;
        }
    }

    private void markDown(Exception e) {
        log.debug("Redis 不可用，降级到本地模拟缓存：{}", e.getMessage());
        up = false;
        nextProbeAt = System.currentTimeMillis() + 3_000;
    }
}
