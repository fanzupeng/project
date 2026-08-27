/**
 * Markdown 渲染工具
 * - markdown-it 渲染 + DOMPurify 消毒（XSS 安全）
 * - highlight.js 代码高亮（按需注册语言控制包体积）
 * - 惰性单例：首次使用时才初始化 MarkdownIt
 */
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js/lib/core'
import javascript from 'highlight.js/lib/languages/javascript'
import json from 'highlight.js/lib/languages/json'
import bash from 'highlight.js/lib/languages/bash'
import xml from 'highlight.js/lib/languages/xml'
import DOMPurify from 'dompurify'

hljs.registerLanguage('javascript', javascript)
hljs.registerLanguage('json', json)
hljs.registerLanguage('bash', bash)
hljs.registerLanguage('xml', xml) // 覆盖 html / div / p 等

let md = null

function getMd() {
  if (!md) {
    md = new MarkdownIt({
      html: false, // 原始 HTML 不解析，配合 DOMPurify 双保险
      linkify: true,
      breaks: true, // 让 AI 回复的换行生效
      highlight(str, lang) {
        if (lang && hljs.getLanguage(lang)) {
          try {
            return `<pre class="hljs"><code>${hljs.highlight(str, { language: lang, ignoreIllegals: true }).value}</code></pre>`
          } catch {
            /* 高亮失败走兜底转义 */
          }
        }
        return `<pre class="hljs"><code>${md.utils.escapeHtml(str)}</code></pre>`
      }
    })
  }
  return md
}

/**
 * 渲染 Markdown → 已消毒的 HTML 字符串
 * @param {string} text 原始文本
 * @returns {string} 安全 HTML
 */
export function renderMarkdown(text) {
  if (!text) return ''
  return DOMPurify.sanitize(getMd().render(text))
}
