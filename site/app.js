(function () {
  const DATA = window.SITE_DATA || { groups: [], docs: [], byId: {} };
  const state = {
    docId: null,
    theme: localStorage.getItem('pm_theme') || 'dark',
    mermaidErrors: 0,
    renderSeq: 0,
  };

  const els = {
    sidebar: document.getElementById('sidebar'),
    backdrop: document.getElementById('drawer-backdrop'),
    menuBtn: document.getElementById('btn-menu'),
    brand: document.getElementById('brand'),
    searchInput: document.getElementById('search-input'),
    searchResults: document.getElementById('search-results'),
    themeBtn: document.getElementById('btn-theme'),
    docHeader: document.getElementById('doc-header'),
    article: document.getElementById('article-body'),
    pager: document.getElementById('pager'),
    toc: document.getElementById('toc-list'),
    modal: document.getElementById('zoom-modal'),
    modalBody: document.getElementById('zoom-body'),
    modalClose: document.getElementById('zoom-close'),
  };

  function el(tag, cls, text) {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text !== undefined && text !== null) n.textContent = String(text);
    return n;
  }

  function applyTheme(theme) {
    state.theme = theme === 'light' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', state.theme);
    localStorage.setItem('pm_theme', state.theme);
    els.themeBtn.textContent = state.theme === 'dark' ? '浅色' : '深色';
  }

  function closeDrawer() {
    els.sidebar.classList.remove('open');
    els.backdrop.classList.remove('open');
  }

  function buildSidebar() {
    els.sidebar.replaceChildren();
    for (const group of DATA.groups) {
      const sec = el('div', 'nav-group');
      sec.appendChild(el('div', 'nav-group-title', group.title));
      for (const id of group.ids) {
        const doc = DATA.byId[id];
        if (!doc) continue;
        const a = el('a', 'nav-link');
        a.href = '#/doc/' + doc.id;
        a.dataset.docId = doc.id;
        a.appendChild(el('span', '', doc.shortTitle));
        if (doc.badge) a.appendChild(el('span', 'nav-meta', doc.badge));
        a.addEventListener('click', () => closeDrawer());
        sec.appendChild(a);
      }
      els.sidebar.appendChild(sec);
    }
  }

  function highlightNav(id) {
    els.sidebar.querySelectorAll('.nav-link').forEach(a => {
      a.classList.toggle('active', a.dataset.docId === id);
    });
  }

  function buildToc(doc) {
    els.toc.replaceChildren();
    if (!doc.toc || !doc.toc.length) {
      els.toc.appendChild(el('div', 'search-empty', '本页无二级目录'));
      return;
    }
    for (const item of doc.toc) {
      const a = el('a', item.level === 3 ? 'lv3' : 'lv2', item.text);
      a.href = '#/doc/' + doc.id + '#' + encodeURIComponent(item.slug);
      a.addEventListener('click', ev => {
        ev.preventDefault();
        const target = document.getElementById(item.slug);
        if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
      els.toc.appendChild(a);
    }
  }

  function buildPager(doc) {
    els.pager.replaceChildren();
    const idx = DATA.docs.findIndex(d => d.id === doc.id);
    const prev = idx > 0 ? DATA.docs[idx - 1] : null;
    const next = idx >= 0 && idx < DATA.docs.length - 1 ? DATA.docs[idx + 1] : null;

    if (prev) {
      const a = el('a', 'pager-btn prev');
      a.href = '#/doc/' + prev.id;
      a.appendChild(el('small', '', '← 上一篇'));
      a.appendChild(el('b', '', prev.shortTitle));
      els.pager.appendChild(a);
    } else {
      els.pager.appendChild(el('div'));
    }
    if (next) {
      const a = el('a', 'pager-btn next');
      a.href = '#/doc/' + next.id;
      a.appendChild(el('small', '', '下一篇 →'));
      a.appendChild(el('b', '', next.shortTitle));
      els.pager.appendChild(a);
    } else {
      els.pager.appendChild(el('div'));
    }
  }

  async function renderMermaidBlocks() {
    const cards = els.article.querySelectorAll('.mermaid-card');
    const seq = ++state.renderSeq;
    window.__SITE_MERMAID_STATUS__ = { docId: state.docId, count: cards.length, errors: 0, done: false };
    if (!cards.length) {
      state.mermaidErrors = 0;
      window.__SITE_MERMAID_STATUS__ = { docId: state.docId, count: 0, errors: 0, done: true };
      return;
    }
    if (!window.mermaid) {
      cards.forEach(card => {
        const stage = card.querySelector('.mermaid-stage');
        const src = card.querySelector('.mermaid-src')?.textContent || '';
        const box = el('div', 'mermaid-err', '未加载到 mermaid.min.js（离线请运行 node site/build.mjs 拷贝本地引擎）。源码：\n\n' + src);
        stage.replaceChildren(box);
      });
      state.mermaidErrors = cards.length;
      window.__SITE_MERMAID_STATUS__ = { docId: state.docId, count: cards.length, errors: cards.length, done: true };
      return;
    }

    window.mermaid.initialize({
      startOnLoad: false,
      theme: state.theme === 'dark' ? 'dark' : 'default',
      securityLevel: 'strict',
      flowchart: { htmlLabels: true, useMaxWidth: true },
      sequence: { useMaxWidth: true },
    });

    let errs = 0;
    for (let i = 0; i < cards.length; i++) {
      if (seq !== state.renderSeq) return;
      const card = cards[i];
      const stage = card.querySelector('.mermaid-stage');
      const src = (card.querySelector('.mermaid-src')?.textContent || '').trim();
      const renderId = 'mmd_' + seq + '_' + i;
      try {
        const out = await window.mermaid.render(renderId, src);
        if (seq !== state.renderSeq) return;
        // Parse with HTML5 foreign-content rules so <foreignObject><br> inside SVG renders cleanly
        const parsed = new DOMParser().parseFromString(out.svg, 'text/html');
        const svgEl = parsed.body.querySelector('svg');
        if (svgEl) {
          svgEl.querySelectorAll('script').forEach(s => s.remove());
          stage.replaceChildren(document.importNode(svgEl, true));
        } else {
          errs++;
          stage.replaceChildren(el('div', 'mermaid-err', 'Mermaid SVG 解析异常'));
        }
      } catch (e) {
        errs++;
        stage.replaceChildren(el('div', 'mermaid-err', 'Mermaid 渲染失败：' + (e && e.message ? e.message : String(e)) + '\n\n' + src));
      }
    }
    state.mermaidErrors = errs;
    window.__SITE_MERMAID_STATUS__ = { docId: state.docId, count: cards.length, errors: errs, done: true };
  }

  function wireArticleActions() {
    els.article.querySelectorAll('[data-copy-code]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const code = btn.closest('.code-wrap')?.querySelector('pre code')?.textContent || '';
        try {
          await navigator.clipboard.writeText(code);
          btn.textContent = '已复制';
          setTimeout(() => { btn.textContent = '复制'; }, 1400);
        } catch {
          btn.textContent = '请手动复制';
          setTimeout(() => { btn.textContent = '复制'; }, 1400);
        }
      });
    });

    els.article.querySelectorAll('[data-copy-src]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const src = btn.closest('.mermaid-card')?.querySelector('.mermaid-src')?.textContent || '';
        try {
          await navigator.clipboard.writeText(src);
          btn.textContent = '已复制';
          setTimeout(() => { btn.textContent = '复制源码'; }, 1400);
        } catch {
          btn.textContent = '请手动复制';
          setTimeout(() => { btn.textContent = '复制源码'; }, 1400);
        }
      });
    });

    els.article.querySelectorAll('[data-zoom]').forEach(btn => {
      btn.addEventListener('click', () => {
        const svg = btn.closest('.mermaid-card')?.querySelector('.mermaid-stage svg');
        if (!svg) return;
        els.modalBody.replaceChildren(svg.cloneNode(true));
        els.modal.classList.add('open');
      });
    });
  }

  async function renderDoc(docId, anchor) {
    const doc = DATA.byId[docId] || DATA.docs[0];
    if (!doc) return;
    state.docId = doc.id;
    els.article.dataset.docId = doc.id;
    document.title = doc.shortTitle + ' · Java + AI 全栈简历项目讲义站';
    highlightNav(doc.id);

    els.docHeader.replaceChildren();
    els.docHeader.appendChild(el('span', 'pill', doc.groupTitle));
    if (doc.badge) els.docHeader.appendChild(el('span', 'pill', doc.badge));
    if (doc.demo) els.docHeader.appendChild(el('span', 'pill demo', '配套 Demo: ' + doc.demo));
    els.docHeader.appendChild(el('span', '', doc.sourcePath));

    // Trusted build-time sanitized HTML from local repository Markdown
    const parsed = new DOMParser().parseFromString('<div id="root">' + doc.html + '</div>', 'text/html');
    const root = parsed.getElementById('root');
    els.article.replaceChildren(...Array.from(root.childNodes).map(n => document.importNode(n, true)));

    buildToc(doc);
    buildPager(doc);
    wireArticleActions();
    await renderMermaidBlocks();

    if (anchor) {
      const decoded = decodeURIComponent(anchor);
      const target = document.getElementById(decoded);
      if (target) {
        target.scrollIntoView({ behavior: 'auto', block: 'start' });
        return;
      }
    }
    window.scrollTo({ top: 0, behavior: 'auto' });
  }

  function parseHash() {
    const raw = (location.hash || '').replace(/^#/, '');
    const m = raw.match(/^\/doc\/([^#]+)(?:#(.+))?$/);
    if (m) return { docId: m[1], anchor: m[2] || '' };
    return { docId: DATA.docs[0]?.id || 'schedule', anchor: '' };
  }

  function runSearch(query) {
    const q = query.trim().toLowerCase();
    els.searchResults.replaceChildren();
    if (!q) {
      els.searchResults.classList.remove('open');
      return;
    }
    const hits = [];
    for (const doc of DATA.docs) {
      const hayTitle = (doc.title + ' ' + doc.shortTitle + ' ' + (doc.demo || '')).toLowerCase();
      const hayText = (doc.plain || '').toLowerCase();
      let score = 0;
      if (hayTitle.includes(q)) score += 10;
      const pos = hayText.indexOf(q);
      if (pos >= 0) score += 3;
      if (score > 0) {
        const start = Math.max(0, pos - 36);
        const snip = pos >= 0
          ? (start > 0 ? '…' : '') + doc.plain.slice(start, pos + q.length + 72).replace(/\s+/g, ' ') + '…'
          : (doc.plain || '').slice(0, 100);
        hits.push({ doc, score, snip });
      }
    }
    hits.sort((a, b) => b.score - a.score);
    if (!hits.length) {
      els.searchResults.appendChild(el('div', 'search-empty', '未找到匹配「' + query.trim() + '」的内容'));
    } else {
      hits.slice(0, 10).forEach(h => {
        const btn = el('button', 'search-item');
        btn.type = 'button';
        btn.dataset.docId = h.doc.id;
        const title = el('div', 'si-title');
        title.appendChild(el('span', 'si-group', h.doc.groupTitle));
        title.appendChild(el('span', '', h.doc.shortTitle));
        btn.appendChild(title);
        btn.appendChild(el('div', 'si-snip', h.snip));
        btn.addEventListener('click', () => {
          els.searchResults.classList.remove('open');
          els.searchInput.value = '';
          location.hash = '#/doc/' + h.doc.id;
        });
        els.searchResults.appendChild(btn);
      });
    }
    els.searchResults.classList.add('open');
  }

  // Event bindings
  els.menuBtn.addEventListener('click', () => {
    const open = !els.sidebar.classList.contains('open');
    els.sidebar.classList.toggle('open', open);
    els.backdrop.classList.toggle('open', open);
  });
  els.backdrop.addEventListener('click', closeDrawer);
  els.brand.addEventListener('click', () => { location.hash = '#/doc/schedule'; closeDrawer(); });
  els.themeBtn.addEventListener('click', () => {
    applyTheme(state.theme === 'dark' ? 'light' : 'dark');
    renderMermaidBlocks();
  });

  els.searchInput.addEventListener('input', e => runSearch(e.target.value));
  els.searchInput.addEventListener('focus', e => { if (e.target.value.trim()) runSearch(e.target.value); });
  document.addEventListener('click', e => {
    if (!e.target.closest('.search-wrap')) els.searchResults.classList.remove('open');
  });
  document.addEventListener('keydown', e => {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
      e.preventDefault();
      els.searchInput.focus();
      els.searchInput.select();
    } else if (e.key === 'Escape') {
      els.searchResults.classList.remove('open');
      els.modal.classList.remove('open');
      closeDrawer();
    }
  });
  els.modalClose.addEventListener('click', () => els.modal.classList.remove('open'));
  els.modal.addEventListener('click', e => { if (e.target === els.modal) els.modal.classList.remove('open'); });

  window.addEventListener('hashchange', () => {
    const { docId, anchor } = parseHash();
    renderDoc(docId, anchor);
  });

  applyTheme(state.theme);
  buildSidebar();
  const initRoute = parseHash();
  renderDoc(initRoute.docId, initRoute.anchor);
})();
