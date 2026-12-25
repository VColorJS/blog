<script setup lang="ts">
import { AlertCircle, RotateCw, Search } from 'lucide-vue-next'
import type { Article, PageResult } from '~/types'

const route = useRoute()
const router = useRouter()
const api = useBlogApi()
const size = 9

const input = ref(String(route.query.q || ''))
watch(() => route.query.q, (value) => {
  input.value = String(value || '')
})

const keyword = computed(() => String(route.query.q || '').trim())
const page = computed(() => Math.max(1, Number(route.query.page) || 1))

const { data, pending, error, refresh } = await useAsyncData<PageResult<Article>>(
  () => `search-${keyword.value}-${page.value}`,
  async () => {
    if (!keyword.value) {
      return { list: [], total: 0, page: 1, size, totalPages: 0 }
    }
    return api.get<PageResult<Article>>('/api/search', { q: keyword.value, page: page.value, size })
  },
  {
    watch: [keyword, page],
    default: () => ({ list: [], total: 0, page: 1, size, totalPages: 0 }),
  },
)

function doSearch() {
  const kw = input.value.trim()
  router.push({ path: '/search', query: kw ? { q: kw } : {} })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

function goPage(next: number) {
  router.push({ path: '/search', query: { q: keyword.value, page: next > 1 ? String(next) : undefined } })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

useSeoMeta({ title: computed(() => keyword.value ? `搜索：${keyword.value}` : '搜索') })
</script>

<template>
  <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 sm:py-16">
    <header>
      <h1 class="heading-balance text-3xl font-bold tracking-[-0.02em] text-[var(--text-primary)] sm:text-4xl">
        搜索
      </h1>
      <p class="mt-2 text-sm text-[var(--text-secondary)]">按标题与正文检索站内文章</p>

      <form class="mt-6 flex max-w-xl gap-2" @submit.prevent="doSearch">
        <div class="relative flex-1">
          <Search
            :size="16"
            :stroke-width="1.5"
            class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-[var(--text-muted)]"
            aria-hidden="true"
          />
          <input
            v-model="input"
            class="blog-input h-10 pl-9"
            type="search"
            placeholder="搜索文章"
            aria-label="搜索关键词"
          >
        </div>
        <button type="submit" class="blog-btn-primary shrink-0">搜索</button>
      </form>
    </header>

    <template v-if="keyword">
      <p class="num mt-8 border-b border-[var(--border-hairline)] pb-4 text-xs text-[var(--text-muted)]">
        关于“{{ keyword }}”共找到 {{ data?.total || 0 }} 篇文章
      </p>

      <div v-if="pending" class="mt-2 divide-y divide-[var(--border-hairline)]" aria-label="搜索中">
        <div v-for="i in 2" :key="i" class="grid gap-3 py-6 sm:grid-cols-[108px_minmax(0,1fr)] sm:gap-6">
          <div class="h-4 w-20 rounded bg-[var(--bg-raised)]" />
          <div class="space-y-3">
            <div class="h-5 w-2/3 rounded bg-[var(--bg-raised)]" />
            <div class="h-4 w-full rounded bg-[var(--bg-raised)]" />
          </div>
        </div>
      </div>

      <div
        v-else-if="error"
        class="blog-surface mt-6 flex flex-wrap items-center justify-between gap-4 p-6 text-sm"
        role="alert"
      >
        <span class="inline-flex items-center gap-2 text-[var(--semantic-neg)]">
          <AlertCircle :size="18" :stroke-width="1.5" />
          搜索请求失败，请重试
        </span>
        <button type="button" class="blog-btn-secondary h-9 px-3 text-xs" @click="refresh()">
          <RotateCw :size="14" :stroke-width="1.5" />
          重试
        </button>
      </div>

      <div v-else-if="data && data.list.length" class="mt-2 divide-y divide-[var(--border-hairline)]">
        <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
      </div>

      <div v-else class="blog-surface mt-6 p-10 text-center text-sm text-[var(--text-muted)]">
        没有找到与“{{ keyword }}”相关的文章，换个关键词试试
      </div>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </template>

    <p v-else class="mt-8 text-sm text-[var(--text-muted)]">
      输入关键词后回车开始检索
    </p>
  </div>
</template>
