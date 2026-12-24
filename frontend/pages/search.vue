<script setup lang="ts">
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

const { data, pending } = await useAsyncData<PageResult<Article>>(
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

useSeoMeta({ title: computed(() => keyword.value ? `搜索: ${keyword.value}` : '搜索') })
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
    <p class="tech-kicker">// search</p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">搜索</h1>

    <form class="mt-6 flex max-w-xl gap-2" @submit.prevent="doSearch">
      <div class="relative flex-1">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" class="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-cyan-500/80">
          <path stroke-linecap="round" d="m21 21-4.35-4.35M17 11a6 6 0 1 1-12 0 6 6 0 0 1 12 0Z" />
        </svg>
        <input v-model="input" class="tech-input !pl-9" type="search" placeholder="输入关键词搜索文章…" aria-label="搜索关键词">
      </div>
      <button type="submit" class="tech-btn-primary shrink-0">搜索</button>
    </form>

    <template v-if="keyword">
      <p class="mt-6 font-mono text-xs text-slate-500 dark:text-slate-400">
        「{{ keyword }}」<span class="text-slate-300 dark:text-slate-600">/</span> {{ data?.total || 0 }} 篇文章
      </p>

      <div v-if="pending" class="mt-6 grid gap-4 sm:grid-cols-2">
        <div v-for="i in 2" :key="i" class="tech-card h-32 animate-pulse" />
      </div>
      <div v-else-if="data && data.list.length" class="mt-5 grid gap-4 sm:grid-cols-2">
        <ArticleCard v-for="(article, index) in data.list" :key="article.id" :article="article" :index="index" />
      </div>
      <div v-else class="tech-card mt-6 p-10 text-center text-sm text-slate-500">没有找到相关文章，换个关键词试试。</div>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </template>
  </div>
</template>
