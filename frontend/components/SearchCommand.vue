<script setup lang="ts">
import type { ApiResponse, Article, PageResult, Tag } from '~/types'

const router = useRouter()
const open = ref(false)
const query = ref('')
const inputEl = ref<HTMLInputElement | null>(null)
const results = ref<Article[]>([])
const tags = ref<Tag[]>([])
const loading = ref(false)
const searched = ref(false)
const isMac = ref(false)

let debounceTimer: ReturnType<typeof setTimeout> | null = null
let requestSeq = 0

onMounted(() => {
  isMac.value = /Mac|iPhone|iPad/i.test(navigator.platform || navigator.userAgent)
  window.addEventListener('keydown', handleGlobalKeydown)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleGlobalKeydown)
  if (debounceTimer) clearTimeout(debounceTimer)
  if (import.meta.client) document.body.style.overflow = ''
})

function handleGlobalKeydown(event: KeyboardEvent) {
  const mod = event.metaKey || event.ctrlKey
  if (mod && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    if (open.value) closePalette()
    else openPalette()
    return
  }
  if (event.key === 'Escape' && open.value) {
    event.preventDefault()
    closePalette()
  }
}

function openPalette() {
  open.value = true
  query.value = ''
  results.value = []
  searched.value = false
  loading.value = false
  if (tags.value.length === 0) loadTags()
  if (import.meta.client) document.body.style.overflow = 'hidden'
  nextTick(() => inputEl.value?.focus())
}

function closePalette() {
  open.value = false
  if (import.meta.client) document.body.style.overflow = ''
}

async function loadTags() {
  try {
    const res = await $fetch<ApiResponse<Tag[]>>('/api/tags')
    tags.value = (res.data || []).filter(t => (t.articleCount ?? 0) > 0).slice(0, 8)
  } catch {
    // Quick links are optional; ignore failures.
  }
}

watch(query, (value) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  const keyword = value.trim()
  if (!keyword) {
    requestSeq++
    results.value = []
    searched.value = false
    loading.value = false
    return
  }
  loading.value = true
  debounceTimer = setTimeout(() => search(keyword), 220)
})

async function search(keyword: string) {
  const seq = ++requestSeq
  try {
    const res = await $fetch<ApiResponse<PageResult<Article>>>('/api/search', {
      query: { q: keyword, page: 1, size: 5 },
    })
    if (seq !== requestSeq) return
    results.value = res.data?.list || []
  } catch {
    if (seq === requestSeq) results.value = []
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      searched.value = true
    }
  }
}

function submit() {
  const keyword = query.value.trim()
  if (!keyword) return
  closePalette()
  router.push({ path: '/search', query: { q: keyword } })
}

function goArticle(slug: string) {
  closePalette()
  router.push(`/posts/${slug}`)
}

function goTag(slug: string) {
  closePalette()
  router.push(`/tags/${slug}`)
}
</script>

