#!/usr/bin/env node
/**
 * 轻量网页文档站构建脚本（零外部依赖，Node 20+ / 24+ 直接运行）
 * - 输入：仓库内唯一数据源 Markdown（20 篇：3 篇总览速查 + M0–M16 共 17 篇讲义，覆 20 课）
 * - 输出：site/dist/（静态页面、讲义数据及随仓库提供的 Mermaid 引擎）
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const SITE_DIR = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(SITE_DIR, '..');
const DIST_DIR = path.join(SITE_DIR, 'dist');

const GROUPS = [
  { title: '总览与速查', tone: 'overview', ids: ['schedule', 'prompts', 'glossary', 'selection'] },
  { title: '一、总纲（第 1 课）', tone: 'map', ids: ['m0'] },
  { title: '二、Java 后端主线（第 2–10 课）', tone: 'java', ids: ['m1', 'm2', 'm3', 'm4', 'm5', 'm6', 'm7'] },
  { title: '三、AI 与 Agent 主线（第 11–18 课）', tone: 'ai', ids: ['m8', 'm9', 'm10', 'm11', 'm12', 'm13', 'm14'] },
  { title: '四、上线排错与面试（第 19–20 课）', tone: 'ops', ids: ['m15', 'm16'] },
];

const DOC_SPECS = [
  { id: 'schedule', shortTitle: '20 课授课总表', badge: '总表', demo: '', file: '00-roadmap/teaching-schedule-20lessons.md' },
  { id: 'prompts', shortTitle: '学生分发与 AI 提示词', badge: '提示词', demo: '', file: 'docs/student-distribution.md' },
  { id: 'glossary', shortTitle: '公共术语小抄', badge: '速查', demo: '', file: '00-roadmap/glossary.md' },
  { id: 'selection', shortTitle: 'v5.1 冻结清单', badge: '基线', demo: '', file: '00-roadmap/00-selection-menu.md' },

  { id: 'm0', shortTitle: '第 1 课 · M0 岗位地图与选型总纲', badge: '1 课', demo: '', file: '00-roadmap/M0-career-map-architecture.md' },

  { id: 'm1', shortTitle: '第 2 课 · M1 工程底座与分层规范', badge: '1 课', demo: 'D1 (18081)', file: '01-java-backend/M1-engineering-foundation.md' },
  { id: 'm2', shortTitle: '第 3–4 课 · M2 鉴权、行级权限与留痕', badge: '2 课', demo: 'D1 (18081)', file: '01-java-backend/M2-auth-data-permission.md' },
  { id: 'm3', shortTitle: '第 5 课 · M3 状态转移表与流程流转', badge: '1 课', demo: 'D1 (18081)', file: '01-java-backend/M3-state-machine-workflow.md' },
  { id: 'm4', shortTitle: '第 6 课 · M4 库存扣减与并发防超卖', badge: '1 课', demo: 'D2 (18082)', file: '01-java-backend/M4-inventory-concurrency.md' },
  { id: 'm5', shortTitle: '第 7–8 课 · M5 幂等、MQ 重投与对账', badge: '2 课', demo: 'D3 (18083)', file: '01-java-backend/M5-idempotency-mq-async.md' },
  { id: 'm6', shortTitle: '第 9 课 · M6 Redis 缓存与双写一致性', badge: '1 课', demo: 'D4 (18084)', file: '01-java-backend/M6-redis-cache-consistency.md' },
  { id: 'm7', shortTitle: '第 10 课 · M7 SQL 深分页与异步导出', badge: '1 课', demo: 'D5 (18085)', file: '01-java-backend/M7-sql-optimization-export.md' },

  { id: 'm8', shortTitle: '第 11 课 · M8 模型网关、Spring AI 与抽取', badge: '1 课', demo: 'D6 (18086)', file: '02-ai-agent/M8-ai-gateway-spring-ai.md' },
  { id: 'm9', shortTitle: '第 12 课 · M9 多轮记忆、控费与 SSE 流式', badge: '1 课', demo: 'D6 (18086)', file: '02-ai-agent/M9-memory-context-sse.md' },
  { id: 'm10', shortTitle: '第 13–14 课 · M10 企业 RAG（上）混合检索', badge: '2 课', demo: 'D7 (18087) / D8 (18088)', file: '02-ai-agent/M10-rag-ingestion-hybrid.md' },
  { id: 'm11', shortTitle: '第 15 课 · M11 企业 RAG（下）精排引用与权限', badge: '1 课', demo: 'D7 (18087)', file: '02-ai-agent/M11-rag-rerank-citation-acl.md' },
  { id: 'm12', shortTitle: '第 16 课 · M12 工具调用与 MCP 协议', badge: '1 课', demo: 'D9 (18089)', file: '02-ai-agent/M12-tool-calling-mcp.md' },
  { id: 'm13', shortTitle: '第 17 课 · M13 Agent 编排与 Python 旁路', badge: '1 课', demo: 'D10 (18090)', file: '02-ai-agent/M13-agent-orchestration-python.md' },
  { id: 'm14', shortTitle: '第 18 课 · M14 AI 评测、成本与可观测', badge: '1 课', demo: 'D8 (18088)', file: '02-ai-agent/M14-ai-eval-cost-observability.md' },

  { id: 'm15', shortTitle: '第 19 课 · M15 部署、排错与上线底线', badge: '1 课', demo: 'demos/infra', file: '03-fullstack-integration/M15-docker-deploy-troubleshooting.md' },
  { id: 'm16', shortTitle: '第 20 课 · M16 简历防穿帮与三层追问', badge: '1 课', demo: '', file: '04-interview-prep/M16-interview-defense-playbook.md' },
];

const FILE_TO_ID = new Map(DOC_SPECS.map(d => [d.file.replace(/\\/g, '/'), d.id]));
const ID_TO_GROUP = new Map();
for (const g of GROUPS) {
  for (const id of g.ids) ID_TO_GROUP.set(id, g.title);
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function slugify(text, seen) {
  const base = text
    .replace(/`([^`]+)`/g, '$1')
    .replace(/\*\*([^*]+)\*\*/g, '$1')
    .replace(/\*([^*]+)\*/g, '$1')
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\s-]/gu, '')
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^-|-$/g, '') || 'sec';
  const count = seen.get(base) || 0;
  seen.set(base, count + 1);
  return count === 0 ? base : `${base}-${count}`;
}

