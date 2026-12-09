package com.example.inventory.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 三种库存扣减方式的最小实现，全部围绕同一条库存记录（stock.id = 1）。
 * 讲义 M4 的「关键代码点睛」引用本文件第 2、3 个方法。
 */
@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    public enum Result { SUCCESS, SOLD_OUT }

    /** Redis 预扣：Lua 把「读-判-扣」合成一个原子动作，避免并发下判断与扣减被撕开 */
    // #anchor:redis-lua
    private static final String LUA_PREDUCT = """
            local stock = tonumber(redis.call('get', KEYS[1]))
            if stock and stock > 0 then
                redis.call('decr', KEYS[1])
                return 1
            end
            return 0
            """;
    // #/anchor:redis-lua

    private static final DefaultRedisScript<Long> PREDUCT_SCRIPT =
            new DefaultRedisScript<>(LUA_PREDUCT, Long.class);

    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final long skuId;
    private final String stockKey;
    private final AtomicInteger dbWriteCount = new AtomicInteger();

    public InventoryService(JdbcTemplate jdbc,
                            StringRedisTemplate redis,
                            @Value("${demo.sku-id:1}") long skuId) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.skuId = skuId;
        this.stockKey = "demo:stock:" + skuId;
    }

    // ------------------------------------------------------------------
    // 模式一：无锁「先查后改」—— 不是错误写法，而是订单链路的真实事故形态
    // ------------------------------------------------------------------
    // #anchor:deduct-naive
    public Result deductNaive() {
        Integer qty = jdbc.queryForObject("SELECT qty FROM stock WHERE id = ?", Integer.class, skuId);
        if (qty == null || qty <= 0) {
            return Result.SOLD_OUT;
        }
        sleepQuietly(2); // 放大并发窗口：真实链路里「查询」和「写回」之间还隔着校验、算价、组装订单
        dbWriteCount.incrementAndGet();
        jdbc.update("UPDATE stock SET qty = ? WHERE id = ?", qty - 1, skuId);
        return Result.SUCCESS;
    }
    // #/anchor:deduct-naive

    // ------------------------------------------------------------------
    // 模式二：数据库条件更新 —— 把「判断」写进 WHERE，由行锁保证原子
    // ------------------------------------------------------------------
    // #anchor:deduct-condition
    public Result deductByCondition() {
        dbWriteCount.incrementAndGet();
        int rows = jdbc.update(
                "UPDATE stock SET qty = qty - 1, version = version + 1 WHERE id = ? AND qty > 0", skuId);
        return rows == 1 ? Result.SUCCESS : Result.SOLD_OUT;
    }
    // #/anchor:deduct-condition

    // ------------------------------------------------------------------
    // 模式三：Redis 预扣 —— 漏斗前移到缓存，DB 只承接少量成功流量
    // ------------------------------------------------------------------
    // #anchor:deduct-redis
    public Result deductByRedis() {
        Long ok;
        try {
            ok = redis.execute(PREDUCT_SCRIPT, List.of(stockKey));
        } catch (Exception e) {
            // 缓存不可用时必须「快速失败 + 明确提示」，绝不能悄悄降级成无锁路径
            log.warn("Redis 预扣不可用: {}", e.getMessage());
            throw new RedisUnavailableException("Redis 不可用，请先执行: cd demos/infra && docker compose up -d redis");
        }
        if (ok == null || ok == 0L) {
            return Result.SOLD_OUT;
        }
        // 真实项目这一步走 MQ 异步扣减 + 定时对账；Demo 同步写回并检查影响行数作为 DB 兜底
        dbWriteCount.incrementAndGet();
        int rows = jdbc.update(
                "UPDATE stock SET qty = qty - 1, version = version + 1 WHERE id = ? AND qty > 0", skuId);
        return rows == 1 ? Result.SUCCESS : Result.SOLD_OUT;
    }
    // #/anchor:deduct-redis

    /** 每次压测前把库存、DB 写计数与缓存重置到初始值，保证三次对比在同一基准上 */
    public void reset(int stock) {
        dbWriteCount.set(0);
        jdbc.update("UPDATE stock SET qty = ?, version = 0 WHERE id = ?", stock, skuId);
        try {
            redis.opsForValue().set(stockKey, String.valueOf(stock));
            redisReady = true;
        } catch (Exception e) {
            redisReady = false;
            log.info("Redis 未就绪，模式三将返回提示：{}", e.getClass().getSimpleName());
        }
    }

    public int getDbWriteCount() {
        return dbWriteCount.get();
    }

    public int currentQty() {
        Integer qty = jdbc.queryForObject("SELECT qty FROM stock WHERE id = ?", Integer.class, skuId);
        return qty == null ? 0 : qty;
    }

    private volatile boolean redisReady = false;

    /** 启动时预热缓存并探测 Redis，页面一打开就能显示真实可用状态 */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        reset(currentQty());
    }

    public boolean isRedisReady() {
        return probeRedis();
    }

    /**
     * 真实探测：每次调用都向 Redis 发一次 PING，而不是复用启动时那次结果。
     * 运行中 Redis 掉线/重启时，模式三必须立刻给出可读提示，
     * 而不是放 100 个线程进去各自超时、最后只看到一句“请重试”。
     */
    public boolean probeRedis() {
        try {
            String pong = redis.execute((RedisCallback<String>) connection -> connection.ping());
            redisReady = pong != null && pong.equalsIgnoreCase("PONG");
        } catch (Exception e) {
            redisReady = false;
            log.debug("Redis 探测失败: {}", e.getMessage());
        }
        return redisReady;
    }

    public void assertRedisReady() {
        if (!probeRedis()) {
            throw new RedisUnavailableException(
                    "Redis 不可用（探测 " + stockKey + " 失败），请先执行: cd demos/infra && docker compose up -d redis");
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Redis 连不上时抛它，Controller 转成可读提示而不是 500 堆栈 */
    public static class RedisUnavailableException extends RuntimeException {
        public RedisUnavailableException(String message) {
            super(message);
        }
    }
}
