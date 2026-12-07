# site — 轻量网页文档站（零依赖构建 + 离线原生渲染 Mermaid）

本目录将仓库中的 **20 课授课总表、公共术语小抄、Gate 1 冻结清单以及全部 17 篇讲义（`M0–M16`，共 20 课，49 张 Mermaid 图）** 编译为可直接本机打开的轻量静态网页文档站（总计 20 篇页面），**不改动任何源 Markdown 文件**。

## 1. 一键构建与本机预览

```bash
# 1) 构建静态产物到 site/dist/（零 npm install，耗时 < 1 秒）
node site/build.mjs

# 2) 本机预览（仅绑定 127.0.0.1，默认端口 18080，可用 SITE_PORT 覆盖）
node site/serve.mjs
# 浏览器打开 http://127.0.0.1:18080/
```

- 也可直接双击打开 `site/dist/index.html`（静态数据内联到 `data.js`，支持 `file://` 直接阅读）。
- 功能：直接按 **20 课（总纲 / Java 后端 / AI 与 Agent / 上线与面试）** 组织侧边栏导航（不按周）、全站实时搜索（`Ctrl+K`）、Mermaid 原生明暗主题渲染与弹窗放大投屏、代码块一键复制、移动端 414px 抽屉导航（0 横向溢出）。

## 2. 离线 Mermaid 引擎说明

`node site/build.mjs` 会按顺序自动探测本机已缓存的 `mermaid.min.js` 并拷贝至 `site/dist/vendor/mermaid.min.js`（已加入 `.gitignore`，不污染 Git）：
1. `site/vendor/mermaid.min.js`（手动放置优先）
2. `site/node_modules/mermaid/dist/mermaid.min.js`
3. 本机 `npm` / `npx` 缓存中的 `@mermaid-js/mermaid-cli` 附带引擎（如跑过 `npx -y @mermaid-js/mermaid-cli@11.4.2` 即可自动命中）

若本机无任何本地缓存，构建后的页面会自动回退到 `jsdelivr` CDN；完全无网环境只需把一份 `mermaid.min.js` 放到 `site/vendor/mermaid.min.js` 后重新运行 `node site/build.mjs`。

## 3. 可选：用 `pandoc` 导出单讲打印版 / Word

浏览器内直接 `Ctrl+P` 已自带打印样式（自动隐藏侧边栏与工具栏）。如需导出 `.docx` 纸质/发群版，可用本机已安装的 `pandoc`（不把大体积导出文件入库）：

```powershell
# 示例：将任意单讲导出为 Word（先用 mmdc 导图或直接保留逻辑大纲）
pandoc 01-java-backend/M4-inventory-concurrency.md -o .tmp/M4-inventory-concurrency.docx --toc
```
