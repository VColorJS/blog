<script setup lang="ts">
import type { Article, PageResult, Tag } from '~/types'

const route = useRoute()
const router = useRouter()
const api = useBlogApi()
const slug = computed(() => String(route.params.slug))
const page = computed(() => Math.max(1, Number(route.query.page) || 1))

const { data: tags } = await useAsyncData<Tag[]>('all-tags', () => api.get<Tag[]>('/api/tags'), {
  default: () => [],
})
const tag = computed(() => (tags.value || []).find(t => t.slug === slug.value))

const { data, pending } = await useAsyncData<PageResult<Article>>(
  () => `tag-posts-${slug.value}-${page.value}`,
  () => api.get<PageResult<Article>>('/api/articles', { tag: slug.value, page: page.value, size: 9 }),
  {
    watch: [page, slug],
    default: () => ({ list: [], total: 0, page: page.value, size: 9, totalPages: 0 }),
  },
)

useSeoMeta({ title: computed(() => tag.value ? `标签: ${tag.value.name}` : '标签') })

function goPage(next: number) {
  router.push({ path: route.path, query: { page: next > 1 ? String(next) : undefined } })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-14">
    <p class="text-sm text-slate-500 dark:text-slate-400">
      <NuxtLink to="/tags" class="hover:text-blue-600">标签</NuxtLink> / {{ tag?.name || slug }}
    </p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100"># {{ tag?.name || slug }}</h1>
    <p class="mt-2 text-slate-500 dark:text-slate-400">共 {{ data?.total || 0 }} 篇文章</p>

    <div v-if="pending" class="mt-8 grid gap-5 sm:grid-cols-2">
      <div v-for="i in 2" :key="i" class="card h-32 animate-pulse" />
    </div>
    <div v-else-if="data && data.list.length" class="mt-8 grid gap-5 sm:grid-cols-2">
      <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
    </div>
    <p v-else class="mt-8 text-slate-500">该标签下暂时没有文章。</p>

    <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
  </div>
</template>
