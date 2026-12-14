# site — 轻量网页文档站（零依赖构建 + 离线原生渲染 Mermaid）

本目录将仓库中的 **20 课授课总表、学生分发与 AI 提示词、公共术语小抄、Gate 1 冻结清单以及全部 17 篇讲义（`M0–M16`，共 20 课，60 张 Mermaid 图）** 编译为可直接本机打开的轻量静态网页文档站（总计 21 篇页面），**不改动任何源 Markdown 文件**。

## 1. 一键构建与本机预览

```bash
# 1) 构建静态产物到 site/dist/（零 npm install，耗时 < 1 秒）
node site/build.mjs

# 2) 本机预览（仅绑定 127.0.0.1，默认端口 18080，可用 SITE_PORT 覆盖）
node site/serve.mjs
# 浏览器打开 http://127.0.0.1:18080/
```

- 也可直接双击打开 `site/dist/index.html`（静态数据内联到 `data.js`，支持 `file://` 直接阅读）。
- **当前构建口径（2026-12-14）**：21 页（4 篇总览/提示词速查 + 17 篇讲义）/ **60 张 Mermaid 图**，`offlineMermaid=bundled`（仓库随附引擎，断网可构建可取图）。改动任意讲义 Markdown 后重跑一次 `node site/build.mjs` 即可。
- 功能：按 **20 课（总纲 / Java 后端 / AI 与 Agent / 上线与面试）** 组织侧边栏导航（不按周）、暖纸亮色/炭灰暗色双主题（默认亮色阅读主题）、自定义 Mermaid 配色与弹窗缩放、零依赖轻量代码语法高亮、右栏 TOC 实时滚动高亮、全站实时搜索（`Ctrl+K`）、移动端 414px 抽屉导航（0 横向溢出）。

## 2. 离线 Mermaid 引擎说明

仓库的 `site/vendor/` 随附 npm `mermaid@11.17.2` 的 `dist/mermaid.min.js` 和 [MIT 许可证](./vendor/mermaid.LICENSE)。`node site/build.mjs` 将两份文件复制到 `site/dist/vendor/`，整个过程可以断网执行，也无需预先准备 npm 缓存。

给学生分发时，请打包整个 `site/dist/`。解压后双击 `index.html`，即可离线看讲义、搜索和放大图解。

## 3. 可选：用 `pandoc` 导出单讲打印版 / Word

浏览器内直接 `Ctrl+P` 已自带打印样式（自动隐藏侧边栏与工具栏）。如需导出 `.docx` 纸质/发群版，可用本机已安装的 `pandoc`（不把大体积导出文件入库）：

```powershell
# 示例：将任意单讲导出为 Word（先用 mmdc 导图或直接保留逻辑大纲）
pandoc 01-java-backend/M4-inventory-concurrency.md -o .tmp/M4-inventory-concurrency.docx --toc
```
