#!/usr/bin/env python3
"""将仓库内唯一源 Markdown 拼装到 Zensical 的构建源目录 `site-src/`。

设计原则（与 whitsats/ai-dev-textbook、whitsats/sdd-course 同构）：
- 仓库内只保留一份正文源文件，不重复存副本；
- 严禁把内部交接/原始数据文件（HANDOFF.md、PLAN.md、AGENTS.md、raw-jds）装入学生站点；
- 站内相对链接自动重写为 site-src/ 下的准确相对路径；指向站外仓库文件/目录的链接改写为
  GitHub blob/tree 链接，保证 `zensical build --strict` 下 0 死链、0 孤页；
- 保留围栏代码块与 Mermaid 围栏原样不改动。

用法：
    python tools/build_site.py --self-test
    python tools/build_site.py
    uvx --with-requirements requirements-docs.txt zensical build --strict --clean
"""

from __future__ import annotations

import argparse
import posixpath
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "site-src"

REPO_BASE = "https://github.com/whitsats/Project-models"
BLOB = f"{REPO_BASE}/blob/master/"
TREE = f"{REPO_BASE}/tree/master/"

LINK_OR_CODE_RE = re.compile(
    r"(?<!!)\[([^\]\n]*)\]\(\s*(<[^>\n]*>|[^)\s]+)(\s+\"[^\"]*\")?\s*\)|`[^`\n]+`"
)
FENCE_PREFIX = ("```", "~~~")


def site_plan() -> dict[str, str]:
    """仓库源相对路径（posix） -> Zensical `site-src/` 相对路径（posix）。"""
    return {
        "00-roadmap/teaching-schedule-20lessons.md": "index.md",
        "docs/student-distribution.md": "student-distribution.md",
        "00-roadmap/M0-career-map-architecture.md": "00-roadmap/M0-career-map-architecture.md",
        "01-java-backend/M1-engineering-foundation.md": "01-java-backend/M1-engineering-foundation.md",
        "01-java-backend/M2-auth-data-permission.md": "01-java-backend/M2-auth-data-permission.md",
        "01-java-backend/M3-state-machine-workflow.md": "01-java-backend/M3-state-machine-workflow.md",
        "01-java-backend/M4-inventory-concurrency.md": "01-java-backend/M4-inventory-concurrency.md",
        "01-java-backend/M5-idempotency-mq-async.md": "01-java-backend/M5-idempotency-mq-async.md",
        "01-java-backend/M6-redis-cache-consistency.md": "01-java-backend/M6-redis-cache-consistency.md",
        "01-java-backend/M7-sql-optimization-export.md": "01-java-backend/M7-sql-optimization-export.md",
        "02-ai-agent/M8-ai-gateway-spring-ai.md": "02-ai-agent/M8-ai-gateway-spring-ai.md",
        "02-ai-agent/M9-memory-context-sse.md": "02-ai-agent/M9-memory-context-sse.md",
        "02-ai-agent/M10-rag-ingestion-hybrid.md": "02-ai-agent/M10-rag-ingestion-hybrid.md",
        "02-ai-agent/M11-rag-rerank-citation-acl.md": "02-ai-agent/M11-rag-rerank-citation-acl.md",
        "02-ai-agent/M12-tool-calling-mcp.md": "02-ai-agent/M12-tool-calling-mcp.md",
        "02-ai-agent/M13-agent-orchestration-python.md": "02-ai-agent/M13-agent-orchestration-python.md",
        "02-ai-agent/M14-ai-eval-cost-observability.md": "02-ai-agent/M14-ai-eval-cost-observability.md",
        "03-fullstack-integration/M15-docker-deploy-troubleshooting.md": "03-fullstack-integration/M15-docker-deploy-troubleshooting.md",
        "04-interview-prep/M16-interview-defense-playbook.md": "04-interview-prep/M16-interview-defense-playbook.md",
        "00-roadmap/glossary.md": "reference/glossary.md",
        "00-roadmap/00-selection-menu.md": "reference/00-selection-menu.md",
        "demos/README.md": "reference/demos.md",
    }


def by_basename(plan: dict[str, str]) -> dict[str, str]:
    """仅收录唯一文件名作为兜底，同名文件不入兜底表。"""
    counts: dict[str, int] = {}
    first: dict[str, str] = {}
    for src in plan:
        name = posixpath.basename(src)
        counts[name] = counts.get(name, 0) + 1
        first[name] = src
    return {name: src for name, src in first.items() if counts[name] == 1}


