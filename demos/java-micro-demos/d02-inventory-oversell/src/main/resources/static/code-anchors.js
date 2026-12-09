/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "naive": {
    "title": "无锁扣减",
    "file": "service/InventoryService.java · L62–L71",
    "note": "读到库存后再计算新值并写回，中间有并发窗口。多个线程读到同一个库存，就可能覆盖彼此的扣减，导致成功次数超过可售库存。",
    "lines": [
      {
        "n": 62,
        "t": "    public Result deductNaive() {",
        "c": "// 反面教材：先把库存查出来，再在 Java 内存里判断并写回"
      },
      {
        "n": 63,
        "t": "        Integer qty = jdbc.queryForObject(\"SELECT qty FROM stock WHERE id = ?\", Integer.class, skuId);",
        "c": "// ① 查库存：并发线程可能同时读到库存 10",
        "hl": "bad"
      },
      {
        "n": 64,
        "t": "        if (qty == null || qty <= 0) {",
        "c": "// ② 用刚才读到的库存判断够不够",
        "hl": "bad"
      },
      {
        "n": 65,
        "t": "            return Result.SOLD_OUT;",
        "c": "//    没货才拦截；但并发下根本拦不住"
      },
      {
        "n": 66,
        "t": "        }",
        "c": ""
      },
      {
        "n": 67,
        "t": "        sleepQuietly(2); // 放大并发窗口：真实链路里「查询」和「写回」之间还隔着校验、算价、组装订单",
        "c": "// ⚠️ 竞态时间窗：真实业务里这里还有校验、算价、组装订单",
        "hl": "bad"
      },
      {
        "n": 68,
        "t": "        dbWriteCount.incrementAndGet();",
        "c": "// 计一次数据库写请求，和真正卖出几件分别统计",
        "hl": "bad"
      },
      {
        "n": 69,
        "t": "        jdbc.update(\"UPDATE stock SET qty = ? WHERE id = ?\", qty - 1, skuId);",
        "c": "// ③ 如果几个人都读到 10，他们都会写回 9，彼此覆盖扣减",
        "hl": "bad"
      },
      {
        "n": 70,
        "t": "        return Result.SUCCESS;",
        "c": "// 写回后立即返回成功。多个请求可能重复卖出同一件库存",
        "hl": "bad"
      },
      {
        "n": 71,
        "t": "    }",
        "c": ""
      }
    ]
  },
  "condition": {
    "title": "数据库条件更新",
    "file": "service/InventoryService.java · L78–L83",
    "note": "库存大于零和扣减在同一条 UPDATE 里完成。100 个请求都发起写库，只有 10 个请求真的改到了库存行。",
    "lines": [
      {
        "n": 78,
        "t": "    public Result deductByCondition() {",
        "c": "// 正解一（常规并发）：不先查库，直接让数据库一条 SQL 判并扣",
        "hl": "ok"
      },
      {
        "n": 79,
        "t": "        dbWriteCount.incrementAndGet();",
        "c": "// 每个请求都尝试写库。即使实际改了零行，也计一次",
        "hl": "ok"
      },
      {
        "n": 80,
        "t": "        int rows = jdbc.update(",
        "c": "// jdbc.update 返回「这次真正改了几行数据」（100 个并发全会打到这里）",
        "hl": "ok"
      },
      {
        "n": 81,
        "t": "                \"UPDATE stock SET qty = qty - 1, version = version + 1 WHERE id = ? AND qty > 0\", skuId);",
        "c": "// ✅ 核心：把判断塞进 WHERE qty > 0，InnoDB 行锁保证同一行自动排队",
        "hl": "ok"
      },
      {
        "n": 82,
        "t": "        return rows == 1 ? Result.SUCCESS : Result.SOLD_OUT;",
        "c": "// ✅ 改了 1 行 = 抢到了；改了 0 行 = 库存已为 0，直接返回售罄",
        "hl": "ok"
      },
      {
        "n": 83,
        "t": "    }",
        "c": ""
      }
    ]
  },
  "redis": {
    "title": "Redis 预扣",
    "file": "service/InventoryService.java · L30–L37 · service/InventoryService.java · L90–L107",
    "note": "Lua 将读取、检查和扣减合成一个原子操作。售罄请求直接返回。100 人抢 10 件时，预扣仅放行 10 次数据库写请求，落库时仍以条件更新兜底。",
    "lines": [
      {
        "divider": "service/InventoryService.java · L30–L37 · Redis 内原子预扣"
      },
      {
        "n": 30,
        "t": "    private static final String LUA_PREDUCT = \"\"\"",
        "c": "// Redis Lua 脚本：整段一次执行完，中间绝不插队（原子性）"
      },
      {
        "n": 31,
        "t": "            local stock = tonumber(redis.call('get', KEYS[1]))",
        "c": "-- ① 从 Redis 内存读当前库存（KEYS[1] = demo:stock:1）",
        "hl": "ok"
      },
      {
        "n": 32,
        "t": "            if stock and stock > 0 then",
        "c": "-- ② 判断库存是否 > 0",
        "hl": "ok"
      },
      {
        "n": 33,
        "t": "                redis.call('decr', KEYS[1])",
        "c": "-- 够一件就立即减一件",
        "hl": "ok"
      },
      {
        "n": 34,
        "t": "                return 1",
        "c": "-- 返回 1，Java 将该请求放行到数据库",
        "hl": "ok"
      },
      {
        "n": 35,
        "t": "            end",
        "c": "-- 结束库存充足的分支"
      },
      {
        "n": 36,
        "t": "            return 0",
        "c": "-- 返回 0，表示已售罄",
        "hl": "ok"
      },
      {
        "n": 37,
        "t": "            \"\"\";",
        "c": ""
      },
      {
        "divider": "service/InventoryService.java · L90–L107 · 放行后条件写库"
      },
      {
        "n": 93,
        "t": "            ok = redis.execute(PREDUCT_SCRIPT, List.of(stockKey));",
        "c": "// 执行预扣脚本，返回本次有没有抢到库存",
        "hl": "ok"
      },
      {
        "n": 99,
        "t": "        if (ok == null || ok == 0L) {",
        "c": "// 未抢到库存就进入售罄分支",
        "hl": "ok"
      },
      {
        "n": 100,
        "t": "            return Result.SOLD_OUT;",
        "c": "// 这里直接返回，售罄流量无需打到数据库",
        "hl": "ok"
      },
      {
        "n": 103,
        "t": "        dbWriteCount.incrementAndGet();",
        "c": "// 直到预扣成功才计一次数据库写请求",
        "hl": "ok"
      },
      {
        "n": 104,
        "t": "        int rows = jdbc.update(",
        "c": "// 准备发起数据库条件更新",
        "hl": "ok"
      },
      {
        "n": 105,
        "t": "                \"UPDATE stock SET qty = qty - 1, version = version + 1 WHERE id = ? AND qty > 0\", skuId);",
        "c": "// 数据库再检查一次剩余库存，兜底避免扣成负数",
        "hl": "ok"
      },
      {
        "n": 106,
        "t": "        return rows == 1 ? Result.SUCCESS : Result.SOLD_OUT;",
        "c": "//    按 DB 真实更新行数返回最终结果（生产中落库失败走补偿/对账）"
      }
    ]
  }
};
