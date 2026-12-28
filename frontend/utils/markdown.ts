import MarkdownIt, { type StateCore, type Token } from 'markdown-it'
import hljs from 'highlight.js/lib/common'
import sanitizeHtml from 'sanitize-html'

export interface Heading {
  level: number
  text: string
  id: string
}

export interface RenderedMarkdown {
  html: string
  headings: Heading[]
}

function escapeHtml(str: string): string {
  return str
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

function slugifyHeading(text: string): string {
  return text
    .trim()
    .toLowerCase()
    .replace(/[^\p{L}\p{N}\s-]/gu, '')
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-')
    .replace(/^-|-$/g, '')
}

function extractHeadingText(inline: Token | undefined): string {
  if (!inline) return ''
  if (!inline.children || inline.children.length === 0) return inline.content.trim()
  return inline.children.map((child: Token) => child.content).join('').trim()
}

const SANITIZE_OPTIONS: sanitizeHtml.IOptions = {
  allowedTags: [
    'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'a', 'ul', 'ol', 'li', 'blockquote',
    'pre', 'code', 'span', 'img', 'table', 'thead', 'tbody', 'tr', 'th', 'td',
    'hr', 'br', 'strong', 'em', 'del', 's', 'input', 'details', 'summary',
    'figure', 'figcaption', 'sup', 'sub', 'kbd', 'div',
  ],
  allowedAttributes: {
    a: ['href', 'title', 'target', 'rel'],
    img: ['src', 'alt', 'title', 'width', 'height', 'loading'],
    pre: ['class'],
    code: ['class'],
    span: ['class'],
    div: ['class'],
    th: ['align'],
    td: ['align'],
    input: ['type', 'checked', 'disabled'],
    '*': ['id'],
  },
  allowedSchemes: ['http', 'https', 'mailto'],
  allowedSchemesByTag: { img: ['http', 'https'] },
  allowProtocolRelative: false,
}

let mdInstance: InstanceType<typeof MarkdownIt> | null = null

function getMarkdownIt(): InstanceType<typeof MarkdownIt> {
  if (mdInstance) return mdInstance
  const md = new MarkdownIt({
    html: true,
    linkify: true,
    breaks: false,
    highlight(code: string, lang: string): string {
      let body: string
      if (lang && hljs.getLanguage(lang)) {
        try {
          body = hljs.highlight(code, { language: lang, ignoreIllegals: true }).value
        } catch {
          body = escapeHtml(code)
        }
      } else {
        body = escapeHtml(code)
      }
      const safeLang = escapeHtml((lang || 'text').toLowerCase())
      return `<pre class="hljs-block"><code class="hljs language-${safeLang}">${body}</code></pre>`
    },
  })

  // Stable, unique ids for h2/h3 so the article page can build a TOC.
  md.core.ruler.push('heading_ids', (state: StateCore) => {
    const used = new Set<string>()
    for (let i = 0; i < state.tokens.length; i++) {
      const token = state.tokens[i]
      if (token.type === 'heading_open' && (token.tag === 'h2' || token.tag === 'h3')) {
        const text = extractHeadingText(state.tokens[i + 1])
        const baseSlug = slugifyHeading(text) || 'section'
        let slug = baseSlug
        let suffix = 1
        while (used.has(slug)) {
          slug = `${baseSlug}-${suffix}`
          suffix += 1
        }
        used.add(slug)
        token.attrSet('id', slug)
      }
    }
  })

  // Wrap tables in a scroll container so desktop keeps full width while narrow screens scroll cleanly.
  const defaultTableOpen = md.renderer.rules.table_open
  md.renderer.rules.table_open = (tokens, idx, options, env, self) => {
    const inner = defaultTableOpen
      ? defaultTableOpen(tokens, idx, options, env, self)
      : self.renderToken(tokens, idx, options)
    return `<div class="table-scroll">${inner}`
  }
  const defaultTableClose = md.renderer.rules.table_close
  md.renderer.rules.table_close = (tokens, idx, options, env, self) => {
    const inner = defaultTableClose
      ? defaultTableClose(tokens, idx, options, env, self)
      : self.renderToken(tokens, idx, options)
    return `${inner}</div>`
  }

  mdInstance = md
  return md
}

export function renderMarkdown(source?: string | null): RenderedMarkdown {
  const md = getMarkdownIt()
  const tokens = md.parse(source ?? '', {})
  const headings: Heading[] = []
  for (let i = 0; i < tokens.length; i++) {
    const token = tokens[i]
    if (token.type === 'heading_open' && (token.tag === 'h2' || token.tag === 'h3')) {
      const text = extractHeadingText(tokens[i + 1])
      headings.push({ level: Number(token.tag.slice(1)), text, id: String(token.attrGet('id') ?? '') })
    }
  }
  const rawHtml = md.renderer.render(tokens, md.options, {})
  return { html: sanitizeHtml(rawHtml, SANITIZE_OPTIONS), headings }
}

export function renderMarkdownUnsafeHtml(source?: string | null): string {
  // Same pipeline; exported name documents that the result is already sanitised.
  return renderMarkdown(source).html
}