def rel_url(to_site_path: str, from_site_path: str) -> str:
    return posixpath.relpath(to_site_path, posixpath.dirname(from_site_path) or ".")


def rewrite_links_in_line(
    line: str,
    src_rel: str,
    plan: dict[str, str],
    by_name: dict[str, str],
    broken: list[str],
) -> tuple[str, int, int]:
    """改写单行内的 Markdown 链接，跳过行内反引号代码块中的文本。"""
    dst_rel = plan[src_rel]
    changed = 0
    ext_repo = 0

    def sub(m: re.Match) -> str:
        nonlocal changed, ext_repo
        if m.group(1) is None:
            return m.group(0)
        label, raw, title = m.group(1), m.group(2), m.group(3) or ""
        angled = raw.startswith("<") and raw.endswith(">")
        target = raw[1:-1] if angled else raw

        if re.match(r"^[a-zA-Z][a-zA-Z0-9+.-]*:", target) or target.startswith("#"):
            return m.group(0)

        path_part, sep, anchor = target.partition("#")
        if not path_part:
            return m.group(0)

        guess = posixpath.normpath(posixpath.join(posixpath.dirname(src_rel), path_part))
        # 1) 站内白名单页面
        target_src: str | None = None
        if guess in plan:
            target_src = guess
        elif path_part.lower().endswith(".md"):
            target_src = by_name.get(posixpath.basename(path_part))

        if target_src is not None:
            url = rel_url(plan[target_src], dst_rel) + (sep + anchor if sep else "")
            if url == target:
                return m.group(0)
            changed += 1
            return f"[{label}]({'<' + url + '>' if angled else url}{title})"

        # 2) 仓库内存在但不进站点的文件/目录 -> 指向 GitHub
        abs_guess = ROOT / guess
        if abs_guess.is_file():
            ext_repo += 1
            url = f"{BLOB}{guess}" + (sep + anchor if sep else "")
            return f"[{label}]({url}{title})"
        if abs_guess.is_dir():
            ext_repo += 1
            url = f"{TREE}{guess}" + (sep + anchor if sep else "")
            return f"[{label}]({url}{title})"

        # 3) 明确像 .md 文件却找不到 -> 报错阻断
        if path_part.lower().endswith(".md"):
            broken.append(f"{src_rel} -> {target}")
        return m.group(0)

    return LINK_OR_CODE_RE.sub(sub, line), changed, ext_repo


def rewrite_document(
    text: str,
    src_rel: str,
    plan: dict[str, str],
    by_name: dict[str, str],
    broken: list[str],
) -> tuple[str, int, int]:
    """逐行改写链接，跳过围栏代码块。"""
    out: list[str] = []
    in_fence = False
    fence_marker = ""
    total_changed = 0
    total_repo = 0

    for line in text.replace("\r\n", "\n").split("\n"):
        stripped = line.lstrip()
        if not in_fence and stripped.startswith(FENCE_PREFIX):
            in_fence = True
            fence_marker = stripped[:3]
            out.append(line)
            continue
        if in_fence:
            if stripped.startswith(fence_marker):
                in_fence = False
                fence_marker = ""
            out.append(line)
            continue

        new_line, c, r = rewrite_links_in_line(line, src_rel, plan, by_name, broken)
        total_changed += c
        total_repo += r
        out.append(new_line)

    return "\n".join(out), total_changed, total_repo


def build() -> int:
    plan = site_plan()
    if len(set(plan.values())) != len(plan):
        print("ERROR: duplicate destination paths in site_plan()", file=sys.stderr)
        return 1

    by_name = by_basename(plan)
    broken: list[str] = []
    total_changed = 0
    total_repo = 0
    total_mermaid = 0

    if OUT.exists():
        shutil.rmtree(OUT)
    OUT.mkdir(parents=True, exist_ok=True)

    for src_rel, dst_rel in plan.items():
        src_path = ROOT / src_rel
        if not src_path.is_file():
            print(f"ERROR: missing source file: {src_rel}", file=sys.stderr)
            return 1
        raw = src_path.read_text(encoding="utf-8")
        total_mermaid += len(re.findall(r"(?m)^```mermaid\s*$", raw.replace("\r\n", "\n")))
        rewritten, c, r = rewrite_document(raw, src_rel, plan, by_name, broken)
        total_changed += c
        total_repo += r

        dst_path = OUT / dst_rel
        dst_path.parent.mkdir(parents=True, exist_ok=True)
        dst_path.write_text(rewritten, encoding="utf-8", newline="\n")

    if broken:
        print("ERROR: unresolved internal markdown links:", file=sys.stderr)
        for item in broken:
            print(f"  - {item}", file=sys.stderr)
        return 1

    # 复制仓库随附的离线 Mermaid 引擎与极简样式微调，供 Zensical 同源加载
    vendor_src = ROOT / "site" / "vendor"
    vendor_dst = OUT / "assets" / "vendor"
    vendor_dst.mkdir(parents=True, exist_ok=True)
    for fname in ("mermaid.min.js", "mermaid.LICENSE"):
        src_file = vendor_src / fname
        if not src_file.is_file():
            print(f"ERROR: missing vendor file: {src_file}", file=sys.stderr)
            return 1
        shutil.copy2(src_file, vendor_dst / fname)

    extra_css = ROOT / "site-assets" / "extra.css"
    if extra_css.is_file():
        shutil.copy2(extra_css, OUT / "assets" / "extra.css")

    print(
        f"BUILT site-src: {len(plan)} pages, {total_mermaid} mermaid blocks, "
        f"rewritten={total_changed}, github_links={total_repo}"
    )
    return 0


