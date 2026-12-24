// End-to-end smoke test against a running dev stack (frontend on :3000, backend on :8080).
// Requires: playwright-core (devDependency) + a local Chrome/Chromium.
//
//   node scripts/e2e-smoke.mjs
//
// Optional env: BASE_URL (default http://localhost:3000), CHROME_PATH,
//               ADMIN_EMAIL (default admin@example.com), ADMIN_PASSWORD (default admin123456)
import { chromium } from 'playwright-core'

const BASE = process.env.BASE_URL || 'http://localhost:3000'
const CHROME = process.env.CHROME_PATH || '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'
const EMAIL = process.env.ADMIN_EMAIL || 'admin@example.com'
const PASSWORD = process.env.ADMIN_PASSWORD || 'admin123456'

const stamp = Date.now()
const title = `E2E 测试文章 ${stamp}`
const commentText = `E2E 评论 ${stamp}`
const created = []

let failures = 0
function check(condition, label) {
  if (condition) {
    console.log(`  ✓ ${label}`)
  } else {
    failures++
    console.error(`  ✗ ${label}`)
  }
}

const browser = await chromium.launch({
  executablePath: CHROME,
  headless: true,
  args: ['--no-sandbox', '--disable-gpu'],
})

const context = await browser.newContext({ viewport: { width: 1280, height: 900 } })
const page = await context.newPage()

// JS exceptions are always failures. Resource-load console errors caused by the intentional
// 401 auth-guard probe and the XSS-test <img src=x> payload are expected.
const pageErrors = []
const resourceErrors = []
page.on('pageerror', (err) => pageErrors.push(`pageerror: ${err.message}`))
page.on('console', (msg) => {
  if (msg.type() === 'error') {
    const text = msg.text()
    if (text.includes('Failed to load resource')) resourceErrors.push(text)
    else pageErrors.push(`console: ${text}`)
  }
})

