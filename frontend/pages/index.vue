<script setup lang="ts">
import type { Article, PageResult } from '~/types'

const route = useRoute()
const router = useRouter()
const api = useBlogApi()
const { data: site } = await useSiteInfo()

const page = computed(() => Math.max(1, Number(route.query.page) || 1))
const size = 9

const { data, pending } = await useAsyncData<PageResult<Article>>(
  () => `home-articles-${page.value}`,
  () => api.get<PageResult<Article>>('/api/articles', {
    page: page.value,
    size,
    q: route.query.q,
  }),
  {
    watch: [page],
    default: () => ({ list: [], total: 0, page: page.value, size, totalPages: 0 }),
  },
)

const q = ref('')

function doSearch() {
  const keyword = q.value.trim()
  if (!keyword) return
  router.push({ path: '/search', query: { q: keyword } })
}

function goPage(next: number) {
  router.push({ path: '/', query: { ...route.query, page: next > 1 ? String(next) : undefined } })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

useSeoMeta({
  title: '首页',
  description: computed(() => (site.value || {}).site_description || '个人技术博客'),
})
</script>

<template>
  <div>
    <section class="border-b border-slate-200/80 bg-gradient-to-b from-blue-50/70 to-white dark:border-slate-800/80 dark:from-blue-950/30 dark:to-slate-950">
      <div class="mx-auto max-w-5xl px-4 py-14 sm:px-6 sm:py-20">
        <p class="text-sm font-medium text-blue-600 dark:text-blue-400">Hello, World 👋</p>
        <h1 class="mt-3 text-3xl font-bold tracking-tight text-slate-900 sm:text-5xl dark:text-slate-100">
          {{ (site || {}).site_title || '我的技术博客' }}
        </h1>
        <p v-if="(site || {}).site_subtitle" class="mt-4 text-lg text-slate-600 dark:text-slate-300">
          {{ (site || {}).site_subtitle }}
        </p>
        <p v-if="(site || {}).site_description" class="mt-2 max-w-2xl text-slate-500 dark:text-slate-400">
          {{ (site || {}).site_description }}
        </p>

        <form class="mt-6 flex max-w-md gap-2" @submit.prevent="doSearch">
          <input v-model="q" class="input" type="search" placeholder="搜索文章…" aria-label="搜索文章">
          <button type="submit" class="btn btn-primary shrink-0">搜索</button>
        </form>
      </div>
    </section>

    <section class="mx-auto max-w-5xl px-4 py-10 sm:px-6">
      <div class="flex items-end justify-between">
        <h2 class="text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100">最新文章</h2>
        <span class="text-sm text-slate-500 dark:text-slate-400">共 {{ data?.total || 0 }} 篇</span>
      </div>

      <div v-if="pending" class="mt-6 grid gap-5 sm:grid-cols-2">
        <div v-for="i in 4" :key="i" class="card animate-pulse p-5">
          <div class="h-3 w-24 rounded bg-slate-200 dark:bg-slate-800" />
          <div class="mt-3 h-5 w-3/4 rounded bg-slate-200 dark:bg-slate-800" />
          <div class="mt-3 h-3 w-full rounded bg-slate-100 dark:bg-slate-800" />
          <div class="mt-2 h-3 w-2/3 rounded bg-slate-100 dark:bg-slate-800" />
        </div>
      </div>

      <div v-else-if="data && data.list.length" class="mt-6 grid gap-5 sm:grid-cols-2">
        <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
      </div>

      <div v-else class="mt-8 rounded-2xl border border-dashed border-slate-300 p-12 text-center dark:border-slate-700">
        <p class="text-lg font-medium text-slate-700 dark:text-slate-300">还没有文章</p>
        <p class="mt-1 text-sm text-slate-500">登录后台发布第一篇文章吧。</p>
        <NuxtLink to="/admin" class="btn btn-secondary mt-4">进入后台</NuxtLink>
      </div>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </section>
  </div>
</template>
