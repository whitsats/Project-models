(function () {
  const DATA = window.SITE_DATA || { groups: [], docs: [], byId: {} };
  const REPO_URL = 'https://github.com/whitsats/Project-models';
  const RELEASE_URL = REPO_URL + '/releases/latest';

  const state = {
    docId: null,
    theme: localStorage.getItem('pm_theme_v2') || 'light',
    mermaidErrors: 0,
    renderSeq: 0,
    zoomScale: 1,
    tocHeadings: [],
    scrollTicking: false,
  };

  const els = {
    progress: document.getElementById('read-progress'),
    sidebar: document.getElementById('sidebar'),
    backdrop: document.getElementById('drawer-backdrop'),
    menuBtn: document.getElementById('btn-menu'),
    brand: document.getElementById('brand'),
    searchInput: document.getElementById('search-input'),
    searchResults: document.getElementById('search-results'),
    themeBtn: document.getElementById('btn-theme'),
    heroSlot: document.getElementById('hero-slot'),
    docHeader: document.getElementById('doc-header'),
    article: document.getElementById('article-body'),
    pager: document.getElementById('pager'),
    toc: document.getElementById('toc-list'),
    backTop: document.getElementById('back-top'),
    modal: document.getElementById('zoom-modal'),
    modalBody: document.getElementById('zoom-body'),
    modalClose: document.getElementById('zoom-close'),
    zoomIn: document.getElementById('zoom-in'),
    zoomOut: document.getElementById('zoom-out'),
    zoomReset: document.getElementById('zoom-reset'),
  };

  function el(tag, cls, text) {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text !== undefined && text !== null) n.textContent = String(text);
    return n;
  }

  function svgFrom(markup) {
    const parsed = new DOMParser().parseFromString(markup, 'image/svg+xml');
    return document.importNode(parsed.documentElement, true);
  }

  const ICON_SUN = '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/></svg>';
  const ICON_MOON = '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/></svg>';

  function applyTheme(theme) {
    state.theme = theme === 'dark' ? 'dark' : 'light';
    document.documentElement.setAttribute('data-theme', state.theme);
    localStorage.setItem('pm_theme_v2', state.theme);
    els.themeBtn.replaceChildren();
    els.themeBtn.appendChild(svgFrom(state.theme === 'dark' ? ICON_SUN : ICON_MOON));
    els.themeBtn.appendChild(el('span', '', state.theme === 'dark' ? '浅色' : '深色'));
  }

  function closeDrawer() {
    els.sidebar.classList.remove('open');
    els.backdrop.classList.remove('open');
  }

  function buildSidebar() {
    els.sidebar.replaceChildren();
    for (const group of DATA.groups) {
      const sec = el('div', 'nav-group');
      if (group.tone) sec.dataset.tone = group.tone;
      const head = el('div', 'nav-group-title');
      head.appendChild(el('span', 'nav-dot'));
      head.appendChild(el('span', '', group.title));
      sec.appendChild(head);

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

    const foot = el('div', 'sidebar-footer');
    foot.appendChild(el('strong', '', '学习与实操直达'));
    foot.appendChild(el('div', '', '全部 10 个微 Demo 均支持零 API Key 本机离线运行。'));
    const links = el('div', 'sidebar-footer-links');
    const c1 = el('a', 'sidebar-chip', 'AI 提示词');
    c1.href = '#/doc/prompts';
    c1.addEventListener('click', () => closeDrawer());
    const c2 = el('a', 'sidebar-chip', '离线阅读包');
    c2.href = RELEASE_URL;
    c2.target = '_blank';
    c2.rel = 'noopener noreferrer';
    const c3 = el('a', 'sidebar-chip', 'GitHub 源码');
    c3.href = REPO_URL;
    c3.target = '_blank';
    c3.rel = 'noopener noreferrer';
    links.append(c1, c2, c3);
    foot.appendChild(links);
    els.sidebar.appendChild(foot);
  }

  function highlightNav(id) {
    els.sidebar.querySelectorAll('.nav-link').forEach(a => {
      const active = a.dataset.docId === id;
      a.classList.toggle('active', active);
      if (active) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
  }

  function renderHero(doc) {
    els.heroSlot.replaceChildren();
    if (doc.id !== 'schedule') return;

    const card = el('section', 'hero-card');
    card.appendChild(el('div', 'hero-eyebrow', 'Java + AI 全栈简历项目 · 20 课实战讲义'));
    card.appendChild(el('div', 'hero-title', '把面试最爱追问的 11 类核心模块，讲成能看图复述的工程逻辑'));
    card.appendChild(
      el(
        'p',
        'hero-desc',
        '面向基础薄弱同学，不背底层源码。每课聚焦 5 层逻辑（业务痛点 → 请求流转 → 选型权衡 → 异常兜底 → 三层面试追问），配套 10 个零 API Key 可本机启动的单场景微 Demo。'
      )
    );

    const stats = el('div', 'hero-stats');
    const statItems = [
      ['20 课', '17 篇讲义 · 四段进阶'],
      ['60 张', 'Mermaid 架构与时序图'],
      ['10 个', '零 Key 微 Demo (8J+2P)'],
      ['11 母型', '覆盖 53 类跨行业换皮'],
    ];
    for (const [num, label] of statItems) {
      const box = el('div', 'stat-box');
      box.appendChild(el('div', 'stat-num', num));
      box.appendChild(el('div', 'stat-label', label));
      stats.appendChild(box);
    }
    card.appendChild(stats);

    const actions = el('div', 'hero-actions');
    const mkBtn = (text, href, cls, ext) => {
      const a = el('a', 'hero-btn' + (cls ? ' ' + cls : ''), text);
      a.href = href;
      if (ext) {
        a.target = '_blank';
        a.rel = 'noopener noreferrer';
      }
      return a;
    };
    actions.append(
      mkBtn('从第 1 课 M0 开始 →', '#/doc/m0', 'primary', false),
      mkBtn('AI 自学与面试提示词', '#/doc/prompts', '', false),
      mkBtn('公共术语小抄', '#/doc/glossary', '', false),
      mkBtn('下载离线包', RELEASE_URL, '', true)
    );
    card.appendChild(actions);
    els.heroSlot.appendChild(card);
  }

  function buildToc(doc) {
    els.toc.replaceChildren();
    state.tocHeadings = [];
    if (!doc.toc || !doc.toc.length) {
      els.toc.appendChild(el('div', 'search-empty', '本页无二级目录'));
      return;
    }
    for (const item of doc.toc) {
      const a = el('a', item.level === 3 ? 'lv3' : 'lv2', item.text);
      a.href = '#/doc/' + doc.id + '#' + encodeURIComponent(item.slug);
      a.dataset.slug = item.slug;
      a.addEventListener('click', ev => {
        ev.preventDefault();
        const target = document.getElementById(item.slug);
        if (target) target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
      els.toc.appendChild(a);
      const headingEl = document.getElementById(item.slug);
      if (headingEl) state.tocHeadings.push({ el: headingEl, link: a });
    }
    updateScrollState();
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

  function getMermaidThemeConfig() {
    const fontFamily = '"HarmonyOS Sans SC", "PingFang SC", "Microsoft YaHei UI", system-ui, sans-serif';
    if (state.theme === 'dark') {
      return {
        theme: 'base',
        themeVariables: {
          darkMode: true,
          background: '#13161b',
          fontFamily,
          fontSize: '13.5px',
          primaryColor: '#162c2b',
          primaryTextColor: '#ecfeff',
          primaryBorderColor: '#2dd4bf',
          secondaryColor: '#2a2216',
          secondaryTextColor: '#fef3c7',
          secondaryBorderColor: '#f59e0b',
          tertiaryColor: '#1e242e',
          tertiaryTextColor: '#e5e7eb',
          tertiaryBorderColor: '#475569',
          mainBkg: '#162c2b',
          nodeBorder: '#2dd4bf',
          clusterBkg: '#191d25',
          clusterBorder: '#374151',
          lineColor: '#94a3b8',
          textColor: '#e5e7eb',
          edgeLabelBackground: '#171a20',
          actorBkg: '#1c222b',
          actorBorder: '#2dd4bf',
          actorTextColor: '#f3f4f6',
          actorLineColor: '#64748b',
          signalColor: '#cbd5e1',
          signalTextColor: '#e5e7eb',
          labelBoxBkgColor: '#1c222b',
          labelBoxBorderColor: '#374151',
          labelTextColor: '#e5e7eb',
          noteBkgColor: '#2a2216',
          noteBorderColor: '#f59e0b',
          noteTextColor: '#fef3c7',
          activationBkgColor: '#1f3634',
          activationBorderColor: '#2dd4bf',
        },
      };
    }
    return {
      theme: 'base',
      themeVariables: {
        darkMode: false,
        background: '#fbfaf7',
        fontFamily,
        fontSize: '13.5px',
        primaryColor: '#edf7f5',
        primaryTextColor: '#132a27',
        primaryBorderColor: '#0f766e',
        secondaryColor: '#fef6eb',
        secondaryTextColor: '#451a03',
        secondaryBorderColor: '#d97706',
        tertiaryColor: '#f4f2ec',
        tertiaryTextColor: '#1f2937',
        tertiaryBorderColor: '#94a3b8',
        mainBkg: '#edf7f5',
        nodeBorder: '#0f766e',
        clusterBkg: '#f6f4ee',
        clusterBorder: '#cbd5e1',
        lineColor: '#475569',
        textColor: '#1f2937',
        edgeLabelBackground: '#ffffff',
        actorBkg: '#ffffff',
        actorBorder: '#0f766e',
        actorTextColor: '#111827',
        actorLineColor: '#94a3b8',
        signalColor: '#334155',
        signalTextColor: '#1f2937',
        labelBoxBkgColor: '#f6f4ee',
        labelBoxBorderColor: '#cbd5e1',
        labelTextColor: '#1f2937',
        noteBkgColor: '#fef9ec',
        noteBorderColor: '#d97706',
        noteTextColor: '#451a03',
        activationBkgColor: '#dff3ef',
        activationBorderColor: '#0f766e',
      },
    };
  }

  function openZoomModal(svg) {
    if (!svg) return;
    state.zoomScale = 1;
    els.modalBody.replaceChildren(svg.cloneNode(true));
    applyModalZoom();
    els.modal.classList.add('open');
  }

  function applyModalZoom() {
    const svg = els.modalBody.querySelector('svg');
    if (svg) svg.style.transform = 'scale(' + state.zoomScale.toFixed(2) + ')';
    els.zoomReset.textContent = Math.round(state.zoomScale * 100) + '%';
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
        const box = el('div', 'mermaid-err', 'Mermaid 引擎未加载。请检查是否完整保留了解压后的站点目录，或从仓库重新构建。图解源码：\n\n' + src);
        stage.replaceChildren(box);
      });
      state.mermaidErrors = cards.length;
      window.__SITE_MERMAID_STATUS__ = { docId: state.docId, count: cards.length, errors: cards.length, done: true };
      return;
    }

    const themeCfg = getMermaidThemeConfig();
    window.mermaid.initialize({
      startOnLoad: false,
      theme: themeCfg.theme,
      themeVariables: themeCfg.themeVariables,
      securityLevel: 'strict',
      flowchart: { htmlLabels: true, useMaxWidth: true, curve: 'basis', padding: 14 },
      sequence: { useMaxWidth: true, boxMargin: 10, messageMargin: 32 },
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
        const parsed = new DOMParser().parseFromString(out.svg, 'text/html');
        const svgEl = parsed.body.querySelector('svg');
        if (svgEl) {
          svgEl.querySelectorAll('script').forEach(s => s.remove());
          const imported = document.importNode(svgEl, true);
          imported.addEventListener('click', () => openZoomModal(imported));
          stage.replaceChildren(imported);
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

  // Zero-dependency safe single-pass syntax highlighter for code blocks (skip plain text / prompts)
  const HIGHLIGHT_LANGS = new Set([
    'java', 'python', 'py', 'sql', 'bash', 'sh', 'shell', 'powershell', 'ps1',
    'json', 'yaml', 'yml', 'js', 'javascript', 'ts', 'typescript', 'nginx', 'http', 'xml', 'dockerfile'
  ]);
  const TOKEN_RE = /(\/\/[^\n]*|#[^\n]*|--[^\n]*|\/\*[\s\S]*?\*\/)|("(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\\n])*')|(@[A-Za-z_][A-Za-z0-9_]*)|\b(public|private|protected|class|interface|record|enum|return|if|else|for|while|try|catch|finally|throw|new|final|static|void|boolean|int|long|String|var|val|async|await|def|import|from|as|with|yield|raise|in|not|and|or|None|True|False|true|false|null|SELECT|INSERT|UPDATE|DELETE|FROM|WHERE|AND|OR|ORDER|BY|LIMIT|SET|VALUES|JOIN|LEFT|ON|GROUP|HAVING|CREATE|TABLE|INDEX|UNIQUE|BEGIN|COMMIT|ROLLBACK|server|location|proxy_pass|proxy_buffering|upstream)\b|\b(\d+(?:\.\d+)?)\b/g;

  function highlightCodeBlocks() {
    els.article.querySelectorAll('.code-wrap pre code').forEach(codeEl => {
      const lang = (codeEl.dataset.lang || '').toLowerCase();
      if (!HIGHLIGHT_LANGS.has(lang)) return;
      const text = codeEl.textContent || '';
      if (!text || text.length > 16000) return;

      const frag = document.createDocumentFragment();
      let last = 0;
      TOKEN_RE.lastIndex = 0;
      let m;
      while ((m = TOKEN_RE.exec(text)) !== null) {
        if (m.index > last) frag.appendChild(document.createTextNode(text.slice(last, m.index)));
        let cls = '';
        if (m[1]) cls = 'tok-com';
        else if (m[2]) cls = 'tok-str';
        else if (m[3]) cls = 'tok-ann';
        else if (m[4]) cls = 'tok-kw';
        else if (m[5]) cls = 'tok-num';
        frag.appendChild(cls ? el('span', cls, m[0]) : document.createTextNode(m[0]));
        last = TOKEN_RE.lastIndex;
      }
      if (last < text.length) frag.appendChild(document.createTextNode(text.slice(last)));
      codeEl.replaceChildren(frag);
    });
  }

  function wireArticleActions() {
    els.article.querySelectorAll('[data-copy-code]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const code = btn.closest('.code-wrap')?.querySelector('pre code')?.textContent || '';
        try {
          await navigator.clipboard.writeText(code);
          btn.textContent = '已复制 ✓';
          btn.classList.add('copied');
          setTimeout(() => { btn.textContent = '复制'; btn.classList.remove('copied'); }, 1500);
        } catch {
          btn.textContent = '请手动复制';
          setTimeout(() => { btn.textContent = '复制'; }, 1500);
        }
      });
    });

    els.article.querySelectorAll('[data-copy-src]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const src = btn.closest('.mermaid-card')?.querySelector('.mermaid-src')?.textContent || '';
        try {
          await navigator.clipboard.writeText(src);
          btn.textContent = '已复制 ✓';
          btn.classList.add('copied');
          setTimeout(() => { btn.textContent = '复制源码'; btn.classList.remove('copied'); }, 1500);
        } catch {
          btn.textContent = '请手动复制';
          setTimeout(() => { btn.textContent = '复制源码'; }, 1500);
        }
      });
    });

    els.article.querySelectorAll('[data-zoom]').forEach(btn => {
      btn.addEventListener('click', () => {
        const svg = btn.closest('.mermaid-card')?.querySelector('.mermaid-stage svg');
        openZoomModal(svg);
      });
    });
  }

  function updateScrollState() {
    const scrollTop = window.scrollY || document.documentElement.scrollTop || 0;
    const docHeight = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    const pct = Math.min(100, Math.max(0, (scrollTop / docHeight) * 100));
    els.progress.style.width = pct.toFixed(1) + '%';
    els.backTop.classList.toggle('visible', scrollTop > 360);

    if (state.tocHeadings.length) {
      let active = state.tocHeadings[0];
      for (const item of state.tocHeadings) {
        if (item.el.getBoundingClientRect().top <= 112) {
          active = item;
        } else {
          break;
        }
      }
      for (const item of state.tocHeadings) {
        item.link.classList.toggle('active', item === active);
      }
    }
  }

  async function renderDoc(docId, anchor) {
    const doc = DATA.byId[docId] || DATA.docs[0];
    if (!doc) return;
    state.docId = doc.id;
    els.article.dataset.docId = doc.id;
    document.title = doc.shortTitle + ' · Java + AI 全栈简历项目讲义站';
    highlightNav(doc.id);
    renderHero(doc);

    els.docHeader.replaceChildren();
    els.docHeader.appendChild(el('span', 'pill', doc.groupTitle));
    if (doc.badge) els.docHeader.appendChild(el('span', 'pill', doc.badge));
    if (doc.demo) els.docHeader.appendChild(el('span', 'pill demo', '配套 Demo · ' + doc.demo));
    els.docHeader.appendChild(el('span', 'doc-source', doc.sourcePath));

    const parsed = new DOMParser().parseFromString('<div id="root">' + doc.html + '</div>', 'text/html');
    const root = parsed.getElementById('root');
    els.article.replaceChildren(...Array.from(root.childNodes).map(n => document.importNode(n, true)));

    highlightCodeBlocks();
    buildToc(doc);
    buildPager(doc);
    wireArticleActions();
    await renderMermaidBlocks();

    if (anchor) {
      const decoded = decodeURIComponent(anchor);
      const target = document.getElementById(decoded);
      if (target) {
        target.scrollIntoView({ behavior: 'auto', block: 'start' });
        updateScrollState();
        return;
      }
    }
    window.scrollTo({ top: 0, behavior: 'auto' });
    updateScrollState();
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
  els.brand.addEventListener('keydown', e => {
    if (e.key === 'Enter' || e.key === ' ') {
      e.preventDefault();
      location.hash = '#/doc/schedule';
      closeDrawer();
    }
  });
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

  els.zoomIn.addEventListener('click', () => {
    state.zoomScale = Math.min(2.2, state.zoomScale + 0.2);
    applyModalZoom();
  });
  els.zoomOut.addEventListener('click', () => {
    state.zoomScale = Math.max(0.6, state.zoomScale - 0.2);
    applyModalZoom();
  });
  els.zoomReset.addEventListener('click', () => {
    state.zoomScale = 1;
    applyModalZoom();
  });
  els.modalClose.addEventListener('click', () => els.modal.classList.remove('open'));
  els.modal.addEventListener('click', e => {
    if (e.target === els.modal) els.modal.classList.remove('open');
  });
  els.backTop.addEventListener('click', () => window.scrollTo({ top: 0, behavior: 'smooth' }));

  window.addEventListener('scroll', () => {
    if (state.scrollTicking) return;
    state.scrollTicking = true;
    requestAnimationFrame(() => {
      state.scrollTicking = false;
      updateScrollState();
    });
  }, { passive: true });

  window.addEventListener('hashchange', () => {
    const { docId, anchor } = parseHash();
    renderDoc(docId, anchor);
  });

  applyTheme(state.theme);
  buildSidebar();
  const initRoute = parseHash();
  renderDoc(initRoute.docId, initRoute.anchor);
})();
