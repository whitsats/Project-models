/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "offset": {
    "title": "① OFFSET 深分页",
    "file": "service/QueryService.java · L38–L51",
    "note": "LIMIT 20 OFFSET 1000000 不是「跳过 100 万行」，而是「先按序遍历前 100 万行再丢弃」——翻得越深越慢，且页码越大越不稳（期间有插入会重复/漏行）。",
    "lines": [
      {
        "n": 38,
        "t": "    /** OFFSET 深分页：数据库要先读出前 offset 行再丢掉，翻得越深越慢 */",
        "c": "方法说明：OFFSET 分页的成本随页码线性增长"
      },
      {
        "n": 39,
        "t": "    public Map<String, Object> offsetPage(int page, int size) {",
        "c": "入口：页码 + 每页大小"
      },
      {
        "n": 40,
        "t": "        int offset = (page - 1) * size;",
        "c": "页码换算成偏移量：第 50001 页 × 20 = 1000000"
      },
      {
        "n": 41,
        "t": "        long start = System.nanoTime();",
        "c": "开始计时"
      },
      {
        "n": 42,
        "t": "        List<Map<String, Object>> rows = jdbc.query(",
        "c": "执行查询"
      },
      {
        "n": 43,
        "t": "                \"SELECT id, user_id, action, amount, created_at FROM log_record ORDER BY id LIMIT ? OFFSET ?\",",
        "c": "SQL：LIMIT ? OFFSET ?"
      },
      {
        "n": 44,
        "t": "                (rs, i) -> rowOf(rs), size, offset);",
        "c": "先读出 offset 行再丢弃，翻得越深越慢",
        "hl": "bad"
      },
      {
        "n": 45,
        "t": "        long ms = (System.nanoTime() - start) / 1_000_000;",
        "c": "换算成毫秒"
      },
      {
        "n": 46,
        "t": "        Map<String, Object> body = base(\"offset\", ms, rows);",
        "c": "组装返回体"
      },
      {
        "n": 47,
        "t": "        body.put(\"page\", page);",
        "c": "页码"
      },
      {
        "n": 48,
        "t": "        body.put(\"offset\", offset);",
        "c": "偏移量"
      },
      {
        "n": 49,
        "t": "        body.put(\"scannedHint\", \"先读出 \" + offset + \" 行再丢弃，翻页越深越慢\");",
        "c": "扫描提示：给页面直接展示「丢了行」的成本"
      },
      {
        "n": 50,
        "t": "        return body;",
        "c": "返回"
      },
      {
        "n": 51,
        "t": "    }",
        "c": "方法结束"
      }
    ]
  },
  "keyset": {
    "title": "② 游标（Keyset）分页",
    "file": "service/QueryService.java · L55–L67",
    "note": "游标分页把「第几页」换成「上一页最后一条的 id」：WHERE id > ? ORDER BY id LIMIT 20，走主键索引直接定位，翻到第 50001 页也是同样的耗时。",
    "lines": [
      {
        "n": 55,
        "t": "    /** 游标（Keyset）分页：把「第几页」换成「上一页最后一条 id」，直接走主键定位 */",
        "c": "游标分页：不数「第几页」，只认「从哪之后」"
      },
      {
        "n": 56,
        "t": "    public Map<String, Object> keysetPage(long lastId, int size) {",
        "c": "入口：上一页最后一条 id"
      },
      {
        "n": 57,
        "t": "        long start = System.nanoTime();",
        "c": "开始计时"
      },
      {
        "n": 58,
        "t": "        List<Map<String, Object>> rows = jdbc.query(",
        "c": "执行查询"
      },
      {
        "n": 59,
        "t": "                \"SELECT id, user_id, action, amount, created_at FROM log_record WHERE id > ? ORDER BY id LIMIT ?\",",
        "c": "WHERE id > ? 直接在主键上定位",
        "hl": "ok"
      },
      {
        "n": 60,
        "t": "                (rs, i) -> rowOf(rs), lastId, size);",
        "c": "只读需要的 20 行，不读也不需要丢弃"
      },
      {
        "n": 61,
        "t": "        long ms = (System.nanoTime() - start) / 1_000_000;",
        "c": "换算成毫秒"
      },
      {
        "n": 62,
        "t": "        Map<String, Object> body = base(\"keyset\", ms, rows);",
        "c": "组装返回体（已包含本页 firstId / lastId）"
      },
      {
        "n": 63,
        "t": "        body.put(\"cursorId\", lastId);",
        "c": "记录入参游标 cursorId（不覆盖本页末条 lastId）"
      },
      {
        "n": 64,
        "t": "        body.put(\"nextLastId\", rows.isEmpty() ? null : rows.get(rows.size() - 1).get(\"id\"));",
        "c": "下一页游标：本页最后一条 id"
      },
      {
        "n": 65,
        "t": "        body.put(\"scannedHint\", \"从 id > \" + lastId + \" 直接定位，与翻到第几页无关\");",
        "c": "扫描提示"
      },
      {
        "n": 66,
        "t": "        return body;",
        "c": "返回"
      },
      {
        "n": 67,
        "t": "    }",
        "c": "方法结束"
      }
    ]
  },
  "index": {
    "title": "③ 索引失效",
    "file": "service/QueryService.java · L76–L94",
    "note": "前导 % 的 LIKE 让 B+ 树无法定位起点，只能全表扫描；把条件改成对索引列做范围比较，才能走索引。判断依据不是猜，是执行计划里的扫描方式与实测耗时。",
    "lines": [
      {
        "n": 76,
        "t": "        switch (mode) {",
        "c": "按条件分支选 SQL——演示里用 switch，生产里是不同查询方法"
      },
      {
        "n": 77,
        "t": "            case \"leading-like\" -> {",
        "c": "反例一：前导 % 模糊匹配",
        "hl": "bad"
      },
      {
        "n": 78,
        "t": "                sql = \"SELECT COUNT(*) FROM log_record WHERE action LIKE '%PAY%'\";",
        "c": "SQL 文本"
      },
      {
        "n": 79,
        "t": "                label = \"前导 % 模糊匹配\";",
        "c": "中文标签"
      },
      {
        "n": 80,
        "t": "                hint = \"B+ 树无法定位起点，只能全表扫描\";",
        "c": "为什么慢"
      },
      {
        "n": 81,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 82,
        "t": "            case \"function\" -> {",
        "c": "反例二：对索引列做函数运算",
        "hl": "bad"
      },
      {
        "n": 83,
        "t": "                sql = \"SELECT COUNT(*) FROM log_record WHERE YEAR(created_at) = 2026\";",
        "c": "YEAR(created_at) 让索引列变成表达式"
      },
      {
        "n": 84,
        "t": "                label = \"对索引列做函数运算\";",
        "c": "标签"
      },
      {
        "n": 85,
        "t": "                hint = \"列被函数包住后索引失效，优化方式是改写为范围比较\";",
        "c": "失效原因与改写方向"
      },
      {
        "n": 86,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 87,
        "t": "            case \"indexed-range\" -> {",
        "c": "正例：主键范围查询",
        "hl": "ok"
      },
      {
        "n": 88,
        "t": "                sql = \"SELECT COUNT(*) FROM log_record WHERE id BETWEEN 10000 AND 60000\";",
        "c": "BETWEEN 落在主键有序区间上"
      },
      {
        "n": 89,
        "t": "                label = \"主键范围查询\";",
        "c": "标签"
      },
      {
        "n": 90,
        "t": "                hint = \"范围落在索引上有序区间，直接定位\";",
        "c": "为什么快"
      },
      {
        "n": 91,
        "t": "            }",
        "c": "分支收口"
      },
      {
        "n": 92,
        "t": "            default -> throw new BizException(400, \"BAD_MODE\",",
        "c": "兜底：非法 mode 返 400，不把脏参数传给 SQL"
      },
      {
        "n": 93,
        "t": "                    \"mode 只能是 leading-like / function / indexed-range\");",
        "c": "错误文案"
      },
      {
        "n": 94,
        "t": "        }",
        "c": "switch 结束"
      }
    ]
  },
  "index2": {
    "title": "④ 执行计划与实测",
    "file": "service/QueryService.java · L97–L106",
    "note": "会写 SQL 不等于会看 SQL：同一条 COUNT，全表扫描与索引定位差一个数量级。EXPLAIN 告诉你「扫描方式」，计时告诉你「真实代价」，两个一起看才不会误判。",
    "lines": [
      {
        "n": 97,
        "t": "        long start = System.nanoTime();",
        "c": "开始计时（纳秒）"
      },
      {
        "n": 98,
        "t": "        Integer matched = jdbc.queryForObject(sql, Integer.class);",
        "c": "真正执行 SQL：只取 COUNT，不把大结果集传回应用",
        "hl": "ok"
      },
      {
        "n": 99,
        "t": "        long ms = (System.nanoTime() - start) / 1_000_000;",
        "c": "换算成毫秒"
      },
      {
        "n": 100,
        "t": "        Map<String, Object> body = new LinkedHashMap<>();",
        "c": "组装返回体"
      },
      {
        "n": 101,
        "t": "        body.put(\"mode\", mode);",
        "c": "查询条件"
      },
      {
        "n": 102,
        "t": "        body.put(\"label\", label);",
        "c": "中文标签"
      },
      {
        "n": 103,
        "t": "        body.put(\"hint\", hint);",
        "c": "失效原因"
      },
      {
        "n": 104,
        "t": "        body.put(\"ms\", ms);",
        "c": "实测耗时"
      },
      {
        "n": 105,
        "t": "        body.put(\"matched\", matched == null ? 0 : matched);",
        "c": "命中行数"
      },
      {
        "n": 106,
        "t": "        body.put(\"plan\", explain(sql));",
        "c": "执行计划：走索引还是全表扫描，直接看它",
        "hl": "ok"
      }
    ]
  },
  "export": {
    "title": "⑤ 全量导出（反例）",
    "file": "service/ExportService.java · L124–L134",
    "note": "全量模式把所有结果行保存在 List 中，对象占用随行数增加。页面按每行约 220 字节估算这部分占用，实际 JVM 堆还包含数据库、驱动和缓冲区等开销。",
    "lines": [
      {
        "n": 124,
        "t": "            // 反例：一次把全量装进 List，行数越大，占用越高",
        "c": "反例：一次把全量装进 List"
      },
      {
        "n": 125,
        "t": "            List<Map<String, Object>> all = jdbc.query(",
        "c": "一条 SQL 取回全部行",
        "hl": "bad"
      },
      {
        "n": 126,
        "t": "                    \"SELECT id, user_id, action, amount, created_at FROM log_record ORDER BY id LIMIT ?\",",
        "c": "SQL 不加分批条件，直接 LIMIT total"
      },
      {
        "n": 127,
        "t": "                    (rs, i) -> rowOf(rs), task.total);",
        "c": "把 total 行全部读进内存",
        "hl": "bad"
      },
      {
        "n": 128,
        "t": "            // 按每行对象约 220 字节估算，页面用同一口径对照",
        "c": "每行对象（Map + 5 个值 + 时间戳）约 220 字节，统一换算成 MB 展示"
      },
      {
        "n": 129,
        "t": "            task.peakMb = estimatedRowMb(all.size());",
        "c": "按实际持有的行对象数量计算估算值"
      },
      {
        "n": 130,
        "t": "            int written = 0;",
        "c": "已写行数"
      },
      {
        "n": 131,
        "t": "            for (Map<String, Object> row : all) {",
        "c": "遍历全量再逐行写"
      },
      {
        "n": 132,
        "t": "                writeRow(writer, row);",
        "c": "写一行到 CSV"
      },
      {
        "n": 133,
        "t": "                task.processed = ++written;",
        "c": "更新进度"
      },
      {
        "n": 134,
        "t": "            }",
        "c": "循环结束——所有对象一直驻留到方法返回"
      }
    ]
  },
  "export2": {
    "title": "⑥ 流式分批导出（推荐）",
    "file": "service/ExportService.java · L138–L156",
    "note": "按主键游标分批读取，再逐行写入文件。工作集的行对象占用随批大小变化。下载按文件流返回，写入行数足够且文件关闭后才发布完成状态。",
    "lines": [
      {
        "n": 138,
        "t": "            long lastId = 0;",
        "c": "流式：只持有 5000 行一批"
      },
      {
        "n": 139,
        "t": "            int written = 0;",
        "c": "游标：上一批最后一条 id"
      },
      {
        "n": 140,
        "t": "            while (written < task.total) {",
        "c": "已写行数"
      },
      {
        "n": 141,
        "t": "                int limit = Math.min(STREAM_BATCH, task.total - written);",
        "c": "未写满目标行数就继续"
      },
      {
        "n": 142,
        "t": "                List<Map<String, Object>> rows = jdbc.query(",
        "c": "本批取多少：不超过 5000，也不超剩余量"
      },
      {
        "n": 143,
        "t": "                        \"SELECT id, user_id, action, amount, created_at FROM log_record\"",
        "c": "按 id 游标取一批"
      },
      {
        "n": 144,
        "t": "                                + \" WHERE id > ? ORDER BY id LIMIT ?\",",
        "c": "SQL 片段续行"
      },
      {
        "n": 145,
        "t": "                        (rs, i) -> rowOf(rs), lastId, limit);",
        "c": "WHERE id > ? 走主键，不随页码变慢",
        "hl": "ok"
      },
      {
        "n": 146,
        "t": "                if (rows.isEmpty()) {",
        "c": "没有更多数据"
      },
      {
        "n": 147,
        "t": "                    break;",
        "c": "数据源没有更多行，交给外层核对行数并决定是否失败"
      },
      {
        "n": 148,
        "t": "                }",
        "c": "if 分支收口"
      },
      {
        "n": 149,
        "t": "                for (Map<String, Object> row : rows) {",
        "c": "遍历这一批"
      },
      {
        "n": 150,
        "t": "                    writeRow(writer, row);",
        "c": "写一行"
      },
      {
        "n": 151,
        "t": "                    lastId = ((Number) row.get(\"id\")).longValue();",
        "c": "记住最后一条 id 作为下一批游标"
      },
      {
        "n": 152,
        "t": "                    written++;",
        "c": "计数"
      },
      {
        "n": 153,
        "t": "                }",
        "c": "每批更新一次进度，页面据此画进度条"
      },
      {
        "n": 154,
        "t": "                task.processed = written;              // 每批更新进度，页面据此画进度条",
        "c": "用实际批大小记录持有行对象的最大估算值"
      },
      {
        "n": 155,
        "t": "                task.peakMb = Math.max(task.peakMb, estimatedRowMb(rows.size()));",
        "c": "循环结束"
      },
      {
        "n": 156,
        "t": "            }",
        "c": "整段导出期间只持有一批对象"
      }
    ]
  },
  "task": {
    "title": "⑦ 异步导出任务",
    "file": "service/ExportService.java · L79–L90",
    "note": "百万行导出不能占着 HTTP 线程：提交后立刻返回 taskId，后台线程分批跑，前端轮询进度，HTTP 连接立即释放。",
    "lines": [
      {
        "n": 79,
        "t": "    /** 异步导出：提交后立刻返回 taskId，真正的导出在后台线程里分批跑 */",
        "c": "异步导出：提交即返回"
      },
      {
        "n": 80,
        "t": "    public synchronized Map<String, Object> start(int rows, String mode) {",
        "c": "提交与重置串行分配，避免导出期间清表"
      },
      {
        "n": 81,
        "t": "        queries.requireReady();",
        "c": "种子数据就绪后才能提交"
      },
      {
        "n": 82,
        "t": "        if (rows > queries.count()) {",
        "c": "校验请求行数与可用数据量"
      },
      {
        "n": 83,
        "t": "            throw new BizException(400, \"EXPORT_ROWS_UNAVAILABLE\", \"请求行数超过当前演示数据量\");",
        "c": "数据不足直接返回可读错误",
        "hl": "bad"
      },
      {
        "n": 84,
        "t": "        }",
        "c": "结束行数校验"
      },
      {
        "n": 85,
        "t": "        String id = \"EXP-\" + seq.incrementAndGet();",
        "c": "任务号"
      },
      {
        "n": 86,
        "t": "        ExportTask task = new ExportTask(id, mode, rows);",
        "c": "任务对象（volatile 字段供轮询线程读取）"
      },
      {
        "n": 87,
        "t": "        tasks.put(id, task);",
        "c": "放进注册表，状态接口按 id 查"
      },
      {
        "n": 88,
        "t": "        pool.submit(() -> run(task));",
        "c": "交给后台线程：HTTP 线程立刻释放",
        "hl": "ok"
      },
      {
        "n": 89,
        "t": "        return snapshot(task);",
        "c": "立刻返回快照，前端拿 taskId 轮询"
      },
      {
        "n": 90,
        "t": "    }",
        "c": "方法结束"
      }
    ]
  }
};