try {
  // ---------------------------------------------------------------- public home
  console.log('\n[1] 公开首页')
  await page.goto(BASE + '/', { waitUntil: 'networkidle' })
  const siteInfo = await page.request.get(BASE + '/api/site').then(r => r.json()).then(j => j.data || {})
  const siteTitle = siteInfo.site_title || '我的技术博客'
  check((await page.title()).includes(siteTitle), '首页标题包含站点名')
  check(await page.locator('header').isVisible(), '站点头部可见')

  // dark mode toggle
  check(await page.locator('html.dark').count() === 1, '默认暗色科技主题')
  await page.locator('header button[aria-label^="切换到"]').click()
  await page.waitForTimeout(300)
  check(await page.locator('html.dark').count() === 0, '可切换到浅色主题')
  await page.locator('header button[aria-label^="切换到"]').click()
  await page.waitForTimeout(300)
  check(await page.locator('html.dark').count() === 1, '可切换回暗色主题')

  // footer removed; search moved into the header with a hotkey
  check(await page.locator('footer').count() === 0, '页面底部页脚内容已移除')
  const topNav = (await page.locator('header nav').first().innerText()).replace(/\s+/g, ' ')
  check(!topNav.includes('搜索'), '导航中没有独立搜索菜单项')
  check(topNav.includes('首页') && topNav.includes('标签'), '导航项仍保留')
  check(!topNav.includes('关于'), '导航中没有关于菜单项')
  const aboutRes = await page.request.get(BASE + '/about')
  check(aboutRes.status() === 404, '关于页面已删除（/about 返回 404）')

  const shortcut = process.platform === 'darwin' ? 'Meta+k' : 'Control+k'
  await page.keyboard.press(shortcut)
  const dialog = page.locator('[role="dialog"][aria-label="站内搜索"]')
  await dialog.waitFor({ state: 'visible', timeout: 5000 })
  check(await dialog.isVisible(), '快捷键唤起顶部搜索框')
  check(
    await page.evaluate(() => document.activeElement?.getAttribute('aria-label') === '搜索关键词'),
    '搜索框自动获得焦点',
  )
  await page.keyboard.type('Nuxt')
  await page.locator('[role="dialog"] button', { hasText: '在 Nuxt 3 中安全地渲染 Markdown' }).first().waitFor({ timeout: 8000 })
  check(true, '顶部搜索框实时返回结果')
  await page.keyboard.press('Enter')
  await page.waitForURL(/\/search\?q=Nuxt/, { timeout: 10000 })
  check(new URL(page.url()).searchParams.get('q') === 'Nuxt', '回车跳转到搜索结果页')
  await page.goto(BASE + '/', { waitUntil: 'networkidle' })

  // ---------------------------------------------------------------- admin auth guard
  console.log('\n[2] 未登录访问后台应跳转登录')
  await page.goto(BASE + '/admin', { waitUntil: 'networkidle' })
  await page.waitForURL(/\/admin\/login/, { timeout: 15000 })
  check(page.url().includes('/admin/login'), '被重定向到 /admin/login')

  // ---------------------------------------------------------------- login
  console.log('\n[3] 管理员登录')
  await page.fill('#login-email', EMAIL)
  await page.fill('#login-password', PASSWORD)
  await page.locator('form button[type=submit]').click()
  await page.waitForURL(/\/admin(\/)?$/, { timeout: 15000 })
  await page.getByRole('heading', { name: '仪表盘' }).waitFor({ state: 'visible', timeout: 15000 })
  check(await page.getByRole('heading', { name: '仪表盘' }).isVisible(), '登录后进入仪表盘')

  // ---------------------------------------------------------------- create article
  console.log('\n[4] 后台新建并发布文章')
  await page.goto(BASE + '/admin/posts/new', { waitUntil: 'networkidle' })
  await page.fill('#article-title', title)
  const md = [
    '## 这是二级标题',
    '',
    '一段 **加粗** 的正文，包含代码：',
    '',
    '```java',
    'public class Demo { public static void main(String[] args) {} }',
    '```',
    '',
    '- 列表项 A',
    '- 列表项 B',
    '',
    '## 第二部分',
    '',
    '更多内容。',
  ].join('\n')
  await page.locator('textarea.font-mono').fill(md)
  await page.selectOption('#article-status', 'PUBLISHED')
  await page.getByRole('button', { name: '创建文章' }).click()
  await page.waitForURL(/\/admin\/posts\/\d+\/edit/, { timeout: 20000 })
  await page.waitForFunction(
    (expected) => document.querySelector('#article-title')?.value === expected,
    title,
    { timeout: 15000 },
  ).catch(() => {})
  check(await page.inputValue('#article-title') === title, '创建成功后跳转到编辑页且内容回填')

  const articleId = Number(page.url().match(/\/admin\/posts\/(\d+)\/edit/)[1])
  const listed = await page.request.get(`${BASE}/api/articles?q=${encodeURIComponent('E2E 测试文章')}`)
  const listJson = await listed.json()
  const createdArticle = listJson.data?.list?.find((a) => a.id === articleId)
  check(!!createdArticle, '新文章出现在公开文章列表 API 中')
  if (!createdArticle) throw new Error('created article not found; aborting')
  created.push(createdArticle.id)

  // ---------------------------------------------------------------- public detail rendering
  console.log('\n[5] 公开文章详情渲染')
  await page.goto(`${BASE}/posts/${createdArticle.slug}`, { waitUntil: 'networkidle' })
  check(await page.getByRole('heading', { name: title, level: 1 }).isVisible(), '文章标题 H1 正确')
  check(await page.locator('.article-prose pre.hljs-block').count() > 0, '代码块保留 hljs 样式 class')
  check(await page.locator('.article-prose h2#这是二级标题').count() === 1, 'Markdown 标题带锚点 id')
  check(await page.locator('.article-prose table, .article-prose ul').count() > 0, 'Markdown 列表渲染')
  const tocVisible = await page.locator('nav a[href^="#"]').count() > 0
  check(tocVisible, '目录 TOC 生成')

  // XSS sanitize: insert a script through the API, public page must not execute it
  const xss = await page.request.post(`${BASE}/api/admin/articles`, {
    data: {
      title: 'E2E XSS 检查',
      content: 'hello <script>window.__xss=1</script> <img src=x onerror="window.__xss=2">',
      status: 'PUBLISHED',
    },
  })
  const xssJson = await xss.json()
  if (xssJson.code === 0) {
    created.push(xssJson.data.id)
    await page.goto(`${BASE}/posts/${xssJson.data.slug}`, { waitUntil: 'networkidle' })
    const xssFlag = await page.evaluate(() => window.__xss)
    check(xssFlag === undefined, 'Markdown 中的脚本/内联事件被消毒')
    check(await page.locator('.article-prose script').count() === 0, '渲染结果不含 script 标签')
  } else {
    check(false, '创建 XSS 测试文章失败: ' + xssJson.message)
  }

  // ---------------------------------------------------------------- comment submit + moderation
  console.log('\n[6] 评论提交 → 后台审核 → 公开可见')
  await page.goto(`${BASE}/posts/${createdArticle.slug}`, { waitUntil: 'networkidle' })
  await page.fill('input[placeholder="昵称 *"]', 'E2E 访客')
  await page.fill('textarea[placeholder^="写下你的评论"]', commentText)
  await page.getByRole('button', { name: '发表评论' }).click()
  await page.waitForSelector('text=评论已提交', { timeout: 10000 })
  check(true, '评论提交后提示待审核')

  await page.goto(`${BASE}/admin/comments`, { waitUntil: 'networkidle' })
  const commentCard = page.locator('article', { hasText: commentText })
  await commentCard.first().waitFor({ timeout: 10000 })
  await commentCard.first().getByRole('button', { name: '通过' }).click()
  await page.waitForTimeout(800)

  await page.goto(`${BASE}/posts/${createdArticle.slug}`, { waitUntil: 'networkidle' })
  check(await page.getByText(commentText).first().isVisible(), '审核通过后评论公开显示')

  // ---------------------------------------------------------------- admin list + search
  console.log('\n[7] 搜索与后台列表')
  const search = await page.request.get(`${BASE}/api/search?q=${encodeURIComponent('E2E 测试文章')}`)
  const searchJson = await search.json()
  check(searchJson.data.total >= 1, '站内搜索能搜到新文章')
  await page.goto(`${BASE}/search?q=${encodeURIComponent('E2E 测试文章')}`, { waitUntil: 'networkidle' })
  check(await page.getByText(title).first().isVisible(), '搜索页渲染结果')

  await page.goto(BASE + '/admin/posts', { waitUntil: 'networkidle' })
  check(await page.getByText(title).first().isVisible(), '后台文章列表可见新文章')

  // ---------------------------------------------------------------- mobile viewport
  console.log('\n[8] 移动端响应式')
  await page.setViewportSize({ width: 390, height: 844 })
  await page.goto(BASE + '/', { waitUntil: 'networkidle' })
  check(await page.locator('button[aria-label="切换导航菜单"]').isVisible(), '移动端显示汉堡菜单')
  check(await page.locator('header nav').first().isHidden(), '移动端桌面导航隐藏')
  await page.locator('button[aria-label="切换导航菜单"]').click()
  await page.waitForTimeout(200)
  check(await page.locator('header nav').last().isVisible(), '移动端菜单可展开')
  await page.screenshot({ path: '/tmp/shot-mobile-home.png', fullPage: false })

  // ---------------------------------------------------------------- cleanup
  console.log('\n[9] 清理测试数据')
  for (const id of created) {
    const res = await page.request.delete(`${BASE}/api/admin/articles/${id}`)
    if (!res.ok()) console.error(`  cleanup failed for article ${id}: HTTP ${res.status()} ${await res.text()}`)
  }
  check(await page.request.get(`${BASE}/api/articles?q=${encodeURIComponent('E2E 测试文章')}`).then(r => r.json()).then(j => j.data.total === 0), '测试文章已清理')

  check(pageErrors.length === 0, '浏览器无 JavaScript 异常')
  if (pageErrors.length) console.error(pageErrors.slice(0, 10).join('\n'))
  console.log(`  (忽略了 ${resourceErrors.length} 条预期内的资源加载 console 报错：401 守卫 / XSS 测试载荷)`)
} catch (err) {
  failures++
  console.error('\nE2E 运行异常:', err)
  try { await page.screenshot({ path: '/tmp/e2e-failure.png', fullPage: true }) } catch {}
} finally {
  await browser.close()
}

console.log(failures === 0 ? '\n✅ E2E smoke passed' : `\n❌ E2E smoke failed (${failures} checks)`)
process.exit(failures === 0 ? 0 : 1)