def self_test() -> int:
    plan = site_plan()
    by_name = by_basename(plan)
    bad = 0

    def check(name: str, got, want) -> None:
        nonlocal bad
        if got != want:
            print(f"  FAIL [{name}]: got={got!r}, want={want!r}")
            bad += 1

    broken: list[str] = []
    # 1) 首页到 M0 相对链接（含反引号标签）
    out, c, _ = rewrite_document(
        "[`M0`](./M0-career-map-architecture.md)",
        "00-roadmap/teaching-schedule-20lessons.md",
        plan,
        by_name,
        broken,
    )
    check("schedule -> M0 with backtick label", (out, c), ("[`M0`](00-roadmap/M0-career-map-architecture.md)", 1))

    # 1b) 整个假链接被反引号包裹 -> 不得改写
    out, c, _ = rewrite_document(
        "`[fake](./M0-career-map-architecture.md)`",
        "00-roadmap/teaching-schedule-20lessons.md",
        plan,
        by_name,
        broken,
    )
    check("inline code link untouched", (out, c), ("`[fake](./M0-career-map-architecture.md)`", 0))

    # 2) 首页到 M15 带锚点
    out, _, _ = rewrite_document(
        "[M15](../03-fullstack-integration/M15-docker-deploy-troubleshooting.md#61-已实测结果)",
        "00-roadmap/teaching-schedule-20lessons.md",
        plan,
        by_name,
        broken,
    )
    check(
        "schedule -> M15 anchor",
        out,
        "[M15](03-fullstack-integration/M15-docker-deploy-troubleshooting.md#61-已实测结果)",
    )

    # 3) 讲义指向站外研究底稿 -> 转 GitHub blob
    out, _, r = rewrite_document(
        "[底稿](../00-roadmap/research/04-interview-pitfalls-and-pedagogy.md)",
        "04-interview-prep/M16-interview-defense-playbook.md",
        plan,
        by_name,
        broken,
    )
    check(
        "off-site md -> github blob",
        (out, r),
        (f"[底稿]({BLOB}00-roadmap/research/04-interview-pitfalls-and-pedagogy.md)", 1),
    )

    # 4) 代码块内的链接不动
    sample = "```markdown\n[假链接](../missing.md)\n```"
    out, _, _ = rewrite_document(sample, "00-roadmap/M0-career-map-architecture.md", plan, by_name, broken)
    check("fenced code untouched", out, sample)

    # 5) 真正断链必须报错
    broken2: list[str] = []
    rewrite_document("[断链](../not-exist-999.md)", "00-roadmap/M0-career-map-architecture.md", plan, by_name, broken2)
    check("broken md detected", len(broken2), 1)

    # 6) 源清单存在性 & 无内部文件泄露
    for src in plan:
        check(f"exists:{src}", (ROOT / src).is_file(), True)
        check(f"no-internal:{src}", src in ("HANDOFF.md", "PLAN.md", "AGENTS.md"), False)

    if bad:
        print(f"SELF-TEST FAILED: {bad} failures", file=sys.stderr)
        return 1
    print(f"SELF-TEST OK: {len(plan)} sources verified, 0 failures")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Zensical site-src from repository Markdown")
    parser.add_argument("--self-test", action="store_true", help="Run fixture self-tests")
    args = parser.parse_args()
    if args.self_test:
        return self_test()
    return build()


if __name__ == "__main__":
    sys.exit(main())
