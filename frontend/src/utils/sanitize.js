/**
 * 极简 HTML 清洗：攻略正文由用户提交、详情页 v-html 渲染，必须收口。
 * 只保留排版必需的标签与属性，去掉 script/style/iframe、on* 事件和内联 javascript: 协议。
 */
const ALLOWED_TAGS = new Set([
  'P', 'BR', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'STRONG', 'B', 'EM', 'I', 'U', 'S', 'DEL', 'SUB', 'SUP',
  'UL', 'OL', 'LI', 'BLOCKQUOTE', 'PRE', 'CODE', 'HR', 'DIV', 'SPAN', 'FIGURE', 'FIGCAPTION',
  'A', 'IMG', 'TABLE', 'THEAD', 'TBODY', 'TR', 'TH', 'TD'
])
const ALLOWED_ATTR = new Set([
  'href', 'src', 'alt', 'title', 'target', 'rel', 'colspan', 'rowspan', 'style', 'class', 'width', 'height'
])
const DROP_WITH_CONTENT = new Set(['SCRIPT', 'STYLE', 'IFRAME', 'OBJECT', 'EMBED', 'FORM', 'INPUT', 'LINK', 'META'])

function cleanNode(node) {
  for (const child of Array.from(node.childNodes)) {
    if (child.nodeType === Node.TEXT_NODE) continue
    if (child.nodeType !== Node.ELEMENT_NODE) { child.remove(); continue }
    if (DROP_WITH_CONTENT.has(child.tagName)) { child.remove(); continue }
    if (!ALLOWED_TAGS.has(child.tagName)) {
      // 不认识的标签只拆壳、保留文字，避免把用户内容整段吞掉
      const frag = document.createDocumentFragment()
      while (child.firstChild) frag.appendChild(child.firstChild)
      child.replaceWith(frag)
      cleanNode(node)
      continue
    }
    for (const attr of Array.from(child.attributes)) {
      const name = attr.name.toLowerCase()
      const value = (attr.value || '').replace(/\s+/g, '').toLowerCase()
      if (!ALLOWED_ATTR.has(name) || name.startsWith('on')) { child.removeAttribute(attr.name); continue }
      if ((name === 'href' || name === 'src') && (value.startsWith('javascript:') || value.startsWith('data:text/html'))) {
        child.removeAttribute(attr.name)
      }
      if (name === 'style' && (value.includes('expression(') || value.includes('javascript:'))) {
        child.removeAttribute(attr.name)
      }
    }
    if (child.tagName === 'A') {
      child.setAttribute('rel', 'noopener noreferrer')
      if (child.getAttribute('target') === '_blank' || !child.getAttribute('target')) {
        child.setAttribute('target', '_blank')
      }
    }
    cleanNode(child)
  }
}

export function sanitizeHtml(html) {
  if (!html) return ''
  const doc = new DOMParser().parseFromString(`<body>${html}</body>`, 'text/html')
  cleanNode(doc.body)
  return doc.body.innerHTML
}
