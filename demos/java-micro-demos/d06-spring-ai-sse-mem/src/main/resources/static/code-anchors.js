/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "stream": {
    "title": "① SSE 流式编排",
    "file": "service/ChatService.java · L56–L89",
    "note": "流式交互先建立 SSE，再启动模型生成。显式停止或检测到断开时，服务端取消模型订阅。",
    "lines": [
      {
        "n": 56,
        "t": "        // 每个会话只允许一次生成。收到取消信号时撤销上游订阅。",
        "c": "一个会话同一时间只生成一条回答"
      },
      {
        "n": 57,
        "t": "        SseEmitter emitter = new SseEmitter(60_000L);",
        "c": "建立 SSE 连接，设置最长等待时间",
        "hl": "ok"
      },
      {
        "n": 58,
        "t": "        Sinks.One<Boolean> outcome = Sinks.one();",
        "c": "一次性信号用来协调完成和取消"
      },
      {
        "n": 59,
        "t": "        if (activeStreams.putIfAbsent(sessionId, outcome) != null) {",
        "c": "若有生成仍在进行，拒绝重复启动",
        "hl": "bad"
      },
      {
        "n": 60,
        "t": "            throw new BizException(409, \"CHAT_IN_PROGRESS\", \"当前会话还有一条回答正在生成\");",
        "c": "提示发起方等待或先停止"
      },
      {
        "n": 61,
        "t": "        }",
        "c": "结束重复申请检查"
      },
      {
        "n": 62,
        "t": "        emitter.onCompletion(() -> outcome.tryEmitValue(true));",
        "c": "连接完成时释放还在运行的订阅"
      },
      {
        "n": 63,
        "t": "        emitter.onError(error -> outcome.tryEmitValue(true));",
        "c": "检测到连接错误时发出取消信号"
      },
      {
        "n": 64,
        "t": "        emitter.onTimeout(() -> outcome.tryEmitValue(true));",
        "c": "连接等待超时也撤销订阅"
      },
      {
        "n": 65,
        "t": "",
        "c": ""
      },
      {
        "n": 66,
        "t": "        int windowSize = requestedWindow == null ? props.windowSize() : requestedWindow;",
        "c": "根据页面选择确定历史窗口"
      },
      {
        "n": 67,
        "t": "        List<ChatTurn> carried = memory.window(sessionId, windowSize);",
        "c": "取出本次会传给模型的消息"
      },
      {
        "n": 68,
        "t": "        int droppedTurns = memory.dropped(sessionId, windowSize).size();",
        "c": "统计窗口外的历史数量"
      },
      {
        "n": 69,
        "t": "        String traceId = TraceIdHolder.current();",
        "c": "取本请求的追踪编号"
      },
      {
        "n": 70,
        "t": "",
        "c": ""
      },
      {
        "n": 71,
        "t": "        // 在工作线程等待流结束，HTTP 线程释放。每收到一段正文便推给浏览器。",
        "c": "HTTP 入口返回连接，工作线程处理生成"
      },
      {
        "n": 72,
        "t": "        pool.submit(() -> {",
        "c": "把流式等待交给工作线程"
      },
      {
        "n": 73,
        "t": "            long start = System.currentTimeMillis();",
        "c": "记录开始时间以便统计用时"
      },
      {
        "n": 74,
        "t": "            StringBuilder answer = new StringBuilder();",
        "c": "累积模型片段供最终写入"
      },
      {
        "n": 75,
        "t": "            try {",
        "c": "开始本轮生成"
      },
      {
        "n": 76,
        "t": "                emitter.send(SseEmitter.event().name(\"meta\").data(meta(sessionId, windowSize, carried, droppedTurns, traceId),",
        "c": "先通知页面模型与历史窗口"
      },
      {
        "n": 77,
        "t": "                        MediaType.APPLICATION_JSON));",
        "c": "meta 用 JSON 传结构"
      },
      {
        "n": 78,
        "t": "                gateway.stream(new ChatRequest(SYSTEM_PROMPT, carried, message, 600))",
        "c": "网关返回可逐段消费的模型流"
      },
      {
        "n": 79,
        "t": "                    .takeUntilOther(outcome.asMono())",
        "c": "收到取消信号便截断流并取消订阅",
        "hl": "ok"
      },
      {
        "n": 80,
        "t": "                    .doOnNext(token -> {",
        "c": "每个片段单独处理"
      },
      {
        "n": 81,
        "t": "                        answer.append(token);",
        "c": "拼接到本轮答案"
      },
      {
        "n": 82,
        "t": "                        try {",
        "c": "发送时处理连接关闭等情况"
      },
      {
        "n": 83,
        "t": "                            emitter.send(SseEmitter.event().name(\"token\")",
        "c": "给浏览器推 token 事件"
      },
      {
        "n": 84,
        "t": "                                    .data(Map.of(\"t\", token), MediaType.APPLICATION_JSON));",
        "c": "JSON 封装可保留换行"
      },
      {
        "n": 85,
        "t": "                        } catch (IOException | IllegalStateException e) {",
        "c": "写连接失败时走取消"
      },
      {
        "n": 86,
        "t": "                            outcome.tryEmitValue(true);",
        "c": "向上游传递取消信号",
        "hl": "ok"
      },
      {
        "n": 87,
        "t": "                        }",
        "c": "错误分支收尾"
      },
      {
        "n": 88,
        "t": "                    })",
        "c": "单个片段处理完毕"
      },
      {
        "n": 89,
        "t": "                    .blockLast();",
        "c": "工作线程等到本轮终止"
      }
    ]
  },
  "persist": {
    "title": "② 停止与落记忆",
    "file": "service/ChatService.java · L92–L110",
    "note": "完成和停止竞争同一个终止结果。只有正常完成才将问答成对写入记忆。",
    "lines": [
      {
        "n": 92,
        "t": "                boolean completed = outcome.tryEmitValue(false).isSuccess();",
        "c": "尝试把本轮确定为完成",
        "hl": "ok"
      },
      {
        "n": 93,
        "t": "                if (!completed) {",
        "c": "取消已先发生时走中断分支"
      },
      {
        "n": 94,
        "t": "                    eventLog.record(\"CHAT\", \"STOPPED\", \"用户中断，已生成 \" + answer.length() + \" 字，未写入记忆\");",
        "c": "记录中断字数和未写入状态"
      },
      {
        "n": 95,
        "t": "                    activeStreams.remove(sessionId, outcome);",
        "c": "释放会话后允许下一轮生成"
      },
      {
        "n": 96,
        "t": "                    emitter.send(SseEmitter.event().name(\"stopped\")",
        "c": "向浏览器发停止确认",
        "hl": "bad"
      },
      {
        "n": 97,
        "t": "                            .data(Map.of(\"answer\", answer.toString(), \"saved\", false), MediaType.APPLICATION_JSON));",
        "c": "返回半截文本并标注未保存"
      },
      {
        "n": 98,
        "t": "                } else {",
        "c": "进入正常完成分支"
      },
      {
        "n": 99,
        "t": "                    memory.appendRound(sessionId, ChatTurn.user(message), ChatTurn.assistant(answer.toString()));",
        "c": "将一问一答成对写入",
        "hl": "ok"
      },
      {
        "n": 100,
        "t": "                    Map<String, Object> done = new LinkedHashMap<>();",
        "c": "准备给页面的完成信息"
      },
      {
        "n": 101,
        "t": "                    done.put(\"answer\", answer.toString());",
        "c": "回传完整回答"
      },
      {
        "n": 102,
        "t": "                    done.put(\"tokens\", Tokens.estimate(answer.toString()));",
        "c": "添加输出 token 估算"
      },
      {
        "n": 103,
        "t": "                    done.put(\"elapsedMs\", System.currentTimeMillis() - start);",
        "c": "添加总用时"
      },
      {
        "n": 104,
        "t": "                    done.put(\"carriedTurns\", carried.size());",
        "c": "添加本轮实际使用历史条数"
      },
      {
        "n": 105,
        "t": "                    eventLog.record(\"CHAT\", \"APPLIED\", \"第 \" + (carried.size() / 2 + 1) + \" 轮，携带 \"",
        "c": "记录本轮完成事件"
      },
      {
        "n": 106,
        "t": "                            + carried.size() + \" 条历史，回答 \" + answer.length() + \" 字\");",
        "c": "日志包含答案长度"
      },
      {
        "n": 107,
        "t": "                    activeStreams.remove(sessionId, outcome);",
        "c": "完成后释放会话"
      },
      {
        "n": 108,
        "t": "                    emitter.send(SseEmitter.event().name(\"done\").data(done, MediaType.APPLICATION_JSON));",
        "c": "向浏览器发送 done",
        "hl": "ok"
      },
      {
        "n": 109,
        "t": "                }",
        "c": "结果分流结束"
      },
      {
        "n": 110,
        "t": "                emitter.complete();",
        "c": "关闭 SSE"
      }
    ]
  },
  "memory": {
    "title": "③ 多轮记忆滑动窗口",
    "file": "service/MemoryService.java · L38–L48",
    "note": "记忆不是「全存全发」：全量存是为了可追溯，发给模型的只取最近 N 轮。轮数 × 2 是因为一轮对话在库里是「用户 + 助手」两条。",
    "lines": [
      {
        "n": 38,
        "t": "    // 滑动窗口：只保留最近 windowSize 轮（1 轮 = 用户 + 助手两条）",
        "c": "滑动窗口：只保留最近 N 轮，这是发上下文前的最后一道裁剪"
      },
      {
        "n": 39,
        "t": "    public List<ChatTurn> window(String sessionId, int windowSize) {",
        "c": "窗口方法：入参是会话 id 与轮数"
      },
      {
        "n": 40,
        "t": "        List<ChatTurn> all = history(sessionId);",
        "c": "取出全量历史（存储层全量保留，用于审计与回放）"
      },
      {
        "n": 41,
        "t": "        // 一轮对话在库里是两条：用户一条、助手一条，所以保留条数 = 轮数 × 2",
        "c": "一轮 = 用户一条 + 助手一条",
        "hl": "ok"
      },
      {
        "n": 42,
        "t": "        int keep = Math.max(1, windowSize) * 2;",
        "c": "窗口至少 1 轮，避免 0 或负数把上下文清空"
      },
      {
        "n": 43,
        "t": "        if (all.size() <= keep) {",
        "c": "还没超过窗口：全量携带，不做无谓裁剪"
      },
      {
        "n": 44,
        "t": "            return all;                 // 还没超过窗口：全量携带",
        "c": "直接返回全量副本，防止调用方改坏记忆"
      },
      {
        "n": 45,
        "t": "        }",
        "c": "超过窗口：只取最后 keep 条",
        "hl": "ok"
      },
      {
        "n": 46,
        "t": "        // 只取最后 keep 条：更早的历史不再发给模型，token 成本被钉死在上限",
        "c": "subList 取尾部：越早的历史越先被丢掉"
      },
      {
        "n": 47,
        "t": "        return List.copyOf(all.subList(all.size() - keep, all.size()));",
        "c": "成本被钉死在一个上限，不会越聊越贵"
      },
      {
        "n": 48,
        "t": "    }",
        "c": "方法收口：调用方拿到的是只读副本"
      }
    ]
  },
  "extract": {
    "title": "④ 结构化抽取与规则校验",
    "file": "service/ExtractionService.java · L56–L63",
    "note": "模型或 Mock 生成候选字段，服务端用同一套业务规则决定是否复核。",
    "lines": [
      {
        "n": 56,
        "t": "        // 在线时由模型返回 JSON 候选。离线时用固定规则生成可重复的课堂样例。",
        "c": "线上读 JSON 候选，课堂离线时使用固定样例"
      },
      {
        "n": 57,
        "t": "        boolean mock = \"mock\".equals(gateway.mode());",
        "c": "根据当前模型模式选择数据来源"
      },
      {
        "n": 58,
        "t": "        List<Map<String, Object>> fields = mock ? mockFields(type, text) : modelFields(type, text);",
        "c": "拿到字段值和置信度",
        "hl": "ok"
      },
      {
        "n": 59,
        "t": "        fields.forEach(this::validate);",
        "c": "逐个字段检查格式、金额、日期等规则",
        "hl": "ok"
      },
      {
        "n": 60,
        "t": "        // 任一字段需要复核，整单转人工。",
        "c": "任一字段不合格，整单进入复核"
      },
      {
        "n": 61,
        "t": "        List<Map<String, Object>> review = fields.stream()",
        "c": "收集复核记录"
      },
      {
        "n": 62,
        "t": "                .filter(f -> !\"OK\".equals(f.get(\"status\")))",
        "c": "保留所有非 OK 字段",
        "hl": "bad"
      },
      {
        "n": 63,
        "t": "                .toList();",
        "c": "生成复核原因列表"
      }
    ]
  },
  "degrade": {
    "title": "⑤ 超时降级",
    "file": "service/TimeoutDemoService.java · L36–L60",
    "note": "超时阈值来自配置，不是魔法数字。到点就放弃，返回「规则兜底答案 + 降级标识」，HTTP 仍是 200：降级是产品能力，不是服务器错误。",
    "lines": [
      {
        "n": 36,
        "t": "        // 超时阈值从配置来（OPENAI_TIMEOUT_MS），绝不写死在业务代码里",
        "c": "超时阈值来自配置（OPENAI_TIMEOUT_MS），绝不写死在业务代码里",
        "hl": "ok"
      },
      {
        "n": 37,
        "t": "        boolean willTimeout = delayMs > timeoutMs;",
        "c": "先判断会不会超时：模型延迟 > 阈值"
      },
      {
        "n": 38,
        "t": "        if (willTimeout) {",
        "c": "会超时：走降级分支"
      },
      {
        "n": 39,
        "t": "            // 只等到超时点就放弃，不陪模型继续等：HTTP 线程和用户都不该被拖住",
        "c": "只等到超时点，不陪模型继续等"
      },
      {
        "n": 40,
        "t": "            sleep(timeoutMs);",
        "c": "sleep 到阈值就返回，HTTP 线程和用户都不被拖住",
        "hl": "ok"
      },
      {
        "n": 41,
        "t": "            result.put(\"degraded\", true);",
        "c": "degraded=true：前端据此显示黄色提示"
      },
      {
        "n": 42,
        "t": "            result.put(\"fallback\", \"RULE_BASED_ANSWER\");",
        "c": "写明兜底来源，排查时一眼知道答案不是模型给的"
      },
      {
        "n": 43,
        "t": "            result.put(\"bizCode\", \"AI_TIMEOUT_DEGRADED\");",
        "c": "bizCode 给监控用：AI_TIMEOUT_DEGRADED 单独一条告警曲线"
      },
      {
        "n": 44,
        "t": "            result.put(\"answer\", \"【降级回答】模型在 \" + timeoutMs + \"ms 内没有返回，先给你规则兜底结论：\"",
        "c": "降级答案来自规则/缓存，不是编的"
      },
      {
        "n": 45,
        "t": "                    + \"本单合同金额超过 100 万，按制度必须二次复核后才能进入付款流程。\");",
        "c": "这句话在真实项目里就是「命中制度条款」的固定答案"
      },
      {
        "n": 46,
        "t": "            result.put(\"nextStep\", \"已把本次超时计入监控；用户可点「重试」，后台会在熔断窗口后恢复真实模型调用\");",
        "c": "告诉用户下一步：可重试，后台熔断窗口后自动恢复",
        "hl": "ok"
      },
      {
        "n": 47,
        "t": "            eventLog.record(\"AI\", \"DEGRADED\", \"模型延迟 \" + delayMs + \"ms > 超时 \" + timeoutMs + \"ms，已降级为规则答案\");",
        "c": "降级也要留痕：这是容量与稳定性的第一手数据"
      },
      {
        "n": 48,
        "t": "        } else {",
        "c": "未超时：正常返回"
      },
      {
        "n": 49,
        "t": "            sleep(delayMs);",
        "c": "按真实延迟等待，模拟模型耗时"
      },
      {
        "n": 50,
        "t": "            result.put(\"degraded\", false);",
        "c": "degraded=false"
      },
      {
        "n": 51,
        "t": "            result.put(\"fallback\", \"NONE\");",
        "c": "没有走兜底"
      },
      {
        "n": 52,
        "t": "            result.put(\"bizCode\", \"OK\");",
        "c": "业务码 OK"
      },
      {
        "n": 53,
        "t": "            result.put(\"answer\", \"【模型正常返回】本轮耗时 \" + delayMs + \"ms，未超过 \" + timeoutMs + \"ms 阈值。\"",
        "c": "真实项目里这里就是模型原文"
      },
      {
        "n": 54,
        "t": "                    + \"真实项目里这里就是模型原文，超时阈值与重试次数都来自配置中心。\");",
        "c": "阈值、重试次数都应该来自配置中心，方便按模型调"
      },
      {
        "n": 55,
        "t": "            result.put(\"nextStep\", \"无需降级\");",
        "c": "无需降级"
      },
      {
        "n": 56,
        "t": "            eventLog.record(\"AI\", \"APPLIED\", \"模型 \" + delayMs + \"ms 返回，未触发降级\");",
        "c": "正常调用也留痕，便于对比耗时分布"
      },
      {
        "n": 57,
        "t": "        }",
        "c": "分支收口"
      },
      {
        "n": 58,
        "t": "        result.put(\"thresholdMs\", timeoutMs);",
        "c": "收尾：两条路径都回传阈值，页面才能解释「为什么降级」"
      },
      {
        "n": 59,
        "t": "        result.put(\"configuredTimeoutMs\", props.timeoutMs());",
        "c": "配置里的默认阈值，和入参对比，讲清「页面可调、线上固定」"
      },
      {
        "n": 60,
        "t": "        result.put(\"elapsedMs\", System.currentTimeMillis() - start);",
        "c": "实测耗时：降级时应该≈阈值，而不是模型真实延迟"
      }
    ]
  },
  "gateway": {
    "title": "⑥ 模型网关抽象",
    "file": "gateway/OpenAiCompatGateway.java · L61–L80",
    "note": "D6 在线通路用同一个 ChatClient 完成非流式抽取和流式问答。",
    "lines": [
      {
        "n": 61,
        "t": "    @Override",
        "c": "实现网关约定"
      },
      {
        "n": 62,
        "t": "    public String complete(ChatRequest request) {",
        "c": "非流式入口用在结构化抽取"
      },
      {
        "n": 63,
        "t": "        try {",
        "c": "等待模型返回一段完整内容"
      },
      {
        "n": 64,
        "t": "            return client.prompt(prompt(request)).call().content();",
        "c": "请求一次并取正文",
        "hl": "ok"
      },
      {
        "n": 65,
        "t": "        } catch (RuntimeException e) {",
        "c": "统一处理上游异常"
      },
      {
        "n": 66,
        "t": "            if (NestedExceptionUtils.getMostSpecificCause(e) instanceof SocketTimeoutException) {",
        "c": "识别底层读取超时"
      },
      {
        "n": 67,
        "t": "                throw timeout();",
        "c": "转成统一的超时业务码"
      },
      {
        "n": 68,
        "t": "            }",
        "c": "结束超时分支"
      },
      {
        "n": 69,
        "t": "            throw upstreamError();",
        "c": "其他调用失败用统一上游错误"
      },
      {
        "n": 70,
        "t": "        }",
        "c": "异常分支结束"
      },
      {
        "n": 71,
        "t": "    }",
        "c": "非流式入口结束"
      },
      {
        "n": 72,
        "t": "",
        "c": ""
      },
      {
        "n": 73,
        "t": "    @Override",
        "c": "实现网关约定"
      },
      {
        "n": 74,
        "t": "    public Flux<String> stream(ChatRequest request) {",
        "c": "流式入口返回逐个生成的片段"
      },
      {
        "n": 75,
        "t": "        return Flux.defer(() -> client.prompt(prompt(request)).stream().content())",
        "c": "订阅时让 ChatClient 发起请求",
        "hl": "ok"
      },
      {
        "n": 76,
        "t": "                .filter(text -> !text.isEmpty())",
        "c": "跳过空文本事件"
      },
      {
        "n": 77,
        "t": "                .timeout(Duration.ofMillis(props.timeoutMs()))",
        "c": "限制两段之间的等待时间",
        "hl": "bad"
      },
      {
        "n": 78,
        "t": "                .onErrorMap(error -> error instanceof TimeoutException ? timeout() : upstreamError())",
        "c": "把上游状态转换为统一业务码"
      },
      {
        "n": 79,
        "t": "                .switchIfEmpty(Flux.error(new BizException(502, \"AI_EMPTY_RESPONSE\", \"模型未返回正文\")));",
        "c": "没有正文时明确报错"
      },
      {
        "n": 80,
        "t": "    }",
        "c": "流式入口结束"
      }
    ]
  }
};
