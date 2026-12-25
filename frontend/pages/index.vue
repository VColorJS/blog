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
  () => api.get<PageResult<Article>>('/api/articles', { page: page.value, size }),
  {
    watch: [page],
    default: () => ({ list: [], total: 0, page: page.value, size, totalPages: 0 }),
  },
)

const siteTitle = computed(() => (site.value || {}).site_title || '我的技术博客')

function goPage(next: number) {
  router.push({ path: '/', query: { page: next > 1 ? String(next) : undefined } })
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

useSeoMeta({
  title: '首页',
  description: computed(() => (site.value || {}).site_description || '个人技术博客'),
})
</script>

<template>
  <div>
    <!-- hero -->
    <section class="relative overflow-hidden border-b border-slate-200/60 dark:border-white/[0.06]">
      <div class="mx-auto grid max-w-5xl items-center gap-10 px-4 py-14 sm:px-6 sm:py-20 lg:grid-cols-[minmax(0,1.05fr)_minmax(0,0.95fr)]">
        <div>
          <p class="tech-kicker flex items-center gap-2">
            <span class="relative flex h-1.5 w-1.5">
              <span class="absolute inline-flex h-full w-full animate-ping rounded-full bg-cyan-400 opacity-60" />
              <span class="relative inline-flex h-1.5 w-1.5 rounded-full bg-cyan-400" />
            </span>
            // hello, welcome to my blog
          </p>

          <h1 class="mt-5 text-4xl font-bold leading-[1.08] tracking-tight sm:text-6xl">
            <span class="grad-text">{{ siteTitle }}</span>
          </h1>

          <p v-if="(site || {}).site_subtitle" class="mt-5 text-lg text-slate-600 dark:text-slate-300">
            {{ (site || {}).site_subtitle }}
          </p>
          <p v-if="(site || {}).site_description" class="mt-2 max-w-xl leading-relaxed text-slate-500 dark:text-slate-400">
            {{ (site || {}).site_description }}
          </p>

          <div class="mt-7 flex flex-wrap items-center gap-3">
            <a href="#latest" class="tech-btn-primary">
              浏览文章 <span aria-hidden="true">↓</span>
            </a>
            <NuxtLink
              to="/tags"
              class="tech-mono inline-flex h-10 items-center gap-2 rounded-lg border border-slate-300/80 bg-white/60 px-4 text-xs text-slate-600 transition hover:border-cyan-400/70 hover:text-cyan-700 dark:border-white/10 dark:bg-white/[0.04] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300"
            >
              # 按标签浏览
            </NuxtLink>
          </div>
        </div>

        <!-- terminal card -->
        <div class="tech-card overflow-hidden font-mono text-[12px] leading-relaxed shadow-xl shadow-cyan-500/[0.06] sm:text-[13px]">
          <div class="flex items-center gap-1.5 border-b border-slate-200/80 bg-slate-100/60 px-4 py-2.5 dark:border-white/[0.06] dark:bg-white/[0.03]">
            <span class="h-2.5 w-2.5 rounded-full bg-red-400/80" />
            <span class="h-2.5 w-2.5 rounded-full bg-amber-400/80" />
            <span class="h-2.5 w-2.5 rounded-full bg-emerald-400/80" />
            <span class="ml-2 text-[10px] tracking-[0.18em] text-slate-400">~/blog — zsh</span>
          </div>
          <div class="space-y-2.5 p-4 sm:p-5">
            <p>
              <span class="text-cyan-600 dark:text-cyan-400">➜</span>
              <span class="text-slate-400"> ~/blog</span>
              <span class="text-slate-700 dark:text-slate-200"> $ whoami</span>
            </p>
            <p class="text-slate-500 dark:text-slate-400">
              → {{ (site || {}).site_author || 'developer' }} · {{ (site || {}).site_subtitle || '写代码，也写思考' }}
            </p>
            <p>
              <span class="text-cyan-600 dark:text-cyan-400">➜</span>
              <span class="text-slate-400"> ~/blog</span>
              <span class="text-slate-700 dark:text-slate-200"> $ ls ./posts --count</span>
            </p>
            <p class="text-slate-500 dark:text-slate-400">
              → {{ data?.total ?? 0 }} article(s) found
            </p>
            <p class="flex items-center">
              <span class="text-cyan-600 dark:text-cyan-400">➜</span>
              <span class="text-slate-400"> ~/blog</span>
              <span class="ml-2 inline-block h-4 w-[7px] animate-pulse bg-cyan-500/80" />
            </p>
          </div>
        </div>
      </div>
    </section>

    <!-- latest posts -->
    <section id="latest" class="mx-auto max-w-5xl scroll-mt-20 px-4 py-12 sm:px-6 sm:py-16">
      <div class="flex items-end justify-between gap-3">
        <div>
          <p class="tech-kicker">// latest posts</p>
          <h2 class="mt-2 text-2xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-3xl">最新文章</h2>
        </div>
        <span class="tech-mono shrink-0 text-[11px] text-slate-400">{{ String(data?.total || 0).padStart(2, '0') }} POSTS</span>
      </div>

      <div v-if="pending" class="mt-7 grid gap-4 sm:grid-cols-2">
        <div v-for="i in 4" :key="i" class="tech-card animate-pulse p-5">
          <div class="h-3 w-28 rounded bg-slate-200 dark:bg-white/10" />
          <div class="mt-3 h-5 w-3/4 rounded bg-slate-200 dark:bg-white/10" />
          <div class="mt-3 h-3 w-full rounded bg-slate-100 dark:bg-white/5" />
          <div class="mt-2 h-3 w-2/3 rounded bg-slate-100 dark:bg-white/5" />
        </div>
      </div>

      <div v-else-if="data && data.list.length" class="mt-7 grid gap-4 sm:grid-cols-2">
        <ArticleCard v-for="(article, index) in data.list" :key="article.id" :article="article" :index="index" />
      </div>

      <div v-else class="tech-card mt-7 p-12 text-center">
        <p class="tech-kicker">// empty</p>
        <p class="mt-3 text-lg font-medium text-slate-700 dark:text-slate-300">还没有文章</p>
        <p class="mt-1 text-sm text-slate-500">登录后台发布第一篇文章吧。</p>
        <NuxtLink to="/admin" class="tech-btn-primary mt-5">进入后台</NuxtLink>
      </div>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </section>
  </div>
</template>
