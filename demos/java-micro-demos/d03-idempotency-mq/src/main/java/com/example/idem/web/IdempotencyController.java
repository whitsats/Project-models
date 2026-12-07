package com.example.idem.web;

import com.example.idem.service.EventLogService;
import com.example.idem.service.IdempotencyService;
import com.example.idem.service.ReconcileService;
import com.example.idem.service.TaskService;
import com.example.idem.support.BizException;
import com.example.idem.web.dto.Requests;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Controller 只做三件事：取参数 → 校验必填与范围 → 交给 service。
 * 幂等、状态机、对账规则都不写在这里。
 */
@RestController
@RequestMapping("/api")
public class IdempotencyController {

    private final IdempotencyService idempotency;
    private final TaskService tasks;
    private final ReconcileService reconcile;
    private final EventLogService eventLog;

    public IdempotencyController(IdempotencyService idempotency, TaskService tasks,
                                 ReconcileService reconcile, EventLogService eventLog) {
        this.idempotency = idempotency;
        this.tasks = tasks;
        this.reconcile = reconcile;
        this.eventLog = eventLog;
    }

    @GetMapping("/overview")
    public ApiResult<Map<String, Object>> overview() {
        return ApiResult.ok(idempotency.overview());
    }

    @GetMapping("/orders")
    public ApiResult<List<Map<String, Object>>> orders() {
        return ApiResult.ok(idempotency.orders());
    }

    /** 下单：orderNo / amount / idemKey 三个都必须显式给出，缺一个就是 400，绝不隐式补默认值 */
    @PostMapping("/orders")
    public ApiResult<Map<String, Object>> createOrder(@RequestBody(required = false) Requests.CreateOrder req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        IdempotencyService.requireText(req.orderNo(), "orderNo", "BAD_ORDER_NO");
        IdempotencyService.requireText(req.idemKey(), "idemKey", "BAD_IDEM_KEY");
        if (req.amount() == null) {
            throw new BizException(400, "BAD_AMOUNT", "缺少必填参数：amount");
        }
        IdempotencyService.requireRange(req.amount(), 1, 10_000_000, "amount", "BAD_AMOUNT");
        return ApiResult.ok(idempotency.createOrder(req.orderNo().trim(), req.amount(), req.idemKey().trim()));
    }

    @PostMapping("/orders/{orderNo}/pay-callback")
    public ApiResult<Map<String, Object>> payCallback(@PathVariable String orderNo,
                                                      @RequestBody(required = false) Requests.PayCallback req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        IdempotencyService.requireText(req.idemKey(), "idemKey", "BAD_IDEM_KEY");
        return ApiResult.ok(idempotency.payCallback(orderNo, req.idemKey().trim()));
    }

    @GetMapping("/messages")
    public ApiResult<List<Map<String, Object>>> messages() {
        return ApiResult.ok(idempotency.messages());
    }

    /** 模拟至少一次投递，支持在首次处理成功前注入连续失败 */
    @PostMapping("/mq/redeliver")
    public ApiResult<Map<String, Object>> redeliver(@RequestBody(required = false) Requests.Redeliver req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        IdempotencyService.requireText(req.msgId(), "msgId", "BAD_MSG_ID");
        if (req.times() == null) {
            throw new BizException(400, "BAD_TIMES", "缺少必填参数：times");
        }
        IdempotencyService.requireRange(req.times(), 1, 100, "times", "BAD_TIMES");
        int failures = req.failuresBeforeSuccess() == null ? 0 : req.failuresBeforeSuccess();
        IdempotencyService.requireRange(failures, 0, req.times(), "failuresBeforeSuccess", "BAD_FAILURES");
        return ApiResult.ok(idempotency.simulateRedelivery(req.msgId().trim(), req.times(), failures));
    }

    @GetMapping("/tasks")
    public ApiResult<List<Map<String, Object>>> tasks() {
        return ApiResult.ok(tasks.list());
    }

    @PostMapping("/tasks")
    public ApiResult<Map<String, Object>> createTask(@RequestBody(required = false) Requests.CreateTask req) {
        if (req == null) {
            throw new BizException(400, "BAD_BODY", "缺少请求体");
        }
        IdempotencyService.requireText(req.taskNo(), "taskNo", "BAD_TASK_NO");
        IdempotencyService.requireText(req.idemKey(), "idemKey", "BAD_IDEM_KEY");
        return ApiResult.ok(tasks.create(req.taskNo().trim(), req.idemKey().trim()));
    }

    @PostMapping("/tasks/{taskNo}/run")
    public ApiResult<Map<String, Object>> runTask(@PathVariable String taskNo) {
        return ApiResult.ok(tasks.run(taskNo));
    }

    @GetMapping("/reconcile")
    public ApiResult<List<Map<String, Object>>> reconcile() {
        return ApiResult.ok(reconcile.diff());
    }

    @PostMapping("/reconcile/fix")
    public ApiResult<Map<String, Object>> fix() {
        return ApiResult.ok(reconcile.fixAll());
    }

    @GetMapping("/reconcile/handled")
    public ApiResult<List<Map<String, Object>>> handled() {
        return ApiResult.ok(reconcile.handledList());
    }

    @GetMapping("/events")
    public ApiResult<List<Map<String, Object>>> events(@RequestParam(defaultValue = "30") int limit) {
        return ApiResult.ok(eventLog.recent(limit));
    }

    /** 真实重置：清空全部演示数据并重建种子账单，页面一键回到初始状态 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        return ApiResult.ok(idempotency.reset());
    }
}