function resolveLink(href, sourceFile) {
  const raw = href.trim();
  if (/^(javascript|vbscript|data):/i.test(raw)) {
    return { kind: 'text', labelOnly: true };
  }
  if (/^https?:\/\//i.test(raw)) {
    return { kind: 'ext', href: raw };
  }
  if (raw.startsWith('#')) {
    const curId = FILE_TO_ID.get(sourceFile);
    return { kind: 'int', href: `#/doc/${curId}${raw}` };
  }
  const [relPath, hashPart] = raw.split('#');
  const norm = path.posix.normalize(path.posix.join(path.posix.dirname(sourceFile), relPath));
  const targetId = FILE_TO_ID.get(norm);
  if (targetId) {
    return { kind: 'int', href: `#/doc/${targetId}${hashPart ? '#' + encodeURIComponent(hashPart) : ''}` };
  }
  return { kind: 'repo', path: norm };
}

function formatInline(raw, sourceFile) {
  const tokens = [];
  const hold = html => {
    const idx = tokens.length;
    tokens.push(html);
    return `\u0000T${idx}\u0000`;
  };

  function formatEmphasis(str) {
    let t = escapeHtml(str);
    t = t.replace(/\*\*([^*\n]+)\*\*/g, '<strong>$1</strong>');
    t = t.replace(/~~([^~\n]+)~~/g, '<del>$1</del>');
    t = t.replace(/(^|[^\w*])\*([^*\n]+)\*(?!\*)/g, '$1<em>$2</em>');
    return t;
  }

  // 1) Inline code spans
  let s = raw.replace(/`([^`\n]+)`/g, (_, code) => hold(`<code>${escapeHtml(code)}</code>`));

  // 2) Autolinks <https://...>
  s = s.replace(/<(https?:\/\/[^>\s]+)>/g, (_, url) =>
    hold(`<a href="${escapeHtml(url)}" target="_blank" rel="noopener noreferrer">${escapeHtml(url)}</a>`));

  // 3) Markdown links [label](href)
  s = s.replace(/\[([^\]]+)\]\(([^)\s]+)\)/g, (_, label, href) => {
    const inner = formatEmphasis(label);
    const res = resolveLink(href, sourceFile);
    if (res.kind === 'ext') {
      return hold(`<a href="${escapeHtml(res.href)}" target="_blank" rel="noopener noreferrer">${inner}</a>`);
    }
    if (res.kind === 'int') {
      return hold(`<a href="${escapeHtml(res.href)}">${inner}</a>`);
    }
    if (res.kind === 'repo') {
      return hold(`<span class="repo-ref" title="仓库文件：${escapeHtml(res.path)}">${inner}</span>`);
    }
    return hold(inner);
  });

  // 3.5) Bare http(s) URLs outside code/links
  s = s.replace(/(https?:\/\/[^\s<>()'"`\]，。；：、）]+)/g, (_, url) => {
    let clean = url;
    let trail = '';
    while (/[.,;:!?]$/.test(clean)) {
      trail = clean.slice(-1) + trail;
      clean = clean.slice(0, -1);
    }
    if (!clean) return url;
    return hold(`<a href="${escapeHtml(clean)}" target="_blank" rel="noopener noreferrer">${escapeHtml(clean)}</a>`) + trail;
  });

  // 4) Escape remaining raw HTML characters & apply bold / strike / italic
  s = formatEmphasis(s);

  // 5) Restore placeholders (multi-pass for inline code nested inside link labels)
  for (let pass = 0; pass < 4 && /\u0000T\d+\u0000/.test(s); pass++) {
    s = s.replace(/\u0000T(\d+)\u0000/g, (_, idx) => tokens[Number(idx)]);
  }
  return s;
}

