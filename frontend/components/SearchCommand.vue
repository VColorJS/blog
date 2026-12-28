<script setup lang="ts">
import { AlertCircle, CornerDownLeft, RotateCw, Search, X } from 'lucide-vue-next'
import type { ApiResponse, Article, PageResult, Tag } from '~/types'

const router = useRouter()
const open = ref(false)
const query = ref('')
const inputEl = ref<HTMLInputElement | null>(null)
const dialogEl = ref<HTMLElement | null>(null)
const desktopTriggerEl = ref<HTMLButtonElement | null>(null)
const mobileTriggerEl = ref<HTMLButtonElement | null>(null)
const results = ref<Article[]>([])
const tags = ref<Tag[]>([])
const loading = ref(false)
const searched = ref(false)
const searchError = ref('')
const activeIndex = ref(-1)
const isMac = ref(false)

let previousFocus: HTMLElement | null = null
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

function handleDialogKeydown(event: KeyboardEvent) {
  if (event.key === 'Tab' && dialogEl.value) {
    const focusables = Array.from(
      dialogEl.value.querySelectorAll<HTMLElement>(
        'a[href], button:not([disabled]), input:not([disabled]), [tabindex]:not([tabindex="-1"])',
      ),
    )
    if (focusables.length === 0) return
    const first = focusables[0]
    const last = focusables[focusables.length - 1]
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault()
      first.focus()
    }
    return
  }

  if (event.key === 'ArrowDown' && results.value.length > 0) {
    event.preventDefault()
    activeIndex.value = (activeIndex.value + 1) % results.value.length
    return
  }

  if (event.key === 'ArrowUp' && results.value.length > 0) {
    event.preventDefault()
    activeIndex.value = activeIndex.value <= 0 ? results.value.length - 1 : activeIndex.value - 1
  }
}

function openPalette() {
  if (import.meta.client && document.activeElement instanceof HTMLElement) {
    previousFocus = document.activeElement
  }
  open.value = true
  query.value = ''
  results.value = []
  searched.value = false
  searchError.value = ''
  loading.value = false
  activeIndex.value = -1
  if (tags.value.length === 0) loadTags()
  if (import.meta.client) document.body.style.overflow = 'hidden'
  nextTick(() => inputEl.value?.focus())
}

function closePalette() {
  open.value = false
  activeIndex.value = -1
  if (import.meta.client) document.body.style.overflow = ''
  nextTick(() => {
    if (previousFocus && previousFocus.isConnected) {
      previousFocus.focus()
    } else {
      desktopTriggerEl.value?.focus() || mobileTriggerEl.value?.focus()
    }
    previousFocus = null
  })
}

async function loadTags() {
  try {
    const res = await $fetch<ApiResponse<Tag[]>>('/api/tags')
    tags.value = (res.data || []).filter(t => (t.articleCount ?? 0) > 0).slice(0, 8)
  } catch {
    // Quick tags are supplementary; keep search usable.
  }
}

watch(query, (value) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  const keyword = value.trim()
  activeIndex.value = -1
  searchError.value = ''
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
  searchError.value = ''
  try {
    const res = await $fetch<ApiResponse<PageResult<Article>>>('/api/search', {
      query: { q: keyword, page: 1, size: 5 },
    })
    if (seq !== requestSeq) return
    results.value = res.data?.list || []
  } catch {
    if (seq === requestSeq) {
      results.value = []
      searchError.value = '搜索请求失败，请重试'
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
      searched.value = true
    }
  }
}

function retrySearch() {
  const keyword = query.value.trim()
  if (!keyword) return
  loading.value = true
  search(keyword)
}

