package com.example.paging.web;

import com.example.paging.service.ExportService;
import com.example.paging.service.QueryService;
import com.example.paging.support.BizException;
import com.example.paging.web.dto.Requests;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** Controller：取参数 → 范围校验 → 交给 service */
@RestController
@RequestMapping("/api")
public class PagingController {

    private final QueryService queries;
    private final ExportService exports;

    public PagingController(QueryService queries, ExportService exports) {
        this.queries = queries;
        this.exports = exports;
    }

    @GetMapping("/stats")
    public ApiResult<Map<String, Object>> stats() {
        return ApiResult.ok(queries.stats());
    }

    /** 分页对比：同一批数据，两种翻页写法 */
    @GetMapping("/paging")
    public ApiResult<Map<String, Object>> paging(@RequestParam String mode,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(defaultValue = "0") long lastId) {
        queries.requireReady();
        if (size < 1 || size > 200) {
            throw new BizException(400, "BAD_SIZE", "size 必须在 1 ~ 200 之间");
        }
        if ("offset".equals(mode)) {
            if (page < 1 || page > 100_000) {
                throw new BizException(400, "BAD_PAGE", "page 必须在 1 ~ 100000 之间");
            }
            return ApiResult.ok(queries.offsetPage(page, size));
        }
        if ("keyset".equals(mode)) {
            if (lastId < 0) {
                throw new BizException(400, "BAD_LAST_ID", "lastId 不能为负数");
            }
            return ApiResult.ok(queries.keysetPage(lastId, size));
        }
        throw new BizException(400, "BAD_MODE", "mode 只能是 offset 或 keyset");
    }

    @GetMapping("/index-demo")
    public ApiResult<Map<String, Object>> indexDemo(@RequestParam String mode) {
        queries.requireReady();
        return ApiResult.ok(queries.indexDemo(mode));
    }

    @PostMapping("/export")
    public ApiResult<Map<String, Object>> export(@RequestBody(required = false) Requests.Export req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        if (req.rows() == null) {
            throw new BizException(400, "BAD_ROWS", "缺少必填参数：rows");
        }
        if (req.rows() < 1_000 || req.rows() > 300_000) {
            throw new BizException(400, "BAD_ROWS", "rows 必须在 1000 ~ 300000 之间");
        }
        String mode = req.mode() == null ? "stream" : req.mode();
        if (!"stream".equals(mode) && !"memory".equals(mode)) {
            throw new BizException(400, "BAD_MODE", "mode 只能是 stream 或 memory");
        }
        return ApiResult.ok(exports.start(req.rows(), mode));
    }

    @GetMapping("/exports")
    public ApiResult<List<Map<String, Object>>> exports() {
        return ApiResult.ok(exports.list());
    }

    @GetMapping("/export/{id}")
    public ApiResult<Map<String, Object>> exportStatus(@PathVariable String id) {
        return ApiResult.ok(exports.status(id));
    }

    @GetMapping("/export/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable String id) {
        Resource file = exports.download(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + id + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(file);
    }

    /** 重建同一批演示数据，清空已结束的导出任务与临时文件 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        return ApiResult.ok(Map.of("rows", exports.reset()));
    }
}
