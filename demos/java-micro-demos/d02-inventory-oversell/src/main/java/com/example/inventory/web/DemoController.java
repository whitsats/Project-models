package com.example.inventory.web;

import com.example.inventory.service.InventoryLoadRunner;
import com.example.inventory.service.InventoryLoadRunner.RunReport;
import com.example.inventory.service.InventoryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DemoController {

    private final InventoryLoadRunner runner;
    private final InventoryService inventory;

    public DemoController(InventoryLoadRunner runner, InventoryService inventory) {
        this.runner = runner;
        this.inventory = inventory;
    }

    /**
     * 触发一次并发抢购。
     * GET /api/run?mode=naive|condition|redis&workers=100&stock=10
     */
    @GetMapping("/run")
    public ResponseEntity<?> run(@RequestParam(defaultValue = "naive") String mode,
                                 @RequestParam(defaultValue = "100") int workers,
                                 @RequestParam(defaultValue = "10") int stock) {
        if (workers < 1 || workers > 500) {
            return badRequest("workers 需在 1~500 之间");
        }
        if (stock < 1 || stock > 1000) {
            return badRequest("stock 需在 1~1000 之间");
        }
        if (!mode.equals("naive") && !mode.equals("condition") && !mode.equals("redis")) {
            return badRequest("mode 仅支持 naive / condition / redis");
        }
        try {
            RunReport report = runner.run(mode, workers, stock);
            return ResponseEntity.ok(report);
        } catch (InventoryService.RedisUnavailableException e) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", "REDIS_UNAVAILABLE");
            body.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
        }
    }

    /** 仅重置库存与 Redis 缓存，不触发扣减（供页面「重置库存」按钮调用） */
    @PostMapping("/reset")
    public ResponseEntity<?> reset(@RequestParam(defaultValue = "10") int stock) {
        if (stock < 1 || stock > 1000) {
            return badRequest("stock 需在 1~1000 之间");
        }
        inventory.reset(stock);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stock", inventory.currentQty());
        body.put("redisReady", inventory.isRedisReady());
        return ResponseEntity.ok(body);
    }

    /** 当前库存与 Redis 是否可用（页面初始化时调用） */
    @GetMapping("/state")
    public Map<String, Object> state() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("stock", inventory.currentQty());
        body.put("redisReady", inventory.isRedisReady());
        return body;
    }

    private static ResponseEntity<Map<String, Object>> badRequest(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", "BAD_REQUEST");
        body.put("message", message);
        return ResponseEntity.badRequest().body(body);
    }
}