function splitTableRow(line) {
  let row = line.trim();
  if (row.startsWith('|')) row = row.slice(1);
  if (row.endsWith('|') && !row.endsWith('\\|')) row = row.slice(0, -1);
  const cells = [];
  let cur = '';
  let inCode = false;
  for (let i = 0; i < row.length; i++) {
    const ch = row[i];
    if (ch === '`') {
      inCode = !inCode;
      cur += ch;
    } else if (ch === '\\' && row[i + 1] === '|') {
      cur += '|';
      i++;
    } else if (ch === '|' && !inCode) {
      cells.push(cur.trim());
      cur = '';
    } else {
      cur += ch;
    }
  }
  cells.push(cur.trim());
  return cells;
}

function isTableSep(line) {
  if (!line || !line.includes('|')) return false;
  const cells = splitTableRow(line);
  return cells.length > 0 && cells.every(c => /^:?-{3,}:?$/.test(c.trim()));
}

function parseMarkdown(md, sourceFile) {
  const lines = md.replace(/\r\n/g, '\n').split('\n');
  const toc = [];
  const seenSlugs = new Map();
  let title = '';
  let mermaidCount = 0;

  function renderBlocks(blockLines, allowToc) {
    const out = [];
    let i = 0;

    while (i < blockLines.length) {
      const line = blockLines[i];
      const trimmed = line.trim();

      if (!trimmed) {
        i++;
        continue;
      }

      // Fenced code block
      const fence = line.match(/^\s*(`{3,})([^\s`]*)\s*$/);
      if (fence) {
        const marker = fence[1];
        const lang = (fence[2] || '').toLowerCase();
        const buf = [];
        i++;
        while (i < blockLines.length && !blockLines[i].trim().startsWith(marker)) {
          buf.push(blockLines[i]);
          i++;
        }
        if (i < blockLines.length) i++;
        const rawCode = buf.join('\n');
        if (lang === 'mermaid') {
          mermaidCount++;
          const safeSrc = rawCode.replace(/<\/script/gi, '<\\/script');
          out.push(
            `<div class="mermaid-card">` +
            `<div class="mermaid-head"><span class="mermaid-label">架构图解 #${mermaidCount}</span>` +
            `<div class="mermaid-actions"><button type="button" class="mini-btn" data-zoom="1">放大查看</button>` +
            `<button type="button" class="mini-btn" data-copy-src="1">复制源码</button></div></div>` +
            `<div class="mermaid-stage"></div>` +
            `<script type="text/plain" class="mermaid-src">${safeSrc}</script></div>`
          );
        } else {
          const safeLang = escapeHtml(lang || 'text');
          out.push(
            `<div class="code-wrap" data-lang="${safeLang}"><div class="code-head">` +
            `<span class="code-lang"><span class="code-dots" aria-hidden="true"><i></i><i></i><i></i></span>${safeLang}</span>` +
            `<button type="button" class="mini-btn" data-copy-code="1">复制</button></div>` +
            `<pre><code data-lang="${safeLang}">${escapeHtml(rawCode)}</code></pre></div>`
          );
        }
        continue;
      }

      // Horizontal rule
      if (/^([-*_])\1{2,}$/.test(trimmed)) {
        out.push('<hr/>');
        i++;
        continue;
      }

      // Headings
      const h = line.match(/^(#{1,4})\s+(.+?)\s*#*$/);
      if (h) {
        const level = h[1].length;
        const rawText = h[2].trim();
        const plainText = rawText.replace(/`([^`]+)`/g, '$1').replace(/\*\*([^*]+)\*\*/g, '$1');
        if (level === 1 && !title) title = plainText;
        const slug = slugify(rawText, seenSlugs);
        if (allowToc && (level === 2 || level === 3)) {
          toc.push({ level, text: plainText, slug });
        }
        out.push(`<h${level} id="${escapeHtml(slug)}">${formatInline(rawText, sourceFile)}</h${level}>`);
        i++;
        continue;
      }

      // Blockquote
      if (/^\s*>\s?/.test(line)) {
        const qLines = [];
        while (i < blockLines.length && /^\s*>\s?/.test(blockLines[i])) {
          qLines.push(blockLines[i].replace(/^\s*>\s?/, ''));
          i++;
        }
        out.push(`<blockquote>${renderBlocks(qLines, false)}</blockquote>`);
        continue;
      }

      // GFM Table
      if (line.includes('|') && i + 1 < blockLines.length && isTableSep(blockLines[i + 1])) {
        const headers = splitTableRow(line);
        i += 2;
        const rows = [];
        while (i < blockLines.length && blockLines[i].trim() && blockLines[i].includes('|')) {
          rows.push(splitTableRow(blockLines[i]));
          i++;
        }
        const thead = '<thead><tr>' + headers.map(c => `<th>${formatInline(c, sourceFile)}</th>`).join('') + '</tr></thead>';
        const tbody = '<tbody>' + rows.map(r =>
          '<tr>' + headers.map((_, ci) => `<td>${formatInline(r[ci] || '', sourceFile)}</td>`).join('') + '</tr>'
        ).join('') + '</tbody>';
        const cls = headers.length >= 5 ? 'table-wrap table-wide' : 'table-wrap';
        out.push(`<div class="${cls}"><table>${thead}${tbody}</table></div>`);
        continue;
      }

      // Lists (ordered or unordered, supporting nested indented content)
      const listMatch = line.match(/^(\s*)([-*+]|\d+\.)\s+(.*)$/);
      if (listMatch) {
        const baseIndent = listMatch[1].length;
        const ordered = /^\d+\.$/.test(listMatch[2]);
        const tag = ordered ? 'ol' : 'ul';
        const items = [];
        while (i < blockLines.length) {
          const cur = blockLines[i];
          const m = cur.match(/^(\s*)([-*+]|\d+\.)\s+(.*)$/);
          const sameType = m && m[1].length === baseIndent && (/^\d+\.$/.test(m[2]) === ordered);
          if (!sameType) break;
          let itemHead = m[3];
          itemHead = itemHead.replace(/^\[x\]\s+/i, '☑ ').replace(/^\[ \]\s+/, '☐ ');
          i++;
          const subLines = [];
          while (i < blockLines.length) {
            const nxt = blockLines[i];
            if (!nxt.trim()) {
              // Blank line continues list item only if next non-blank line is more indented
              let k = i + 1;
              while (k < blockLines.length && !blockLines[k].trim()) k++;
              if (k < blockLines.length && (blockLines[k].match(/^(\s*)/)[1].length > baseIndent)) {
                subLines.push('');
                i++;
                continue;
              }
              break;
            }
            const ind = nxt.match(/^(\s*)/)[1].length;
            if (ind > baseIndent) {
              subLines.push(nxt.slice(Math.min(ind, baseIndent + 2)));
              i++;
            } else {
              break;
            }
          }
          const subHtml = subLines.length ? renderBlocks(subLines, false) : '';
          items.push(`<li>${formatInline(itemHead, sourceFile)}${subHtml}</li>`);
        }
        out.push(`<${tag}>${items.join('')}</${tag}>`);
        continue;
      }

      // Paragraph
      const pLines = [];
      while (i < blockLines.length) {
        const cur = blockLines[i];
        if (!cur.trim()) break;
        if (/^\s*`{3,}/.test(cur) || /^#{1,4}\s+/.test(cur) || /^\s*>\s?/.test(cur)
            || /^([-*_])\1{2,}$/.test(cur.trim())
            || /^(\s*)([-*+]|\d+\.)\s+/.test(cur)
            || (cur.includes('|') && i + 1 < blockLines.length && isTableSep(blockLines[i + 1]))) {
          break;
        }
        pLines.push(cur.trim());
        i++;
      }
      out.push(`<p>${formatInline(pLines.join(' '), sourceFile)}</p>`);
    }

    return out.join('\n');
  }

  const html = renderBlocks(lines, true);
  const plain = md
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/[#>*`|_\[\]()-]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();

  return { title, html, toc, plain, mermaidCount };
}

