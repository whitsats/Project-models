#!/usr/bin/env python3
"""D1 审批接口回归脚本（M1 §4）。

用法：
  1) 先启动 D1：java -jar demos/java-micro-demos/d01-approval-acl/target/d01-approval-acl.jar
  2) 连续跑两轮（脚本每轮开头自动 POST /api/reset）：
       python demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py
       python demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py

逐例核对四件事：HTTP 状态码、响应 bizCode、单据状态、审计记录。
只有全部通过才返回退出码 0；两轮输出应逐行一致。
"""

import json
import sys
import urllib.error
import urllib.request

BASE = "http://127.0.0.1:18081"
JSON_CT = {"Content-Type": "application/json"}
results = []


def call(method, path, headers=None, body=None, raw=None):
    """发请求；非 2xx 也从响应体里取 bizCode（统一壳不会返回空体）。"""
    data = raw if raw is not None else (
        json.dumps(body).encode() if body is not None else None)
    req = urllib.request.Request(BASE + path, data=data, method=method,
                                 headers=headers or {})
    try:
        with urllib.request.urlopen(req) as resp:
            return resp.status, json.loads(resp.read().decode() or "{}")
    except urllib.error.HTTPError as err:
        text = err.read().decode()
        try:
            return err.code, json.loads(text)
        except json.JSONDecodeError:
            return err.code, {"bizCode": "NON_JSON", "message": text[:80]}


def visible_ids(user):
    """列表接口自带行级权限：不同身份看到不同行，这是真实行为。"""
    _, payload = call("GET", "/api/tickets", {"X-User-Id": user})
    return [t["id"] for t in payload.get("data") or []]


def status_of(ticket_id, user):
    _, payload = call("GET", "/api/tickets", {"X-User-Id": user})
    hit = [t for t in payload.get("data") or [] if t["id"] == ticket_id]
    return hit[0]["status"] if hit else "NOT_VISIBLE"


def check(name, got, want):
    ok = got == want
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name:14s} got={got!r} want={want!r}")


def approve(ticket_id, user, raw=None, with_ctype=True):
    headers = {"X-User-Id": user}
    if with_ctype:
        headers["Content-Type"] = "application/json"
    body = None if raw is not None else {"decision": "APPROVED"}
    return call("POST", f"/api/tickets/{ticket_id}/approve", headers, body, raw=raw)


# ---- 第 0 条：开局重置到已知状态 ----
code, payload = call("POST", "/api/reset")
check("reset.http", code, 200)
check("reset.bizCode", payload.get("bizCode"), "OK")
check("reset.tickets", payload.get("data", {}).get("tickets"), 4)

# ---- 第 1 条：无登录头 ----
code, payload = call("GET", "/api/tickets")
check("no-login.http", code, 401)
check("no-login.bizCode", payload.get("bizCode"), "UNAUTHENTICATED")

# ---- 第 2 条：员工没有审批功能权限 ----
code, payload = approve(1, "1001")
check("role.http", code, 403)
check("role.bizCode", payload.get("bizCode"), "ROLE_DENIED")
check("role.status", status_of(1, "1003"), "PENDING")

# ---- 第 3 条：主管跨部门被行级权限拦下 ----
code, payload = approve(3, "1002")
check("scope.http", code, 403)
check("scope.bizCode", payload.get("bizCode"), "SCOPE_DENIED")
check("scope.status", status_of(3, "1003"), "PENDING")

# ---- 行级可见性本身也是契约：主管看不到 #3，财务能看到 ----
check("scope.manager_ids", visible_ids("1002"), [1, 2, 4])
check("scope.finance_ids", visible_ids("1003"), [1, 2, 3, 4])

# ---- 第 4 条：本部门主管审批成功 ----
code, payload = approve(1, "1002")
check("first.http", code, 200)
check("first.bizCode", payload.get("bizCode"), "OK")
check("first.status", status_of(1, "1003"), "APPROVED")

# ---- 第 5 条：再点一次，状态机拦下 ----
code, payload = approve(1, "1002")
check("repeat.http", code, 409)
check("repeat.bizCode", payload.get("bizCode"), "STATE_ILLEGAL")
check("repeat.status", status_of(1, "1003"), "APPROVED")

# ---- 第 6 条：坏 JSON ----
code, payload = approve(2, "1002", raw=b"{")
check("bad-json.http", code, 400)
check("bad-json.bizCode", payload.get("bizCode"), "BAD_JSON")
check("bad-json.status", status_of(2, "1003"), "PENDING")

# ---- 第 7 条：缺 Content-Type ----
code, payload = approve(2, "1002", with_ctype=False)
check("no-ctype.http", code, 415)
check("no-ctype.bizCode", payload.get("bizCode"), "UNSUPPORTED_MEDIA_TYPE")
check("no-ctype.status", status_of(2, "1003"), "PENDING")

# ---- 审计：谁、对哪张单、什么结果；RESET 自己也留一条 ----
_, payload = call("GET", "/api/audit?limit=6")
audit = [(r["targetId"], r["action"], r["result"]) for r in payload.get("data") or []]
check("audit.sequence", audit, [
    (1, "APPROVE", "DENIED"),
    (1, "APPROVE", "SUCCESS"),
    (3, "APPROVE", "DENIED"),
    (1, "APPROVE", "DENIED"),
    (0, "RESET", "SUCCESS"),
])
check("audit.count", len(audit), 5)

passed = sum(1 for r in results if r)
print(f"SUMMARY passed={passed}/{len(results)}")
sys.exit(0 if passed == len(results) else 1)