function submit() {
  if (activeIndex.value >= 0 && activeIndex.value < results.value.length) {
    goArticle(results.value[activeIndex.value].slug)
    return
  }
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
    <!-- Desktop trigger -->
    <button
      ref="desktopTriggerEl"
      type="button"
      class="blog-focus hidden h-9 items-center gap-2 rounded-lg border border-[var(--border-hairline)] bg-[var(--bg-surface)] px-3 text-[13px] text-[var(--text-secondary)] transition-colors duration-150 ease-editorial hover:border-[var(--border-strong)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] sm:inline-flex"
      aria-label="打开搜索（⌘K）"
      aria-haspopup="dialog"
      :aria-expanded="open"
      @click="openPalette"
    >
      <Search :size="16" :stroke-width="1.5" class="text-[var(--text-muted)]" />
      <span>搜索</span>
      <kbd class="blog-kbd ml-2">{{ isMac ? '⌘ K' : 'Ctrl K' }}</kbd>
    </button>

    <!-- Mobile trigger -->
    <button
      ref="mobileTriggerEl"
      type="button"
      class="blog-focus inline-flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] transition-colors duration-150 ease-editorial hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] sm:hidden"
      aria-label="打开搜索"
      aria-haspopup="dialog"
      :aria-expanded="open"
      @click="openPalette"
    >
      <Search :size="16" :stroke-width="1.5" />
    </button>

    <Teleport to="body">
      <Transition name="fade">
        <div
          v-if="open"
          class="fixed inset-0 z-[70] flex items-start justify-center bg-black/55 px-4 pt-[12vh] backdrop-blur-sm"
          @click.self="closePalette"
        >
          <div
            ref="dialogEl"
            class="w-full max-w-xl overflow-hidden rounded-2xl border border-[var(--border-strong)] bg-[var(--bg-surface)] text-[var(--text-primary)]"
            style="box-shadow: var(--shadow-float)"
            role="dialog"
            aria-modal="true"
            aria-label="站内搜索"
            @keydown="handleDialogKeydown"
          >
            <div class="flex items-center gap-3 border-b border-[var(--border-hairline)] px-4">
              <Search :size="18" :stroke-width="1.5" class="shrink-0 text-[var(--text-muted)]" />
              <input
                ref="inputEl"
                v-model="query"
                type="search"
                class="h-14 min-w-0 flex-1 bg-transparent text-sm text-[var(--text-primary)] outline-none placeholder:text-[var(--text-muted)]"
                placeholder="搜索文章"
                aria-label="搜索关键词"
                aria-autocomplete="list"
                :aria-activedescendant="activeIndex >= 0 ? `search-opt-${activeIndex}` : undefined"
                autocomplete="off"
                spellcheck="false"
                @keydown.enter.prevent="submit"
                @keydown.esc.stop="closePalette"
              >
              <button
                v-if="query"
                type="button"
                class="blog-focus inline-flex h-7 w-7 items-center justify-center rounded-md text-[var(--text-muted)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]"
                aria-label="清空搜索词"
                @click="query = ''; inputEl?.focus()"
              >
                <X :size="16" :stroke-width="1.5" />
              </button>
              <kbd class="blog-kbd hidden sm:inline-flex">Esc</kbd>
            </div>

            <div class="max-h-[52vh] overflow-y-auto p-2">
              <div v-if="loading" class="space-y-2 p-2">
                <div v-for="i in 3" :key="i" class="h-12 rounded-lg bg-[var(--bg-raised)]" />
              </div>

              <div v-else-if="searchError" class="flex items-center justify-between gap-3 px-3 py-6 text-sm text-[var(--semantic-neg)]">
                <span class="inline-flex items-center gap-2">
                  <AlertCircle :size="16" :stroke-width="1.5" />
                  {{ searchError }}
                </span>
                <button type="button" class="blog-btn-secondary h-8 px-3 text-xs" @click="retrySearch">
                  <RotateCw :size="14" :stroke-width="1.5" />
                  重试
                </button>
              </div>

              <ul v-else-if="results.length" role="listbox" aria-label="搜索结果" class="space-y-1">
                <li
                  v-for="(item, index) in results"
                  :id="`search-opt-${index}`"
                  :key="item.id"
                  role="option"
                  :aria-selected="activeIndex === index"
                >
                  <button
                    type="button"
                    class="blog-focus flex w-full items-start gap-3 rounded-lg px-3 py-2.5 text-left transition-colors duration-150 ease-editorial"
                    :class="activeIndex === index
                      ? 'border-l-2 border-[var(--accent)] bg-[var(--bg-raised)]'
                      : 'hover:bg-[var(--bg-raised)]'"
                    @mouseenter="activeIndex = index"
                    @click="goArticle(item.slug)"
                  >
                    <span class="min-w-0 flex-1">
                      <span class="block truncate text-sm font-medium text-[var(--text-primary)]">
                        {{ item.title }}
                      </span>
                      <span class="mt-0.5 block truncate text-xs text-[var(--text-muted)]">
                        <span class="num font-mono">{{ formatDate(item.publishAt || item.createdAt) }}</span>
                        <template v-if="item.excerpt"> · {{ item.excerpt }}</template>
                      </span>
                    </span>
                  </button>
                </li>
              </ul>

              <div v-else-if="searched && query.trim()" class="px-3 py-8 text-center text-sm text-[var(--text-muted)]">
                未找到与“{{ query.trim() }}”相关的文章
              </div>

              <div v-else class="px-2 py-2">
                <template v-if="tags.length">
                  <p class="px-2 text-xs font-medium text-[var(--text-muted)]">热门标签</p>
                  <div class="mt-2.5 flex flex-wrap gap-2 px-2">
                    <button v-for="tag in tags" :key="tag.id" type="button" class="blog-tag" @click="goTag(tag.slug)">
                      {{ tag.name }}
                    </button>
                  </div>
                </template>
                <p class="mt-4 px-2 pb-1 text-xs text-[var(--text-muted)]">输入关键词，回车查看全部结果</p>
              </div>
            </div>

            <div class="flex items-center justify-between border-t border-[var(--border-hairline)] px-4 py-2.5 text-xs text-[var(--text-muted)]">
              <span class="inline-flex items-center gap-1.5">
                <CornerDownLeft :size="14" :stroke-width="1.5" />
                回车查看全部结果
              </span>
              <span class="hidden sm:inline">↑↓ 选择 · {{ isMac ? '⌘K' : 'Ctrl+K' }} 开关</span>
            </div>
          </div>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>