function buildHtml() {
  return `<!DOCTYPE html>
<html lang="zh-CN" data-theme="light">
<head>
  <meta charset="UTF-8"/>
  <meta name="viewport" content="width=device-width, initial-scale=1"/>
  <link rel="icon" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 32 32'%3E%3Crect width='32' height='32' rx='8' fill='%230F766E'/%3E%3Cpath d='M8 10h16v3H8zm0 5h12v3H8zm0 5h16v3H8z' fill='%23fff'/%3E%3C/svg%3E"/>
  <title>Java + AI 全栈简历项目讲义站（20 课）</title>
  <link rel="stylesheet" href="style.css"/>
</head>
<body>
  <div class="read-progress" id="read-progress" aria-hidden="true"></div>

  <header class="topbar">
    <div class="topbar-inner">
      <div class="topbar-left">
        <button type="button" class="menu-btn" id="btn-menu" aria-label="展开课程目录">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M4 6h16M4 12h16M4 18h16"/></svg>
        </button>
        <div class="brand" id="brand" role="button" tabindex="0">
          <span class="brand-mark" aria-hidden="true">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/><path d="M9 7h7M9 11h5"/></svg>
          </span>
          <span class="brand-name">Java + AI 全栈讲义</span>
          <span class="brand-tag">20 课 · 10 Demo</span>
        </div>
      </div>

      <div class="topbar-right">
        <div class="search-wrap">
          <svg class="search-icon" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>
          <input type="search" id="search-input" class="search-input" placeholder="搜索讲义、术语或模块…" autocomplete="off"/>
          <kbd class="search-kbd" aria-hidden="true">Ctrl K</kbd>
          <div class="search-results" id="search-results"></div>
        </div>
        <a class="nav-pill-btn" href="#/doc/prompts" title="学生分发链接与 4 套 AI 学习/面试提示词">AI 提示词</a>
        <a class="icon-btn icon-only" href="https://github.com/whitsats/Project-models" target="_blank" rel="noopener noreferrer" title="GitHub 源码与 10 个微 Demo 仓库" aria-label="GitHub 仓库">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2C6.477 2 2 6.484 2 12.017c0 4.425 2.865 8.18 6.839 9.504.5.092.682-.217.682-.483 0-.237-.008-.868-.013-1.703-2.782.605-3.369-1.343-3.369-1.343-.454-1.158-1.11-1.466-1.11-1.466-.908-.62.069-.608.069-.608 1.003.07 1.53 1.032 1.53 1.032.892 1.53 2.341 1.088 2.91.832.092-.647.35-1.088.636-1.338-2.22-.253-4.555-1.113-4.555-4.951 0-1.093.39-1.988 1.029-2.688-.103-.253-.446-1.272.098-2.65 0 0 .84-.27 2.75 1.026A9.564 9.564 0 0 1 12 6.844a9.59 9.59 0 0 1 2.504.337c1.909-1.296 2.747-1.027 2.747-1.027.546 1.379.202 2.398.1 2.651.64.7 1.028 1.595 1.028 2.688 0 3.848-2.339 4.695-4.566 4.943.359.309.678.92.678 1.855 0 1.338-.012 2.419-.012 2.747 0 .268.18.58.688.482A10.02 10.02 0 0 0 22 12.017C22 6.484 17.522 2 12 2z"/></svg>
        </a>
        <button type="button" class="icon-btn theme-btn" id="btn-theme" title="切换深浅主题" aria-label="切换深浅主题"></button>
      </div>
    </div>
  </header>

  <div class="drawer-backdrop" id="drawer-backdrop"></div>

  <div class="shell">
    <nav class="sidebar" id="sidebar" aria-label="课程导航"></nav>
    <main class="main">
      <article class="article">
        <div id="hero-slot"></div>
        <div class="doc-header" id="doc-header"></div>
        <div id="article-body"></div>
        <nav class="pager" id="pager" aria-label="上下篇"></nav>
      </article>
    </main>
    <aside class="toc" aria-label="本页目录">
      <div class="toc-title">本页目录</div>
      <div id="toc-list"></div>
    </aside>
  </div>

  <button type="button" class="back-top" id="back-top" aria-label="回到顶部" title="回到顶部">
    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="m18 15-6-6-6 6"/></svg>
  </button>

  <div class="modal" id="zoom-modal" role="dialog" aria-modal="true" aria-label="图解放大预览">
    <div class="modal-box">
      <div class="modal-bar">
        <span class="modal-title">图解放大预览（支持滚轮或按钮缩放 · Esc 关闭）</span>
        <div class="modal-controls">
          <button type="button" class="mini-btn" id="zoom-out" title="缩小">−</button>
          <button type="button" class="mini-btn" id="zoom-reset" title="重置比例">100%</button>
          <button type="button" class="mini-btn" id="zoom-in" title="放大">+</button>
          <button type="button" class="mini-btn modal-close-btn" id="zoom-close">关闭</button>
        </div>
      </div>
      <div class="modal-body" id="zoom-body"></div>
    </div>
  </div>

  <script src="vendor/mermaid.min.js"></script>
  <script src="data.js"></script>
  <script src="app.js"></script>
</body>
</html>
`;
}

