/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "registry": {
    "title": "① 工具注册与参数合同",
    "file": "mcp/McpServer.java · L36–L56",
    "note": "工具不是「模型想调什么就调什么」：服务端先注册一份带安全标记的清单（只读 / 已启用）与参数合同，模型只能在清单里选。写操作注册在案但 readOnly=false，危险操作连 enabled 都是 false。",
    "lines": [
      {
        "n": 36,
        "t": "    private void registerTools() {",
        "c": "工具注册表：进程启动时一次性建好，运行期只读"
      },
      {
        "n": 37,
        "t": "        // 每个工具 = 名字 + 说明 + 入参 Schema + 两个安全标记（只读 / 已启用）",
        "c": "每个工具 = 名字 + 说明 + 入参 Schema + 两个安全标记"
      },
      {
        "n": 38,
        "t": "        specs.put(\"query_order\", new ToolSpec(\"query_order\", \"查订单\",",
        "c": "查订单：模型能看到的第一个只读工具",
        "hl": "ok"
      },
      {
        "n": 39,
        "t": "                \"按订单号查询订单状态、金额与下单人（只读）\", true, true,",
        "c": "说明里写清「只读」，模型据此判断能不能用来改数据"
      },
      {
        "n": 40,
        "t": "                List.of(new ArgSpec(\"orderId\", \"string\", true, \"^A\\\\d{4}$\", \"订单号，形如 A1001\"))));",
        "c": "入参自带正则：订单号必须是 A + 四位数字"
      },
      {
        "n": 41,
        "t": "        specs.put(\"query_inventory\", new ToolSpec(\"query_inventory\", \"查库存\",",
        "c": "查库存：同一套规格，只换参数名与正则"
      },
      {
        "n": 42,
        "t": "                \"按 SKU 查询可售库存与预占数量（只读）\", true, true,",
        "c": "说明同样标注只读"
      },
      {
        "n": 43,
        "t": "                List.of(new ArgSpec(\"sku\", \"string\", true, \"^SKU-\\\\d{1,3}$\", \"商品编码，形如 SKU-1\"))));",
        "c": "SKU 形如 SKU-1，正则限制字符集与长度"
      },
      {
        "n": 44,
        "t": "        specs.put(\"query_approval\", new ToolSpec(\"query_approval\", \"查审批单\",",
        "c": "查审批单：三张业务表对应三个工具"
      },
      {
        "n": 45,
        "t": "                \"按审批单号查询类型、申请人、状态与金额（只读）\", true, true,",
        "c": "说明写清返回哪些字段，减少模型乱猜"
      },
      {
        "n": 46,
        "t": "                List.of(new ArgSpec(\"approvalId\", \"string\", true, \"^AP-\\\\d{4}$\", \"审批单号，形如 AP-9001\"))));",
        "c": "审批单号 AP + 四位数字"
      },
      {
        "n": 47,
        "t": "        // 写操作：注册在案但 readOnly=false —— 模型即使请求也一定被拦",
        "c": "写操作：注册在案但 readOnly=false",
        "hl": "bad"
      },
      {
        "n": 48,
        "t": "        specs.put(\"update_order_amount\", new ToolSpec(\"update_order_amount\", \"改订单金额\",",
        "c": "改金额工具：模型很可能真会选中它"
      },
      {
        "n": 49,
        "t": "                \"修改订单应付金额（写操作，演示环境强制拦截）\", false, true,",
        "c": "false/true 两个标记：不是只读、但已启用"
      },
      {
        "n": 50,
        "t": "                List.of(new ArgSpec(\"orderId\", \"string\", true, \"^A\\\\d{4}$\", \"订单号\"),",
        "c": "参数校验照样齐全：先过 Schema，再谈拦截"
      },
      {
        "n": 51,
        "t": "                        new ArgSpec(\"amount\", \"number\", true, null, \"新金额（元）\"))));",
        "c": "金额是 number 类型，服务端还会再验一次格式"
      },
      {
        "n": 52,
        "t": "        // 危险操作：enabled=false，连 tools/list 都不出现",
        "c": "危险操作：readOnly 与 enabled 都设为 false",
        "hl": "bad"
      },
      {
        "n": 53,
        "t": "        specs.put(\"delete_order\", new ToolSpec(\"delete_order\", \"删除订单\",",
        "c": "删除订单：模型连看都看不到这个工具"
      },
      {
        "n": 54,
        "t": "                \"删除订单（危险写操作，未开放）\", false, false,",
        "c": "说明里写明「未开放」，课上不用额外解释"
      },
      {
        "n": 55,
        "t": "                List.of(new ArgSpec(\"orderId\", \"string\", true, \"^A\\\\d{4}$\", \"订单号\"))));",
        "c": "参数仍然定义好：万一被硬编调用，依然先校验"
      },
      {
        "n": 56,
        "t": "    }",
        "c": "注册结束：这 5 个工具就是全部对外能力"
      }
    ]
  },
  "decide": {
    "title": "② 模型选工具（决策器）",
    "file": "ai/OpenAiToolDecider.java · L68–L97",
    "note": "在线用 Spring AI 选工具，并先从 MCP 读取公开列表。离线 Mock 产生同样的决定，后续共用服务端闸门。",
    "lines": [
      {
        "n": 68,
        "t": "    @Override",
        "c": "实现决策器接口"
      },
      {
        "n": 69,
        "t": "    @SuppressWarnings(\"unchecked\")",
        "c": "固定的工具描述读成 JSON 对象"
      },
      {
        "n": 70,
        "t": "    public Decision decide(String question) {",
        "c": "按用户问题发起工具选择"
      },
      {
        "n": 71,
        "t": "        var tools = mcp.listTools().stream().map(tool -> new OpenAiApi.FunctionTool(",
        "c": "经 MCP 发现模型允许看到的工具",
        "hl": "ok"
      },
      {
        "n": 72,
        "t": "                new OpenAiApi.FunctionTool.Function((String) tool.get(\"description\"),",
        "c": "工具同时携带说明"
      },
      {
        "n": 73,
        "t": "                        (String) tool.get(\"name\"), (Map<String, Object>) tool.get(\"inputSchema\"), false))).toList();",
        "c": "附上工具名与服务端发布的 Schema"
      },
      {
        "n": 74,
        "t": "        var options = OpenAiChatOptions.builder().tools(tools)",
        "c": "为本轮模型配置函数列表"
      },
      {
        "n": 75,
        "t": "                .internalToolExecutionEnabled(false).parallelToolCalls(false).toolChoice(\"auto\").build();",
        "c": "模型只提出调用，由业务显式执行",
        "hl": "ok"
      },
      {
        "n": 76,
        "t": "        AssistantMessage proposal = call(new Prompt(List.of(new SystemMessage(SYSTEM), new UserMessage(question)), options));",
        "c": "通过 ChatClient 拿到模型原始提议"
      },
      {
        "n": 77,
        "t": "        if (!proposal.hasToolCalls()) {",
        "c": "模型没有选工具"
      },
      {
        "n": 78,
        "t": "            return Decision.none(\"模型没有选择只读工具\");",
        "c": "返回显式无匹配状态"
      },
      {
        "n": 79,
        "t": "        }",
        "c": "结束无匹配分支"
      },
      {
        "n": 80,
        "t": "        if (proposal.getToolCalls().size() != 1) {",
        "c": "课堂链路一次只处理一条调用"
      },
      {
        "n": 81,
        "t": "            throw badModelOutput();",
        "c": "无法可靠回填时报告模型格式错误"
      },
      {
        "n": 82,
        "t": "        }",
        "c": "结束多调用校验"
      },
      {
        "n": 83,
        "t": "        var selected = proposal.getToolCalls().getFirst();",
        "c": "拿到唯一的 tool call"
      },
      {
        "n": 84,
        "t": "        if (selected.id() == null || selected.id().isBlank() || selected.name() == null || selected.name().isBlank()",
        "c": "工具调用必须有 ID 与名称",
        "hl": "bad"
      },
      {
        "n": 85,
        "t": "                || selected.arguments() == null || selected.arguments().isBlank()) {",
        "c": "也必须给出可解析的参数"
      },
      {
        "n": 86,
        "t": "            throw badModelOutput();",
        "c": "缺字段时报告模型格式错误"
      },
      {
        "n": 87,
        "t": "        }",
        "c": "结束工具调用字段检查"
      },
      {
        "n": 88,
        "t": "        try {",
        "c": "开始解析参数"
      },
      {
        "n": 89,
        "t": "            var args = json.readValue(selected.arguments(), new TypeReference<Map<String, Object>>() {});",
        "c": "参数按原始 JSON 类型解析"
      },
      {
        "n": 90,
        "t": "            if (args == null) {",
        "c": "参数不能是 JSON null"
      },
      {
        "n": 91,
        "t": "                throw badModelOutput();",
        "c": "空参数结构视为格式异常"
      },
      {
        "n": 92,
        "t": "            }",
        "c": "结束空值检查"
      },
      {
        "n": 93,
        "t": "            return new Decision(selected.name(), args, \"Spring AI 收到一条工具调用\", proposal);",
        "c": "保留提议供第二轮回填 tool_call_id",
        "hl": "ok"
      },
      {
        "n": 94,
        "t": "        } catch (JsonProcessingException e) {",
        "c": "自行处理坏 JSON"
      },
      {
        "n": 95,
        "t": "            throw badModelOutput();",
        "c": "返回模型输出格式错误"
      },
      {
        "n": 96,
        "t": "        }",
        "c": "解析分支结束"
      },
      {
        "n": 97,
        "t": "    }",
        "c": "选工具阶段结束"
      }
    ]
  },
  "schema": {
    "title": "③ Schema 参数校验",
    "file": "mcp/McpServer.java · L170–L199",
    "note": "对照工具发布的 Schema 检查未知字段、必填项、JSON 类型和格式。参数校验通过后再进入白名单。",
    "lines": [
      {
        "n": 170,
        "t": "        // 模型给的参数一律不可信：先按工具自己的合同逐项校验，不合格直接拒绝执行",
        "c": "参数必须按服务端合同逐项校验"
      },
      {
        "n": 171,
        "t": "        List<String> problems = new ArrayList<>();",
        "c": "把发现的参数问题集中在一起"
      },
      {
        "n": 172,
        "t": "        var declared = spec.args().stream().map(ArgSpec::name).toList();",
        "c": "取出所有声明字段"
      },
      {
        "n": 173,
        "t": "        if (!declared.containsAll(args.keySet())) {",
        "c": "核对实参是否只包含声明字段",
        "hl": "bad"
      },
      {
        "n": 174,
        "t": "            problems.add(\"包含 Schema 未声明的参数\");",
        "c": "未知字段会导致校验失败"
      },
      {
        "n": 175,
        "t": "        }",
        "c": "结束未知字段分支"
      },
      {
        "n": 176,
        "t": "        for (ArgSpec arg : spec.args()) {",
        "c": "遍历每条参数规则"
      },
      {
        "n": 177,
        "t": "            Object raw = args.get(arg.name());",
        "c": "拿到实参原始 JSON 值"
      },
      {
        "n": 178,
        "t": "            boolean missing = raw == null || String.valueOf(raw).isBlank();",
        "c": "null 或空白视为未填"
      },
      {
        "n": 179,
        "t": "            if (arg.required() && missing) {",
        "c": "检查必填字段"
      },
      {
        "n": 180,
        "t": "                problems.add(\"缺少必填参数 \" + arg.name());",
        "c": "记录缺少哪个字段"
      },
      {
        "n": 181,
        "t": "                continue;",
        "c": "继续检查其他字段"
      },
      {
        "n": 182,
        "t": "            }",
        "c": "结束必填分支"
      },
      {
        "n": 183,
        "t": "            if (missing) {",
        "c": "可选字段没有传入"
      },
      {
        "n": 184,
        "t": "                continue;",
        "c": "无值时跳过后续检查"
      },
      {
        "n": 185,
        "t": "            }",
        "c": "结束可选分支"
      },
      {
        "n": 186,
        "t": "            if (\"number\".equals(arg.type()) && !(raw instanceof Number)) {",
        "c": "数字字段要求 JSON 数字类型",
        "hl": "bad"
      },
      {
        "n": 187,
        "t": "                problems.add(\"参数 \" + arg.name() + \" 必须是 JSON 数字\");",
        "c": "字符串数字会被拒绝"
      },
      {
        "n": 188,
        "t": "            } else if (\"string\".equals(arg.type()) && !(raw instanceof String)) {",
        "c": "文本字段要求 JSON 字符串",
        "hl": "bad"
      },
      {
        "n": 189,
        "t": "                problems.add(\"参数 \" + arg.name() + \" 必须是 JSON 字符串\");",
        "c": "其他 JSON 类型会被拒绝"
      },
      {
        "n": 190,
        "t": "            } else if (arg.pattern() != null && !((String) raw).matches(arg.pattern())) {",
        "c": "对编号类字段检查业务格式"
      },
      {
        "n": 191,
        "t": "                problems.add(\"参数 \" + arg.name() + \" 不符合格式 \" + arg.pattern());",
        "c": "记录具体格式问题"
      },
      {
        "n": 192,
        "t": "            }",
        "c": "本字段检查结束"
      },
      {
        "n": 193,
        "t": "        }",
        "c": "参数遍历结束"
      },
      {
        "n": 194,
        "t": "        if (!problems.isEmpty()) {",
        "c": "只要有一个问题就拒绝",
        "hl": "bad"
      },
      {
        "n": 195,
        "t": "            trace.add(step(\"SCHEMA\", \"BLOCKED\", String.join(\"；\", problems)));",
        "c": "记录 Schema 拦截轨迹"
      },
      {
        "n": 196,
        "t": "            return frame(id, null, rpcError(-32602, \"BAD_TOOL_ARGS\", String.join(\"；\", problems),",
        "c": "返回 BAD_TOOL_ARGS"
      },
      {
        "n": 197,
        "t": "                    400, \"SCHEMA\", trace));",
        "c": "应用层会使用 HTTP 400"
      },
      {
        "n": 198,
        "t": "        }",
        "c": "拒绝分支结束"
      },
      {
        "n": 199,
        "t": "        trace.add(step(\"SCHEMA\", \"OK\", \"参数通过 JSON Schema 校验：\" + args));",
        "c": "参数合格才进入下一道闸门",
        "hl": "ok"
      }
    ]
  },
  "gate": {
    "title": "④ 只读白名单与写操作隔离",
    "file": "mcp/McpServer.java · L203–L214",
    "note": "白名单按「工具种类」判定，不看提问语气。写操作无论模型怎么说、参数多合法，都在这一层被拦：TOOL_NOT_ALLOWED 是「没开放」，WRITE_BLOCKED 是「开放了也不许改数据」。",
    "lines": [
      {
        "n": 203,
        "t": "        // 白名单是「按工具种类」而不是「按提问语气」：写操作无论模型怎么说都不执行",
        "c": "白名单按「工具种类」判定，不看提问语气"
      },
      {
        "n": 204,
        "t": "        if (!spec.enabled()) {",
        "c": "工具本身没开放：连执行入口都不给",
        "hl": "bad"
      },
      {
        "n": 205,
        "t": "            trace.add(step(\"WHITELIST\", \"BLOCKED\", \"工具未开放：\" + spec.name()));",
        "c": "留下拦截轨迹，页面能指着看"
      },
      {
        "n": 206,
        "t": "            return frame(id, null, rpcError(-32602, \"TOOL_NOT_ALLOWED\",",
        "c": "TOOL_NOT_ALLOWED：这类工具模型根本不该看到"
      },
      {
        "n": 207,
        "t": "                    \"工具 \" + spec.name() + \" 未开放，强制拦截\", 403, \"WHITELIST\", trace));",
        "c": "403 而不是 500：拒绝是设计好的结果"
      },
      {
        "n": 208,
        "t": "        }",
        "c": "未开放分支收口"
      },
      {
        "n": 209,
        "t": "        if (!spec.readOnly()) {",
        "c": "已开放但是写操作：同样是拒绝"
      },
      {
        "n": 210,
        "t": "            trace.add(step(\"WHITELIST\", \"BLOCKED\", \"写操作强制拦截：\" + spec.name()));",
        "c": "留下写操作拦截轨迹"
      },
      {
        "n": 211,
        "t": "            return frame(id, null, rpcError(-32602, \"WRITE_BLOCKED\",",
        "c": "WRITE_BLOCKED：语义上区别于「工具不存在」",
        "hl": "bad"
      },
      {
        "n": 212,
        "t": "                    \"工具 \" + spec.name() + \" 是写操作，演示环境禁止模型直接改数据\", 403, \"WHITELIST\", trace));",
        "c": "写明原因，便于排查模型为什么总想改数据"
      },
      {
        "n": 213,
        "t": "        }",
        "c": "写操作分支收口"
      },
      {
        "n": 214,
        "t": "        trace.add(step(\"WHITELIST\", \"OK\", \"只读白名单命中：\" + spec.name()));",
        "c": "走到这里才是「只读 + 已启用」，允许执行",
        "hl": "ok"
      }
    ]
  },
  "frame": {
    "title": "⑤ MCP 客户端与协议帧",
    "file": "mcp/McpClient.java · L43–L63",
    "note": "MCP 客户端完成版本协商和 initialized 通知，再通过本机 /mcp 发送 tools/call，页面显示原始请求和响应。",
    "lines": [
      {
        "n": 43,
        "t": "    public CallResult callTool(String name, Map<String, Object> arguments) {",
        "c": "开始一次工具请求"
      },
      {
        "n": 44,
        "t": "        connect();",
        "c": "首次请求前完成握手",
        "hl": "ok"
      },
      {
        "n": 45,
        "t": "        // JSON-RPC 的 id 串起请求与响应，工具名称和参数留在 params。",
        "c": "请求与响应通过 JSON-RPC id 对齐"
      },
      {
        "n": 46,
        "t": "        var exchange = exchange(\"tools/call\", Map.of(\"name\", name, \"arguments\", arguments), protocolVersion);",
        "c": "使用协商版本发真实 HTTP 请求",
        "hl": "ok"
      },
      {
        "n": 47,
        "t": "        var response = exchange.decoded();",
        "c": "解析 MCP 应答"
      },
      {
        "n": 48,
        "t": "        if (response.get(\"error\") instanceof Map<?, ?> rawError) {",
        "c": "区分协议错误和成功结果",
        "hl": "bad"
      },
      {
        "n": 49,
        "t": "            var error = asMap(rawError);",
        "c": "读取标准 JSON-RPC 错误"
      },
      {
        "n": 50,
        "t": "            var data = asMap(error.get(\"data\"));",
        "c": "错误扩展数据包含教学轨迹"
      },
      {
        "n": 51,
        "t": "            return new CallResult(false, String.valueOf(data.getOrDefault(\"bizCode\", \"TOOL_ERROR\")),",
        "c": "组装应用层失败结果"
      },
      {
        "n": 52,
        "t": "                    String.valueOf(error.getOrDefault(\"message\", \"工具调用失败\")),",
        "c": "保留服务端错误说明"
      },
      {
        "n": 53,
        "t": "                    data.get(\"status\") instanceof Number n ? n.intValue() : 400,",
        "c": "把错误映射到页面 HTTP 状态"
      },
      {
        "n": 54,
        "t": "                    asTrace(data.get(\"trace\")), Map.of(), exchange.request(), exchange.response());",
        "c": "连同原始两帧返回"
      },
      {
        "n": 55,
        "t": "        }",
        "c": "结束错误分支"
      },
      {
        "n": 56,
        "t": "        var result = asMap(response.get(\"result\"));",
        "c": "读取工具结果"
      },
      {
        "n": 57,
        "t": "        if (result.isEmpty() || Boolean.TRUE.equals(result.get(\"isError\"))) {",
        "c": "检查是否取得有效结果"
      },
      {
        "n": 58,
        "t": "            throw transportError();",
        "c": "无有效结果时报告服务异常"
      },
      {
        "n": 59,
        "t": "        }",
        "c": "结束结果检查"
      },
      {
        "n": 60,
        "t": "        var meta = asMap(result.get(\"_meta\"));",
        "c": "读取包含教学轨迹的元数据",
        "hl": "ok"
      },
      {
        "n": 61,
        "t": "        return new CallResult(true, \"OK\", \"ok\", 200, asTrace(meta.get(\"demoTrace\")),",
        "c": "返回成功与按步记录"
      },
      {
        "n": 62,
        "t": "                asMap(result.get(\"structuredContent\")), exchange.request(), exchange.response());",
        "c": "结构化数据和协议帧都回给调用方"
      },
      {
        "n": 63,
        "t": "    }",
        "c": "完成本次调用"
      }
    ]
  },
  "ask": {
    "title": "⑥ 五步编排与结果回填",
    "file": "service/ToolAgentService.java · L35–L71",
    "note": "编排层只负责把五步串起来：意图 →（Schema、白名单、执行都在服务端）→ 回填。被拦截时用真实 4xx 返回，但轨迹照样带回去——这是「可解释的拒绝」。",
    "lines": [
      {
        "n": 35,
        "t": "    public AskOutcome ask(String question) {",
        "c": "编排入口：一句话进去，一条可讲解的轨迹出来"
      },
      {
        "n": 36,
        "t": "        List<Map<String, Object>> trace = new ArrayList<>();",
        "c": "轨迹是本 Demo 的核心产物，一步步攒"
      },
      {
        "n": 37,
        "t": "        Decision decision = decider.decide(question);",
        "c": "第一步：让模型或规则给出工具提议"
      },
      {
        "n": 38,
        "t": "        if (!decision.matched()) {",
        "c": "一个工具都没匹配上"
      },
      {
        "n": 39,
        "t": "            trace.add(step(\"INTENT\", \"BLOCKED\", \"没有匹配到只读工具：\" + decision.reason()));",
        "c": "轨迹记录「意图阶段被拦」——不是错误，是能力边界"
      },
      {
        "n": 40,
        "t": "            Map<String, Object> data = envelope(question, trace);",
        "c": "组装统一返回结构"
      },
      {
        "n": 41,
        "t": "            data.put(\"answer\", \"这个问题没有可用的只读工具，我不会凭空给出业务数据。\");",
        "c": "明确告诉用户「没有可用工具」，不编数据"
      },
      {
        "n": 42,
        "t": "            eventLog.record(\"ASK\", \"NO_TOOL_MATCH\", question);",
        "c": "事件时间线留痕，便于课后复盘"
      },
      {
        "n": 43,
        "t": "            return new AskOutcome(200, \"NO_TOOL_MATCH\", \"没有匹配到工具\", data);",
        "c": "HTTP 200 + bizCode：这是正常的业务结果"
      },
      {
        "n": 44,
        "t": "        }",
        "c": "未命中分支收口"
      },
      {
        "n": 45,
        "t": "        trace.add(step(\"INTENT\", \"OK\", \"模型选择 \" + decision.tool() + \"，参数 \"",
        "c": "命中：轨迹记录工具名与参数"
      },
      {
        "n": 46,
        "t": "                + decision.arguments() + \"（\" + decider.mode() + \" 决策器）\"));",
        "c": "括号里标注决策器来源（mock / openai）"
      },
      {
        "n": 47,
        "t": "",
        "c": "空行：意图阶段结束"
      },
      {
        "n": 48,
        "t": "        // 工具选择只是「提议」：能不能执行由 MCP 服务端按 Schema 与白名单裁决",
        "c": "工具选择只是「提议」，执行权在服务端",
        "hl": "ok"
      },
      {
        "n": 49,
        "t": "        McpClient.CallResult result = client.callTool(decision.tool(), decision.arguments());",
        "c": "真正发出 tools/call：Schema 与白名单都在服务端",
        "hl": "ok"
      },
      {
        "n": 50,
        "t": "        trace.addAll(result.trace());",
        "c": "把服务端轨迹接在意图后面，形成完整五步"
      },
      {
        "n": 51,
        "t": "",
        "c": "空行：执行阶段结束"
      },
      {
        "n": 52,
        "t": "        Map<String, Object> data = envelope(question, trace);",
        "c": "组装返回结构（问题、模式、轨迹、阶段顺序）"
      },
      {
        "n": 53,
        "t": "        data.put(\"tool\", decision.tool());",
        "c": "本次选中的工具"
      },
      {
        "n": 54,
        "t": "        data.put(\"arguments\", decision.arguments());",
        "c": "模型给出的参数，原样展示给页面"
      },
      {
        "n": 55,
        "t": "        data.put(\"frames\", Map.of(\"request\", result.requestFrame(), \"response\", result.responseFrame()));",
        "c": "两帧协议原样回传，讲协议时对照"
      },
      {
        "n": 56,
        "t": "",
        "c": "空行：进入结果判定"
      },
      {
        "n": 57,
        "t": "        if (!result.ok()) {",
        "c": "工具被拦截（Schema 或白名单）",
        "hl": "bad"
      },
      {
        "n": 58,
        "t": "            // 被拦截不是服务器故障：4xx + bizCode，轨迹照样回传，页面照着讲",
        "c": "拦截不是服务器故障：4xx + bizCode"
      },
      {
        "n": 59,
        "t": "            data.put(\"answer\", \"工具调用被拦截：\" + result.message());",
        "c": "给用户一句可读的解释"
      },
      {
        "n": 60,
        "t": "            data.put(\"blocked\", true);",
        "c": "标记 blocked，页面据此显示红色"
      },
      {
        "n": 61,
        "t": "            eventLog.record(\"ASK\", result.bizCode(), question);",
        "c": "事件时间线记下业务码"
      },
      {
        "n": 62,
        "t": "            return new AskOutcome(result.status(), result.bizCode(), result.message(), data);",
        "c": "用真实 HTTP 状态返回，前端照着展示"
      },
      {
        "n": 63,
        "t": "        }",
        "c": "拦截分支收口"
      },
      {
        "n": 64,
        "t": "        String answer = decider.answer(question, decision, result.data());",
        "c": "工具成功：把结构化结果说成人话"
      },
      {
        "n": 65,
        "t": "        trace.add(step(\"ANSWER\", \"OK\", \"基于工具结果回填作答（\" + decider.mode() + \"）\"));",
        "c": "轨迹补上最后一步 ANSWER"
      },
      {
        "n": 66,
        "t": "        data.put(\"toolResult\", result.data());",
        "c": "结构化结果也返回，前端可自行渲染"
      },
      {
        "n": 67,
        "t": "        data.put(\"answer\", answer);",
        "c": "最终回答只依据工具结果"
      },
      {
        "n": 68,
        "t": "        data.put(\"blocked\", false);",
        "c": "标记未拦截"
      },
      {
        "n": 69,
        "t": "        eventLog.record(\"ASK\", \"OK\", question + \" → \" + decision.tool());",
        "c": "事件时间线记成功"
      },
      {
        "n": 70,
        "t": "        return new AskOutcome(200, \"OK\", \"ok\", data);",
        "c": "正常返回 200"
      },
      {
        "n": 71,
        "t": "    }",
        "c": "编排结束：五步轨迹齐全"
      }
    ]
  }
};
