/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "order": {
    "title": "① 接口幂等",
    "file": "service/IdempotencyService.java · L50–L63",
    "note": "幂等不是「先查再插」——两个请求同时查都会说没有。真正的闸门是 idem_key 上的唯一索引：数据库保证只有一个事务能插入成功，另一个必然抛 DuplicateKeyException，于是返回首次结果，而不是重复下单。",
    "lines": [
      {
        "n": 50,
        "t": "    /** 下单接口幂等：唯一索引先抢坑，抢不到就是重复请求，返回首次结果而不是报错 */",
        "c": "方法说明：幂等的标准是「重复请求结果一致」，不是「第二次就报错」"
      },
      {
        "n": 51,
        "t": "    public Map<String, Object> createOrder(String orderNo, int amount, String idemKey) {",
        "c": "入口：三个参数都必须由调用方显式给出，服务端不猜默认值"
      },
      {
        "n": 52,
        "t": "        try {",
        "c": "先尝试插入——把幂等判断交给数据库，而不是「先 SELECT 再 INSERT」"
      },
      {
        "n": 53,
        "t": "            jdbc.update(\"INSERT INTO biz_order (order_no, amount, status, idem_key, source, created_at)\"",
        "c": "idem_key 上有唯一索引 uk_order_idem，这是整段代码的物理前提",
        "hl": "ok"
      },
      {
        "n": 54,
        "t": "                    + \" VALUES (?, ?, 'CREATED', ?, 'DEMO', ?)\", orderNo, amount, idemKey, LocalDateTime.now());",
        "c": "插入成功：这笔单就是本次请求创建的"
      },
      {
        "n": 55,
        "t": "        } catch (DuplicateKeyException e) {",
        "c": "唯一索引冲突 = 这个幂等键已经被用过了",
        "hl": "ok"
      },
      {
        "n": 56,
        "t": "            // 并发下也只有一个事务能插入成功：唯一索引就是数据库层的幂等闸门",
        "c": "并发时两个事务都会插入，数据库只放行一个，另一个走到这里"
      },
      {
        "n": 57,
        "t": "            Map<String, Object> existed = matchingOrder(idemKey, orderNo, amount);",
        "c": "按幂等键查回首次创建的订单，原样返回",
        "hl": "ok"
      },
      {
        "n": 58,
        "t": "            eventLog.record(\"ORDER\", \"DUPLICATE\", \"幂等键 \" + idemKey + \" 重复提交，未重复下单\");",
        "c": "留一条 DUPLICATE 事件：重复请求被拦下，但不是错误"
      },
      {
        "n": 59,
        "t": "            return createdResult(false, existed);",
        "c": "created=false：告诉前端「这次没有新建单据」"
      },
      {
        "n": 60,
        "t": "        }",
        "c": "异常分支收口，继续走正常返回"
      },
      {
        "n": 61,
        "t": "        eventLog.record(\"ORDER\", \"APPLIED\", \"下单成功 \" + orderNo + \"，幂等键 \" + idemKey);",
        "c": "首次插入成功，记一条 APPLIED 事件"
      },
      {
        "n": 62,
        "t": "        return createdResult(true, findByIdemKey(idemKey));",
        "c": "返回 created=true + 新建的订单"
      },
      {
        "n": 63,
        "t": "    }",
        "c": "同一幂等键无论调多少次，库里始终只有这一单"
      }
    ]
  },
  "pay": {
    "title": "② 支付回调幂等",
    "file": "service/IdempotencyService.java · L67–L86",
    "note": "回调去重记录、订单更新和成功事件在同一事务。重放同一订单和回调键返回原状态，键被其他订单占用时返回冲突。",
    "lines": [
      {
        "n": 67,
        "t": "    /** 支付回调幂等：渠道会把同一条回调重推多次，靠回调去重表只记账一次 */",
        "c": "方法说明：支付回调是「重复到达」最典型的场景"
      },
      {
        "n": 68,
        "t": "    @Transactional(isolation = Isolation.READ_COMMITTED)",
        "c": "去重记录与订单状态一起提交，失败就一起回滚；重投时读最新提交的结果",
        "hl": "ok"
      },
      {
        "n": 69,
        "t": "    public Map<String, Object> payCallback(String orderNo, String idemKey) {",
        "c": "入口：订单号 + 本次回调的幂等键"
      },
      {
        "n": 70,
        "t": "        Map<String, Object> order = findByOrderNo(orderNo);",
        "c": "先确认订单存在，避免给不存在的单记账"
      },
      {
        "n": 71,
        "t": "        if (order == null) {",
        "c": "查不到订单"
      },
      {
        "n": 72,
        "t": "            throw new BizException(404, \"ORDER_NOT_FOUND\", \"订单不存在：\" + orderNo);",
        "c": "404 属于调用方问题，不是服务端故障"
      },
      {
        "n": 73,
        "t": "        }",
        "c": "分支收口"
      },
      {
        "n": 74,
        "t": "        try {",
        "c": "给这条回调抢坑"
      },
      {
        "n": 75,
        "t": "            jdbc.update(\"INSERT INTO pay_callback (order_no, idem_key, created_at) VALUES (?, ?, ?)\",",
        "c": "回调去重表：idem_key 唯一，同一条回调只能插一次",
        "hl": "ok"
      },
      {
        "n": 76,
        "t": "                    orderNo, idemKey, LocalDateTime.now());",
        "c": "订单号、幂等键、时间一起落库"
      },
      {
        "n": 77,
        "t": "        } catch (DuplicateKeyException e) {",
        "c": "冲突 = 渠道把同一条回调又推了一遍"
      },
      {
        "n": 78,
        "t": "            // 重复回调不是错误：幂等的结果就是「再回一次也一样成功」",
        "c": "重复回调不是异常，是分布式系统的常态"
      },
      {
        "n": 79,
        "t": "            eventLog.record(\"PAY\", \"DUPLICATE\", \"回调幂等键 \" + idemKey + \" 重复，直接返回成功\");",
        "c": "记一条 DUPLICATE 事件，便于对账时解释「为什么状态没变」"
      },
      {
        "n": 80,
        "t": "            return callbackResult(true, matchingCallback(idemKey, orderNo));",
        "c": "核对回调键对应的订单，再返回该订单状态"
      },
      {
        "n": 81,
        "t": "        }",
        "c": "异常分支收口"
      },
      {
        "n": 82,
        "t": "        int rows = jdbc.update(\"UPDATE biz_order SET status = 'PAID' WHERE order_no = ? AND status = 'CREATED'\", orderNo);",
        "c": "条件更新：只有还在 CREATED 的订单才能变成 PAID",
        "hl": "ok"
      },
      {
        "n": 83,
        "t": "        eventLog.record(\"PAY\", rows == 1 ? \"APPLIED\" : \"NOOP\",",
        "c": "rows=1 表示这次真的记了账；rows=0 说明已是终态"
      },
      {
        "n": 84,
        "t": "                rows == 1 ? \"回调记账成功 \" + orderNo : orderNo + \" 已是终态，回调不再改状态\");",
        "c": "事件文案区分「记账成功」与「终态不再改」"
      },
      {
        "n": 85,
        "t": "        return callbackResult(false, findByOrderNo(orderNo));",
        "c": "返回 duplicate=false，页面据此提示「首次回调」"
      },
      {
        "n": 86,
        "t": "    }",
        "c": "方法结束：回调无论重推几次，账只记一次"
      }
    ]
  },
  "mq": {
    "title": "③ MQ 重投消费幂等",
    "file": "service/IdempotencyService.java · L90–L117",
    "note": "MQ 是「至少一次」投递，重投是常态不是故障。消费方按 msg_id 去重：插入成功才执行业务，重复投递只累加 recv_count，apply_count（业务真正生效次数）永远停在 1。",
    "lines": [
      {
        "n": 90,
        "t": "    /** MQ 消费幂等：消息「至少一次」投递必然重投，消费方按 msg_id 去重，业务只生效一次 */",
        "c": "方法说明：MQ 语义是「至少一次」，所以重投必须被当成常态来设计"
      },
      {
        "n": 91,
        "t": "    private Map<String, Object> redeliver(String msgId, int times) {",
        "c": "入口：消息 ID + 本次模拟要投递几次"
      },
      {
        "n": 92,
        "t": "        int applied = 0;",
        "c": "业务真正执行了几次"
      },
      {
        "n": 93,
        "t": "        int duplicated = 0;",
        "c": "被去重拦下了几次"
      },
      {
        "n": 94,
        "t": "        for (int i = 1; i <= times; i++) {",
        "c": "循环模拟同一消息被重复投递"
      },
      {
        "n": 95,
        "t": "            try {",
        "c": "抢消费权"
      },
      {
        "n": 96,
        "t": "                jdbc.update(\"INSERT INTO consume_log (msg_id, recv_count, apply_count, last_at)\"",
        "c": "msg_id 唯一索引：插入成功才代表「这条消息归我处理」",
        "hl": "ok"
      },
      {
        "n": 97,
        "t": "                        + \" VALUES (?, 1, 1, ?)\", msgId, LocalDateTime.now());",
        "c": "首次收到 1 次、执行 1 次"
      },
      {
        "n": 98,
        "t": "                applied++;",
        "c": "只有插入成功才执行业务（这里用 apply_count 记账代表业务副作用）"
      },
      {
        "n": 99,
        "t": "            } catch (DuplicateKeyException e) {",
        "c": "冲突 = 这条消息被重投了"
      },
      {
        "n": 100,
        "t": "                // 重投：只累加「收到次数」，绝不再执行业务（apply_count 永远是 1）",
        "c": "重投只累加「收到次数」，绝不再执行业务",
        "hl": "ok"
      },
      {
        "n": 101,
        "t": "                jdbc.update(\"UPDATE consume_log SET recv_count = recv_count + 1, last_at = ? WHERE msg_id = ?\",",
        "c": "recv_count + 1 是唯一允许发生的变化",
        "hl": "ok"
      },
      {
        "n": 102,
        "t": "                        LocalDateTime.now(), msgId);",
        "c": "更新时间戳，排查重投时间点用"
      },
      {
        "n": 103,
        "t": "                duplicated++;",
        "c": "去重计数 +1"
      },
      {
        "n": 104,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 105,
        "t": "        }",
        "c": "循环结束"
      },
      {
        "n": 106,
        "t": "        Map<String, Object> stat = messageStat(msgId);",
        "c": "回读统计：apply_count 应恒为 1"
      },
      {
        "n": 107,
        "t": "        eventLog.record(\"MQ\", duplicated > 0 ? \"DUPLICATE\" : \"APPLIED\",",
        "c": "记录一条 MQ 事件"
      },
      {
        "n": 108,
        "t": "                msgId + \" 投递 \" + times + \" 次：执行业务 \" + applied + \" 次，去重拦截 \" + duplicated + \" 次\");",
        "c": "事件里写清「投递几次 / 执行几次 / 拦截几次」"
      },
      {
        "n": 109,
        "t": "        Map<String, Object> body = new LinkedHashMap<>();",
        "c": "组装返回体"
      },
      {
        "n": 110,
        "t": "        body.put(\"msgId\", msgId);",
        "c": "消息 ID"
      },
      {
        "n": 111,
        "t": "        body.put(\"received\", times);",
        "c": "本次投递次数"
      },
      {
        "n": 112,
        "t": "        body.put(\"applied\", applied);",
        "c": "本次执行业务次数（首次为 1）"
      },
      {
        "n": 113,
        "t": "        body.put(\"duplicated\", duplicated);",
        "c": "本次被去重次数"
      },
      {
        "n": 114,
        "t": "        body.put(\"applyCount\", stat.get(\"applyCount\"));",
        "c": "库里累计业务生效次数（永远是 1）"
      },
      {
        "n": 115,
        "t": "        body.put(\"recvCount\", stat.get(\"recvCount\"));",
        "c": "库里累计收到次数（等于投递总次数）"
      },
      {
        "n": 116,
        "t": "        return body;",
        "c": "返回给页面渲染对比"
      },
      {
        "n": 117,
        "t": "    }",
        "c": "同一个 msgId 投 100 次，业务也只生效一次"
      }
    ]
  },
  "retry": {
    "title": "④ 失败重试与死信",
    "file": "service/IdempotencyService.java · L137–L146",
    "note": "课堂用有限次数模拟临时故障和持续故障。失败尝试不写消费成功记录。预算用尽后在时间线上标出死信，换一个消息 ID 可以重新演示。",
    "lines": [
      {
        "n": 137,
        "t": "    private boolean recordFailedAttempts(String msgId, int times, int failed) {",
        "c": "模拟这条消息在处理成功前失败多少次"
      },
      {
        "n": 138,
        "t": "        for (int attempt = 1; attempt <= failed; attempt++) {",
        "c": "逐次记录失败的尝试"
      },
      {
        "n": 139,
        "t": "            if (attempt == times) {",
        "c": "已经用完本轮投递次数"
      },
      {
        "n": 140,
        "t": "                eventLog.record(\"MQ\", \"DEAD_LETTER\", msgId + \" 第 \" + attempt + \" 次仍失败 → 模拟入死信\");",
        "c": "记录死信结果供页面观察",
        "hl": "bad"
      },
      {
        "n": 141,
        "t": "                return true;",
        "c": "停止，业务状态保持未生效"
      },
      {
        "n": 142,
        "t": "            }",
        "c": "结束死信判断"
      },
      {
        "n": 143,
        "t": "            eventLog.record(\"MQ\", \"RETRY\", msgId + \" 第 \" + attempt + \" 次处理失败 → 等待重试\");",
        "c": "还有机会，记下本次失败并等待下一次投递",
        "hl": "ok"
      },
      {
        "n": 144,
        "t": "        }",
        "c": "继续下一次失败尝试"
      },
      {
        "n": 145,
        "t": "        return false;",
        "c": "预算未耗尽，可进入正常消费和去重"
      },
      {
        "n": 146,
        "t": "    }",
        "c": "方法结束"
      }
    ]
  },
  "task": {
    "title": "⑤ 异步任务状态机",
    "file": "service/TaskService.java · L48–L71",
    "note": "异步任务的两条硬约束都写进同一个 UPDATE：① 期望的旧状态进 WHERE，重复执行第二次影响行数=0，不会越级；② 终态直接幂等返回，不抛异常。",
    "lines": [
      {
        "n": 48,
        "t": "    /** 任务推进：每一步都把「期望的旧状态」写进 WHERE，重复执行不会越级也不会重复跑 */",
        "c": "方法说明：任务推进必须「可重复调用而不出错」——前端会重试、运维会补跑"
      },
      {
        "n": 49,
        "t": "    public Map<String, Object> run(String taskNo) {",
        "c": "入口：任务号"
      },
      {
        "n": 50,
        "t": "        Map<String, Object> task = findByTaskNo(taskNo);",
        "c": "先查当前任务"
      },
      {
        "n": 51,
        "t": "        if (task == null) {",
        "c": "查不到"
      },
      {
        "n": 52,
        "t": "            throw new BizException(404, \"TASK_NOT_FOUND\", \"任务不存在：\" + taskNo);",
        "c": "404 明确告诉调用方任务号不对"
      },
      {
        "n": 53,
        "t": "        }",
        "c": "分支收口"
      },
      {
        "n": 54,
        "t": "        String status = String.valueOf(task.get(\"status\"));",
        "c": "当前状态决定这一步能推到哪"
      },
      {
        "n": 55,
        "t": "        int rows = 0;",
        "c": "影响行数：1=真的推进了，0=被别人抢先或已终态"
      },
      {
        "n": 56,
        "t": "        String next = status;",
        "c": "记录下一个状态，用于事件文案"
      },
      {
        "n": 57,
        "t": "        if (\"CREATED\".equals(status)) {",
        "c": "第一步：CREATED → RUNNING"
      },
      {
        "n": 58,
        "t": "            rows = jdbc.update(\"UPDATE async_task SET status = 'RUNNING', progress = 50, updated_at = ?\"",
        "c": "同时改状态与进度",
        "hl": "ok"
      },
      {
        "n": 59,
        "t": "                    + \" WHERE task_no = ? AND status = 'CREATED'\", LocalDateTime.now(), taskNo);",
        "c": "WHERE status = CREATED：只有还在初始态才能推进，重复调用第二次影响行数=0",
        "hl": "ok"
      },
      {
        "n": 60,
        "t": "            next = \"RUNNING\";",
        "c": "下一步预期状态"
      },
      {
        "n": 61,
        "t": "        } else if (\"RUNNING\".equals(status)) {",
        "c": "第二步：RUNNING → DONE"
      },
      {
        "n": 62,
        "t": "            rows = jdbc.update(\"UPDATE async_task SET status = 'DONE', progress = 100, updated_at = ?\"",
        "c": "同样带旧状态条件，避免并发下两个线程都跑完",
        "hl": "ok"
      },
      {
        "n": 63,
        "t": "                    + \" WHERE task_no = ? AND status = 'RUNNING'\", LocalDateTime.now(), taskNo);",
        "c": "只有 RUNNING 才能到 DONE，不可能从 CREATED 直接跳终态"
      },
      {
        "n": 64,
        "t": "            next = \"DONE\";",
        "c": "状态机分支收口"
      },
      {
        "n": 65,
        "t": "        }",
        "c": "终态不再匹配任何分支：rows 保持 0，天然幂等"
      },
      {
        "n": 66,
        "t": "        eventLog.record(\"TASK\", rows == 1 ? \"APPLIED\" : \"NOOP\",",
        "c": "记录事件：APPLIED 或 NOOP"
      },
      {
        "n": 67,
        "t": "                rows == 1 ? taskNo + \" 推进到 \" + next : taskNo + \" 已是终态，重复执行被幂等拦下\");",
        "c": "文案区分「推进成功」与「终态重复执行」"
      },
      {
        "n": 68,
        "t": "        Map<String, Object> body = taskResult(rows == 1, findByTaskNo(taskNo));",
        "c": "返回最新任务快照"
      },
      {
        "n": 69,
        "t": "        body.put(\"transitioned\", rows == 1);",
        "c": "transitioned 告诉页面这次有没有真的推进"
      },
      {
        "n": 70,
        "t": "        return body;",
        "c": "返回"
      },
      {
        "n": 71,
        "t": "    }",
        "c": "重复点「推进」不会把任务跑第二遍，也不会报错"
      }
    ]
  },
  "recon": {
    "title": "⑥ T+1 对账",
    "file": "service/ReconcileService.java · L36–L63",
    "note": "对账不是「比总数」，是按单号求差集再逐单比字段：本地多单、渠道多单、金额不一致、状态不一致，四种差异对应四种处理动作（挂账 / 补单 / 调账 / 状态回补），处理过的单留痕后不再重复报。",
    "lines": [
      {
        "n": 36,
        "t": "    /** 对账核心：两边各自成表，按键求差集 → 金额/状态比对 → 输出「差异类型 + 建议动作」 */",
        "c": "方法说明：先求差集，再逐单比字段，一分钱也要能定位到单"
      },
      {
        "n": 37,
        "t": "    public List<Map<String, Object>> diff() {",
        "c": "入口：无参数，读取两边账本做全量比对"
      },
      {
        "n": 38,
        "t": "        Map<String, Map<String, Object>> local = loadLocal();",
        "c": "本地账本（种子单；课堂新建的演示单不参与对账）"
      },
      {
        "n": 39,
        "t": "        Map<String, Map<String, Object>> channel = loadChannel();",
        "c": "渠道账单（T+1 文件落地后的对方账本）"
      },
      {
        "n": 40,
        "t": "        Set<String> handled = new HashSet<>(jdbc.queryForList(\"SELECT order_no FROM recon_handle\", String.class));",
        "c": "已处理过的单号，避免同一差异反复报警"
      },
      {
        "n": 41,
        "t": "        List<Map<String, Object>> diffs = new ArrayList<>();",
        "c": "差异结果集"
      },
      {
        "n": 42,
        "t": "        for (Map.Entry<String, Map<String, Object>> e : local.entrySet()) {",
        "c": "遍历本地每一单"
      },
      {
        "n": 43,
        "t": "            String orderNo = e.getKey();",
        "c": "订单号"
      },
      {
        "n": 44,
        "t": "            Map<String, Object> l = e.getValue();",
        "c": "本地这条记录"
      },
      {
        "n": 45,
        "t": "            if (handled.contains(orderNo)) {",
        "c": "这单已经处理过了？"
      },
      {
        "n": 46,
        "t": "                continue;   // 已人工/自动处理过的差异不再重复报",
        "c": "处理过就跳过"
      },
      {
        "n": 47,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 48,
        "t": "            Map<String, Object> c = channel.get(orderNo);",
        "c": "找渠道侧同号账单"
      },
      {
        "n": 49,
        "t": "            if (c == null) {",
        "c": "渠道没有 = 本地多单（可能重复记账或渠道漏推）",
        "hl": "bad"
      },
      {
        "n": 50,
        "t": "                diffs.add(row(orderNo, \"LOCAL_ONLY\", l, null));",
        "c": "记为 LOCAL_ONLY，处理动作是挂账待人工",
        "hl": "bad"
      },
      {
        "n": 51,
        "t": "            } else if (intOf(l, \"amount\") != intOf(c, \"amount\")) {",
        "c": "两边都有但金额不同 = 金额不一致"
      },
      {
        "n": 52,
        "t": "                diffs.add(row(orderNo, \"AMOUNT_MISMATCH\", l, c));",
        "c": "记为 AMOUNT_MISMATCH，按渠道实收调账",
        "hl": "bad"
      },
      {
        "n": 53,
        "t": "            } else if (!String.valueOf(l.get(\"status\")).equals(String.valueOf(c.get(\"status\")))) {",
        "c": "金额一致但状态不同 = 状态不一致"
      },
      {
        "n": 54,
        "t": "                diffs.add(row(orderNo, \"STATUS_MISMATCH\", l, c));",
        "c": "记为 STATUS_MISMATCH，以渠道为准回补状态",
        "hl": "bad"
      },
      {
        "n": 55,
        "t": "            }",
        "c": "本地这一轮比对结束"
      },
      {
        "n": 56,
        "t": "        }",
        "c": "本地循环收口"
      },
      {
        "n": 57,
        "t": "        for (Map.Entry<String, Map<String, Object>> e : channel.entrySet()) {",
        "c": "再遍历渠道侧，找本地没有的单"
      },
      {
        "n": 58,
        "t": "            if (!local.containsKey(e.getKey()) && !handled.contains(e.getKey())) {",
        "c": "本地没有且没处理过"
      },
      {
        "n": 59,
        "t": "                diffs.add(row(e.getKey(), \"CHANNEL_ONLY\", null, e.getValue()));",
        "c": "渠道多单：本地漏记，处理动作是补单",
        "hl": "bad"
      },
      {
        "n": 60,
        "t": "            }",
        "c": "渠道遍历收口"
      },
      {
        "n": 61,
        "t": "        }",
        "c": "渠道循环收口"
      },
      {
        "n": 62,
        "t": "        return diffs;",
        "c": "返回差异列表给页面"
      },
      {
        "n": 63,
        "t": "    }",
        "c": "差异为 0 才算这一天的账对平"
      }
    ]
  }
};