function main() {
  const vendor = path.join(SITE_DIR, 'vendor');
  const vendorFiles = ['mermaid.min.js', 'mermaid.LICENSE'];
  for (const file of vendorFiles) {
    if (!fs.existsSync(path.join(vendor, file))) {
      throw new Error(`缺少离线构建文件 site/vendor/${file}，请从仓库恢复后重试。`);
    }
  }

  const docs = [];
  const byId = {};
  let totalMermaid = 0;

  for (const spec of DOC_SPECS) {
    const abs = path.join(ROOT_DIR, spec.file);
    if (!fs.existsSync(abs)) {
      throw new Error(`Missing source Markdown: ${spec.file}`);
    }
    const md = fs.readFileSync(abs, 'utf8');
    const parsed = parseMarkdown(md, spec.file);
    totalMermaid += parsed.mermaidCount;
    const item = {
      id: spec.id,
      shortTitle: spec.shortTitle,
      title: parsed.title || spec.shortTitle,
      badge: spec.badge,
      demo: spec.demo,
      groupTitle: ID_TO_GROUP.get(spec.id) || '',
      sourcePath: spec.file,
      toc: parsed.toc,
      html: parsed.html,
      plain: parsed.plain,
      mermaidCount: parsed.mermaidCount,
    };
    docs.push(item);
    byId[item.id] = item;
  }

  fs.rmSync(DIST_DIR, { recursive: true, force: true });
  const distVendor = path.join(DIST_DIR, 'vendor');
  fs.mkdirSync(distVendor, { recursive: true });
  for (const file of vendorFiles) {
    fs.copyFileSync(path.join(vendor, file), path.join(distVendor, file));
  }

  fs.copyFileSync(path.join(SITE_DIR, 'style.css'), path.join(DIST_DIR, 'style.css'));
  fs.copyFileSync(path.join(SITE_DIR, 'app.js'), path.join(DIST_DIR, 'app.js'));
  fs.writeFileSync(path.join(DIST_DIR, 'index.html'), buildHtml(), 'utf8');

  const payload = JSON.stringify({ groups: GROUPS, docs, byId })
    .replace(/<\/script/gi, '<\\/script');
  fs.writeFileSync(path.join(DIST_DIR, 'data.js'), `window.SITE_DATA = ${payload};\n`, 'utf8');

  console.log(
    `BUILT site/dist: ${docs.length} pages, ${totalMermaid} Mermaid diagrams, offlineMermaid=bundled`
  );
}

main();
