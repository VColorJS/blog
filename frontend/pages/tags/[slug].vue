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
  <div class="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
    <p class="tech-mono text-xs text-slate-400">
      <NuxtLink to="/tags" class="transition hover:text-cyan-600 dark:hover:text-cyan-300">← 标签</NuxtLink>
    </p>

    <p class="tech-kicker mt-6">// tag</p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">
      <span class="text-cyan-500/70">#</span> {{ tag?.name || slug }}
    </h1>
    <p class="tech-mono mt-3 text-[11px] uppercase tracking-wider text-slate-400">{{ data?.total || 0 }} posts</p>

    <div v-if="pending" class="mt-8 grid gap-4 sm:grid-cols-2">
      <div v-for="i in 2" :key="i" class="tech-card h-32 animate-pulse" />
    </div>
    <div v-else-if="data && data.list.length" class="mt-8 grid gap-4 sm:grid-cols-2">
      <ArticleCard v-for="(article, index) in data.list" :key="article.id" :article="article" :index="index" />
    </div>
    <div v-else class="tech-card mt-8 p-10 text-center text-sm text-slate-500">该标签下暂时没有文章。</div>

    <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
  </div>
</template>
