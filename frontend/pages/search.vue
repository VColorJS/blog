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
  <div class="mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-14">
    <h1 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">搜索</h1>
    <form class="mt-6 flex max-w-xl gap-2" @submit.prevent="doSearch">
      <input v-model="input" class="input" type="search" placeholder="输入关键词搜索文章…" aria-label="搜索关键词">
      <button type="submit" class="btn btn-primary shrink-0">搜索</button>
    </form>

    <template v-if="keyword">
      <p class="mt-6 text-sm text-slate-500 dark:text-slate-400">
        「{{ keyword }}」共找到 <span class="font-medium text-slate-700 dark:text-slate-300">{{ data?.total || 0 }}</span> 篇文章
      </p>

      <div v-if="pending" class="mt-6 grid gap-5 sm:grid-cols-2">
        <div v-for="i in 2" :key="i" class="card h-32 animate-pulse" />
      </div>
      <div v-else-if="data && data.list.length" class="mt-5 grid gap-5 sm:grid-cols-2">
        <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
      </div>
      <p v-else class="mt-6 text-slate-500">没有找到相关文章，换个关键词试试。</p>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </template>
  </div>
</template>
