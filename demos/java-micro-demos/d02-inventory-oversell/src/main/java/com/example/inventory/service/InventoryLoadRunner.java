package com.example.inventory.service;

import com.example.inventory.service.InventoryService.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 并发压测执行器：N 个线程用同一把发令枪同时抢 M 件库存，收集结果与偏差。
 * 这里刻意「不做任何限流/重试」，让现象尽量纯粹。
 */
@Service
public class InventoryLoadRunner {

    private static final Logger log = LoggerFactory.getLogger(InventoryLoadRunner.class);
    private static final int MAX_LOGS = 60;

    private final InventoryService inventory;

    public InventoryLoadRunner(InventoryService inventory) {
        this.inventory = inventory;
    }

    public record RunReport(
            String mode,
            int stock,
            int workers,
            long elapsedMs,
            int success,
            int soldOut,
            int failed,
            int dbWrites,
            int finalStock,
            int oversold,
            boolean redisReady,
            String verdict,
            List<String> logs) {
    }

    public RunReport run(String mode, int workers, int stock) {
        inventory.reset(stock);

        // 依赖不满足时在压测前就快速失败，别让 100 个线程各自报同一个错
        if ("redis".equals(mode)) {
            inventory.assertRedisReady();
        }

        AtomicInteger success = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        List<String> logs = Collections.synchronizedList(new ArrayList<>());

        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneGate = new CountDownLatch(workers);
        ExecutorService pool = Executors.newFixedThreadPool(workers);

        long begin = System.currentTimeMillis();
        for (int i = 1; i <= workers; i++) {
            final int threadNo = i;
            pool.submit(() -> {
                try {
                    startGate.await();
                    Result result = switch (mode) {
                        case "naive" -> inventory.deductNaive();
                        case "condition" -> inventory.deductByCondition();
                        case "redis" -> inventory.deductByRedis();
                        default -> throw new IllegalArgumentException("未知模式: " + mode);
                    };
                    if (result == Result.SUCCESS) {
                        success.incrementAndGet();
                    } else {
                        soldOut.incrementAndGet();
                    }
                    addLog(logs, threadNo, result == Result.SUCCESS ? "扣减成功" : "已售罄，拦截");
                } catch (Exception e) {
                    failed.incrementAndGet();
                    addLog(logs, threadNo, "异常：" + e.getMessage());
                } finally {
                    doneGate.countDown();
                }
            });
        }

        startGate.countDown();
        boolean finished;
        try {
            finished = doneGate.await(60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            finished = false;
        }
        pool.shutdownNow();

        long elapsed = System.currentTimeMillis() - begin;
        int dbWrites = inventory.getDbWriteCount();
        int finalStock = inventory.currentQty();
        int oversold = Math.max(0, success.get() - stock);

        String verdict;
        if (!finished) {
            verdict = "压测超时（60s），请降低并发数";
        } else if (failed.get() > 0) {
            // 运行中途 Redis 掉线会走到这里：把“有请求失败”摆到结论里，不伪装成“请重试”
            verdict = "⚠️ " + failed.get() + " 个请求执行失败（多为 Redis / 数据库不可用），请检查中间件后重试";
        } else if (oversold > 0) {
            verdict = "❌ 超卖 " + oversold + " 件：卖出去 " + success.get() + " 件，但只有 " + stock + " 件库存";
        } else if (success.get() == stock && finalStock == 0) {
            if ("redis".equals(mode)) {
                verdict = "✅ 刚好卖出 " + stock + " 件，且仅放行 " + dbWrites + " 次写库（挡掉 " + (workers - dbWrites) + " 次无效压力）";
            } else {
                verdict = "✅ 刚好卖出 " + stock + " 件，但 " + dbWrites + " 个请求全部压到了数据库行锁";
            }
        } else {
            verdict = "⚠️ 卖出 " + success.get() + " 件，库存剩余 " + finalStock + "，请重试";
        }

        log.info("[{}] workers={} stock={} success={} dbWrites={} final={} elapsed={}ms",
                mode, workers, stock, success.get(), dbWrites, finalStock, elapsed);

        return new RunReport(mode, stock, workers, elapsed,
                success.get(), soldOut.get(), failed.get(), dbWrites, finalStock, oversold,
                inventory.isRedisReady(), verdict, logs);
    }

    private static void addLog(List<String> logs, int threadNo, String text) {
        if (logs.size() < MAX_LOGS) {
            logs.add("线程-" + threadNo + " → " + text);
        }
    }
}