<template>
  <div>
    <!-- desktop trigger -->
    <button
      type="button"
      class="tech-mono hidden h-9 items-center gap-2 rounded-lg border border-slate-300/80 bg-white/60 px-3 text-[11px] text-slate-500 transition hover:border-cyan-400/70 hover:text-slate-800 dark:border-white/10 dark:bg-white/[0.04] dark:text-slate-400 dark:hover:border-cyan-400/40 dark:hover:text-slate-200 sm:flex"
      aria-label="打开搜索（⌘K）"
      @click="openPalette"
    >
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" class="h-3.5 w-3.5 text-cyan-500">
        <path stroke-linecap="round" d="m21 21-4.35-4.35M17 11a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z" />
      </svg>
      <span>搜索</span>
      <kbd class="ml-2 rounded border border-slate-300/70 px-1.5 py-0.5 text-[10px] leading-none text-slate-400 dark:border-white/15">{{ isMac ? '⌘ K' : 'Ctrl K' }}</kbd>
    </button>

    <!-- mobile trigger -->
    <button
      type="button"
      class="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 transition hover:bg-slate-100 hover:text-slate-900 dark:text-slate-300 dark:hover:bg-white/5 sm:hidden"
      aria-label="打开搜索"
      @click="openPalette"
    >
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" class="h-5 w-5">
        <path stroke-linecap="round" d="m21 21-4.35-4.35M17 11a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z" />
      </svg>
    </button>

    <Teleport to="body">
      <Transition name="fade">
        <div
          v-if="open"
          class="fixed inset-0 z-[70] flex items-start justify-center bg-slate-950/60 px-4 pt-[12vh] backdrop-blur-sm"
          @click.self="closePalette"
        >
          <div
            class="w-full max-w-xl overflow-hidden rounded-2xl border border-cyan-500/20 bg-white shadow-2xl shadow-cyan-500/10 dark:bg-[#0a1120]"
            role="dialog"
            aria-modal="true"
            aria-label="站内搜索"
          >
            <div class="flex items-center gap-3 border-b border-slate-200/80 px-4 dark:border-white/10">
              <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" class="h-5 w-5 shrink-0 text-cyan-500">
                <path stroke-linecap="round" d="m21 21-4.35-4.35M17 11a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z" />
              </svg>
              <input
                ref="inputEl"
                v-model="query"
                type="search"
                class="h-14 min-w-0 flex-1 bg-transparent text-base text-slate-900 outline-none placeholder:text-slate-400 dark:text-slate-100 dark:placeholder:text-slate-500"
                placeholder="搜索文章标题或正文…"
                aria-label="搜索关键词"
                autocomplete="off"
                spellcheck="false"
                @keydown.enter.prevent="submit"
                @keydown.esc.stop="closePalette"
              >
              <kbd class="hidden rounded border border-slate-300/70 px-1.5 py-0.5 font-mono text-[10px] text-slate-400 sm:block dark:border-white/15">esc</kbd>
            </div>

            <div class="max-h-[52vh] overflow-y-auto p-2">
              <div v-if="loading" class="flex items-center gap-2 px-3 py-6 text-sm text-slate-500">
                <span class="h-4 w-4 animate-spin rounded-full border-2 border-cyan-400 border-t-transparent" />
                搜索中…
              </div>

              <ul v-else-if="results.length" class="space-y-1">
                <li v-for="item in results" :key="item.id">
                  <button
                    type="button"
                    class="group flex w-full items-start gap-3 rounded-lg px-3 py-2.5 text-left transition hover:bg-cyan-50 dark:hover:bg-cyan-500/10"
                    @click="goArticle(item.slug)"
                  >
                    <span class="mt-1 shrink-0 font-mono text-[10px] text-cyan-600/70">›</span>
                    <span class="min-w-0">
                      <span class="block truncate text-sm font-medium text-slate-800 group-hover:text-cyan-700 dark:text-slate-200 dark:group-hover:text-cyan-300">
                        {{ item.title }}
                      </span>
                      <span class="mt-0.5 block truncate font-mono text-[11px] text-slate-400">
                        {{ formatDate(item.publishAt || item.createdAt) }} · {{ item.excerpt }}
                      </span>
                    </span>
                  </button>
                </li>
              </ul>

              <div v-else-if="searched && query.trim()" class="px-3 py-8 text-center text-sm text-slate-500">
                没有找到相关文章，换个关键词试试。
              </div>

              <div v-else-if="!query.trim()" class="px-2 py-1">
                <template v-if="tags.length">
                  <p class="tech-kicker px-2 pt-2">// 快捷入口</p>
                  <div class="mt-3 flex flex-wrap gap-1.5 px-2">
                    <button v-for="tag in tags" :key="tag.id" type="button" class="tech-chip" @click="goTag(tag.slug)">
                      # {{ tag.name }}
                    </button>
                  </div>
                </template>
                <p class="mt-4 px-2 pb-2 text-xs text-slate-400">输入关键词开始搜索</p>
              </div>
            </div>

            <div class="flex items-center justify-between border-t border-slate-200/80 px-4 py-2 font-mono text-[10px] uppercase tracking-wider text-slate-400 dark:border-white/10">
              <span>↵ 查看全部结果</span>
              <span>{{ isMac ? '⌘' : 'Ctrl' }} + K 打开 · esc 关闭</span>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>
