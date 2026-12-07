package com.example.cache.web;

import com.example.cache.service.CacheDemoService;
import com.example.cache.service.ProductService;
import com.example.cache.support.BizException;
import com.example.cache.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Controller 只取参数 + 校验 + 调 service */
@RestController
@RequestMapping("/api")
public class CacheController {

    private final CacheDemoService demos;
    private final ProductService products;

    public CacheController(CacheDemoService demos, ProductService products) {
        this.demos = demos;
        this.products = products;
    }

    @GetMapping("/status")
    public ApiResult<Map<String, Object>> status() {
        Map<String, Object> body = new LinkedHashMap<>(demos.cacheStatus());
        body.put("products", products.list().size());
        return ApiResult.ok(body);
    }

    @GetMapping("/products")
    public ApiResult<List<ProductService.Product>> products() {
        return ApiResult.ok(products.list());
    }

    @PostMapping("/penetration")
    public ApiResult<Map<String, Object>> penetration(@RequestBody(required = false) Requests.Penetration req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        if (req.id() == null) {
            throw new BizException(400, "BAD_ID", "缺少必填参数：id");
        }
        int times = req.times() == null ? 0 : req.times();
        if (times < 1 || times > 500) {
            throw new BizException(400, "BAD_TIMES", "times 必须在 1 ~ 500 之间");
        }
        String mode = req.mode() == null ? "naive" : req.mode();
        if (!"naive".equals(mode) && !"null-cache".equals(mode)) {
            throw new BizException(400, "BAD_MODE", "mode 只能是 naive 或 null-cache");
        }
        return ApiResult.ok(demos.penetration(req.id(), times, mode));
    }

    @PostMapping("/breakdown")
    public ApiResult<Map<String, Object>> breakdown(@RequestBody(required = false) Requests.Breakdown req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        int threads = req.threads() == null ? 0 : req.threads();
        if (threads < 1 || threads > 200) {
            throw new BizException(400, "BAD_THREADS", "threads 必须在 1 ~ 200 之间");
        }
        String mode = req.mode() == null ? "naive" : req.mode();
        if (!"naive".equals(mode) && !"mutex".equals(mode)) {
            throw new BizException(400, "BAD_MODE", "mode 只能是 naive 或 mutex");
        }
        return ApiResult.ok(demos.breakdown(threads, mode));
    }

    @PostMapping("/avalanche")
    public ApiResult<Map<String, Object>> avalanche(@RequestBody(required = false) Requests.Avalanche req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        int keys = req.keys() == null ? 0 : req.keys();
        if (keys < 10 || keys > 5000) {
            throw new BizException(400, "BAD_KEYS", "keys 必须在 10 ~ 5000 之间");
        }
        String mode = req.mode() == null ? "fixed" : req.mode();
        if (!"fixed".equals(mode) && !"jitter".equals(mode)) {
            throw new BizException(400, "BAD_MODE", "mode 只能是 fixed 或 jitter");
        }
        return ApiResult.ok(demos.avalanche(keys, mode));
    }

    @PostMapping("/write-consistency")
    public ApiResult<Map<String, Object>> writeConsistency(@RequestBody(required = false) Requests.WriteConsistency req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        if (req.strategy() == null || req.strategy().isBlank()) {
            throw new BizException(400, "BAD_STRATEGY", "缺少必填参数：strategy");
        }
        return ApiResult.ok(demos.writeConsistency(req.strategy().trim(), Boolean.TRUE.equals(req.racy())));
    }

    /** 真实重置：商品恢复种子价、缓存清空，页面一键回到初始状态 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        return ApiResult.ok(demos.reset());
    }
}
