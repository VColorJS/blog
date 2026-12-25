<script setup lang="ts">
import { AlertCircle, ArrowLeft, RotateCw } from 'lucide-vue-next'
import type { Article, Category, PageResult } from '~/types'

const route = useRoute()
const router = useRouter()
const api = useBlogApi()
const slug = computed(() => String(route.params.slug))
const page = computed(() => Math.max(1, Number(route.query.page) || 1))

const { data: categories } = await useAsyncData<Category[]>(
  'all-categories',
  () => api.get<Category[]>('/api/categories'),
  { default: () => [] },
)
const category = computed(() => (categories.value || []).find(c => c.slug === slug.value))

const { data, pending, error, refresh } = await useAsyncData<PageResult<Article>>(
  () => `category-posts-${slug.value}-${page.value}`,
  () => api.get<PageResult<Article>>('/api/articles', { category: slug.value, page: page.value, size: 9 }),
  {
    watch: [page, slug],
    default: () => ({ list: [], total: 0, page: page.value, size: 9, totalPages: 0 }),
  },
)

useSeoMeta({ title: computed(() => category.value ? `分类：${category.value.name}` : '分类') })

function goPage(next: number) {
  router.push({ path: route.path, query: { page: next > 1 ? String(next) : undefined } })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<template>
  <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 sm:py-16">
    <NuxtLink
      to="/categories"
      class="blog-focus inline-flex items-center gap-1.5 rounded text-xs text-[var(--text-muted)] transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
    >
      <ArrowLeft :size="14" :stroke-width="1.5" aria-hidden="true" />
      <span>全部分类</span>
    </NuxtLink>

    <header class="mt-6 flex items-baseline justify-between gap-4 border-b border-[var(--border-hairline)] pb-6">
      <h1 class="heading-balance text-3xl font-bold tracking-[-0.02em] text-[var(--text-primary)] sm:text-4xl">
        {{ category?.name || slug }}
      </h1>
      <span class="num shrink-0 font-mono text-xs text-[var(--text-muted)]">共 {{ data?.total || 0 }} 篇</span>
    </header>

    <div v-if="pending" class="mt-2 divide-y divide-[var(--border-hairline)]" aria-label="文章加载中">
      <div v-for="i in 3" :key="i" class="grid gap-3 py-6 sm:grid-cols-[108px_minmax(0,1fr)] sm:gap-6">
        <div class="h-4 w-20 rounded bg-[var(--bg-raised)]" />
        <div class="space-y-3">
          <div class="h-5 w-2/3 rounded bg-[var(--bg-raised)]" />
          <div class="h-4 w-full rounded bg-[var(--bg-raised)]" />
        </div>
      </div>
    </div>

    <div
      v-else-if="error"
      class="blog-surface mt-8 flex flex-wrap items-center justify-between gap-4 p-6 text-sm"
      role="alert"
    >
      <span class="inline-flex items-center gap-2 text-[var(--semantic-neg)]">
        <AlertCircle :size="18" :stroke-width="1.5" />
        该分类下的文章加载失败，请重试
      </span>
      <button type="button" class="blog-btn-secondary h-9 px-3 text-xs" @click="refresh()">
        <RotateCw :size="14" :stroke-width="1.5" />
        重试
      </button>
    </div>

    <div v-else-if="data && data.list.length" class="mt-2 divide-y divide-[var(--border-hairline)]">
      <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
    </div>

    <div v-else class="blog-surface mt-8 p-10 text-center text-sm text-[var(--text-muted)]">
      该分类下暂时没有文章
    </div>

    <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
  </div>
</template>
