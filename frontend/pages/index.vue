<script setup lang="ts">
import { AlertCircle, ArrowDown, ArrowUpRight, BookOpen, Eye, RotateCw } from 'lucide-vue-next'
import type { Article, PageResult } from '~/types'

const route = useRoute()
const router = useRouter()
const api = useBlogApi()
const { data: site } = await useSiteInfo()

const page = computed(() => Math.max(1, Number(route.query.page) || 1))
const size = 9

const { data, pending, error, refresh } = await useAsyncData<PageResult<Article>>(
  () => `home-articles-${page.value}`,
  () => api.get<PageResult<Article>>('/api/articles', { page: page.value, size }),
  {
    watch: [page],
    default: () => ({ list: [], total: 0, page: page.value, size, totalPages: 0 }),
  },
)

const siteTitle = computed(() => (site.value || {}).site_title || '我的技术博客')
const featuredArticle = computed<Article | null>(() => data.value?.list?.[0] ?? null)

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
    <!-- Hero -->
    <section class="border-b border-[var(--border-hairline)]">
      <div class="editorial-enter mx-auto grid max-w-4xl items-center gap-10 px-4 py-14 sm:px-6 sm:py-20 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.05fr)]">
        <div>
          <h1 class="heading-balance text-4xl font-bold leading-[1.15] tracking-[-0.02em] text-[var(--text-primary)] sm:text-5xl">
            {{ siteTitle }}
          </h1>

          <p v-if="(site || {}).site_subtitle" class="mt-4 text-lg font-medium leading-relaxed text-[var(--text-secondary)]">
            {{ (site || {}).site_subtitle }}
          </p>

          <p v-if="(site || {}).site_description" class="mt-2 max-w-md text-sm leading-[1.7] text-[var(--text-muted)]">
            {{ (site || {}).site_description }}
          </p>

          <div class="mt-8 flex flex-wrap items-center gap-3">
            <a href="#latest" class="blog-btn-primary">
              <span>浏览文章</span>
              <ArrowDown :size="16" :stroke-width="1.5" aria-hidden="true" />
            </a>
            <NuxtLink to="/tags" class="blog-btn-secondary">
              按标签浏览
            </NuxtLink>
          </div>
        </div>

        <!-- Featured latest article editorial card -->
        <div>
          <div v-if="pending" class="blog-surface border-l-2 border-l-[var(--border-strong)] p-6" aria-label="最新手记加载中">
            <div class="flex items-center justify-between">
              <div class="h-3.5 w-16 rounded bg-[var(--bg-raised)]" />
              <div class="h-3.5 w-20 rounded bg-[var(--bg-raised)]" />
            </div>
            <div class="mt-4 h-6 w-4/5 rounded bg-[var(--bg-raised)]" />
            <div class="mt-3 h-4 w-full rounded bg-[var(--bg-raised)]" />
            <div class="mt-2 h-4 w-2/3 rounded bg-[var(--bg-raised)]" />
          </div>

          <div
            v-else-if="error"
            class="blog-surface border-l-2 border-l-[var(--semantic-neg)] p-6"
            role="alert"
          >
            <div class="flex items-center gap-2 text-sm font-medium text-[var(--semantic-neg)]">
              <AlertCircle :size="16" :stroke-width="1.5" />
              <span>最新手记加载失败</span>
            </div>
            <p class="mt-2 text-xs leading-relaxed text-[var(--text-muted)]">
              暂时无法获取文章列表，请检查网络或服务状态后重试。
            </p>
            <button type="button" class="blog-btn-secondary mt-4 h-8 px-3 text-xs" @click="refresh()">
              <RotateCw :size="14" :stroke-width="1.5" />
              重新加载
            </button>
          </div>

          <article
            v-else-if="featuredArticle"
            class="blog-surface border-l-2 border-l-[var(--accent)] p-6"
          >
            <div class="flex items-center justify-between gap-3 text-xs">
              <span class="font-medium text-[var(--accent)]">最新手记</span>
              <time
                :datetime="featuredArticle.publishAt || featuredArticle.createdAt"
                class="num font-mono text-[var(--text-muted)]"
              >
                {{ formatDate(featuredArticle.publishAt || featuredArticle.createdAt) }}
              </time>
            </div>

            <h2 class="heading-balance mt-3 text-xl font-semibold leading-snug text-[var(--text-primary)]">
              <NuxtLink
                :to="`/posts/${featuredArticle.slug}`"
                class="blog-focus rounded-sm transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
              >
                {{ featuredArticle.title }}
              </NuxtLink>
            </h2>

            <p v-if="featuredArticle.excerpt" class="mt-3 line-clamp-3 text-sm leading-[1.7] text-[var(--text-secondary)]">
              {{ featuredArticle.excerpt }}
            </p>

            <div
              v-if="(featuredArticle.categories && featuredArticle.categories.length) || (featuredArticle.tags && featuredArticle.tags.length)"
              class="mt-4 flex flex-wrap items-center gap-2"
            >
              <NuxtLink
                v-for="category in featuredArticle.categories"
                :key="`hero-cat-${category.id}`"
                :to="`/categories/${category.slug}`"
                class="blog-tag blog-tag-accent"
              >
                {{ category.name }}
              </NuxtLink>
              <NuxtLink
                v-for="tag in featuredArticle.tags"
                :key="`hero-tag-${tag.id}`"
                :to="`/tags/${tag.slug}`"
                class="blog-tag"
              >
                {{ tag.name }}
              </NuxtLink>
            </div>

            <div class="mt-5 flex items-center justify-between gap-3 border-t border-[var(--border-hairline)] pt-4 text-xs">
              <span class="num inline-flex items-center gap-1.5 font-mono text-[var(--text-muted)]">
                <Eye :size="14" :stroke-width="1.5" aria-hidden="true" />
                <span>{{ featuredArticle.viewCount ?? 0 }} 次阅读</span>
              </span>
              <NuxtLink
                :to="`/posts/${featuredArticle.slug}`"
                class="blog-focus inline-flex items-center gap-1 rounded font-medium text-[var(--text-primary)] transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
              >
                <span>阅读全文</span>
                <ArrowUpRight :size="15" :stroke-width="1.5" aria-hidden="true" />
              </NuxtLink>
            </div>
          </article>

          <div
            v-else
            class="blog-surface border-l-2 border-l-[var(--border-strong)] p-6"
          >
            <div class="flex items-center gap-2 text-xs font-medium text-[var(--text-muted)]">
              <BookOpen :size="15" :stroke-width="1.5" aria-hidden="true" />
              <span>手记案头</span>
            </div>
            <p class="mt-3 text-base font-semibold text-[var(--text-primary)]">尚无公开文章</p>
            <p class="mt-1.5 text-sm leading-[1.7] text-[var(--text-secondary)]">
              发布第一篇技术手记后，这里将展示最新一篇的标题、日期编目与摘要。
            </p>
            <NuxtLink to="/admin" class="blog-btn-secondary mt-4 h-9 text-xs">
              前往后台发布
            </NuxtLink>
          </div>
        </div>
      </div>
    </section>

    <!-- Latest posts catalog -->
    <section id="latest" class="mx-auto max-w-4xl scroll-mt-20 px-4 py-12 sm:px-6 sm:py-16">
      <div class="flex items-baseline justify-between gap-4 border-b border-[var(--border-hairline)] pb-4">
        <h2 class="text-2xl font-bold tracking-[-0.01em] text-[var(--text-primary)]">最新文章</h2>
        <span class="num font-mono text-xs text-[var(--text-muted)]">共 {{ data?.total || 0 }} 篇</span>
      </div>

      <div v-if="pending" class="mt-2 divide-y divide-[var(--border-hairline)]" aria-label="文章列表加载中">
        <div v-for="i in 3" :key="i" class="grid gap-3 py-6 sm:grid-cols-[108px_minmax(0,1fr)] sm:gap-6">
          <div class="h-4 w-20 rounded bg-[var(--bg-raised)]" />
          <div class="space-y-3">
            <div class="h-5 w-3/4 rounded bg-[var(--bg-raised)]" />
            <div class="h-4 w-full rounded bg-[var(--bg-raised)]" />
            <div class="flex gap-2">
              <div class="h-5 w-14 rounded bg-[var(--bg-raised)]" />
              <div class="h-5 w-16 rounded bg-[var(--bg-raised)]" />
            </div>
          </div>
        </div>
      </div>

      <div
        v-else-if="error"
        class="blog-surface mt-6 flex flex-wrap items-center justify-between gap-4 p-6 text-sm"
        role="alert"
      >
        <div class="flex items-center gap-2 text-[var(--semantic-neg)]">
          <AlertCircle :size="18" :stroke-width="1.5" />
          <span>文章列表加载失败，请稍后重试</span>
        </div>
        <button type="button" class="blog-btn-secondary h-9 px-3 text-xs" @click="refresh()">
          <RotateCw :size="14" :stroke-width="1.5" />
          重试
        </button>
      </div>

      <div v-else-if="data && data.list.length" class="mt-2 divide-y divide-[var(--border-hairline)]">
        <ArticleCard v-for="article in data.list" :key="article.id" :article="article" />
      </div>

      <div v-else class="blog-surface mt-6 p-10 text-center">
        <p class="text-base font-medium text-[var(--text-primary)]">还没有已发布的文章</p>
        <p class="mt-2 text-sm text-[var(--text-muted)]">登录后台写下第一篇技术手记</p>
        <NuxtLink to="/admin" class="blog-btn-primary mt-5">进入后台</NuxtLink>
      </div>

      <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="goPage" />
    </section>
  </div>
</template>
