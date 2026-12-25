<script setup lang="ts">
import { ArrowLeft, ChevronRight, List } from 'lucide-vue-next'
import type { Article } from '~/types'

const route = useRoute()
const api = useBlogApi()
const slug = computed(() => String(route.params.slug))

const { data: article, error } = await useAsyncData<Article | null>(
  () => `article-${slug.value}`,
  () => api.get<Article>(`/api/articles/${encodeURIComponent(slug.value)}`),
  { watch: [slug] },
)

if (error.value || !article.value) {
  throw createError({ statusCode: 404, statusMessage: '文章不存在或尚未发布', fatal: true })
}

const rendered = computed(() => renderMarkdown(article.value?.content || ''))
const publishedAt = computed(() => article.value?.publishAt || article.value?.createdAt || '')
const reading = computed(() => readingMinutes(article.value?.content || ''))
const primaryCategory = computed(() => article.value?.categories?.[0] ?? null)

useSeoMeta({
  title: computed(() => article.value?.title || ''),
  description: computed(() => article.value?.excerpt || ''),
  ogTitle: computed(() => article.value?.title || ''),
  ogDescription: computed(() => article.value?.excerpt || ''),
  ogType: 'article',
})
</script>

<template>
  <article v-if="article" class="mx-auto max-w-3xl px-4 py-10 sm:px-6 sm:py-14">
    <header>
      <nav aria-label="面包屑导航" class="flex flex-wrap items-center gap-1.5 text-xs text-[var(--text-muted)]">
        <NuxtLink to="/" class="blog-focus rounded transition-colors duration-150 ease-editorial hover:text-[var(--text-primary)]">
          首页
        </NuxtLink>
        <ChevronRight :size="14" :stroke-width="1.5" aria-hidden="true" />
        <template v-if="primaryCategory">
          <NuxtLink
            :to="`/categories/${primaryCategory.slug}`"
            class="blog-focus rounded transition-colors duration-150 ease-editorial hover:text-[var(--text-primary)]"
          >
            {{ primaryCategory.name }}
          </NuxtLink>
          <ChevronRight :size="14" :stroke-width="1.5" aria-hidden="true" />
        </template>
        <span class="truncate text-[var(--text-secondary)]">{{ article.title }}</span>
      </nav>

      <h1 class="heading-balance mt-5 text-3xl font-bold leading-[1.25] tracking-[-0.02em] text-[var(--text-primary)] sm:text-[38px]">
        {{ article.title }}
      </h1>

      <div class="num mt-4 flex flex-wrap items-center gap-x-3 gap-y-1 font-mono text-xs text-[var(--text-muted)]">
        <time :datetime="publishedAt">{{ formatDate(publishedAt) }}</time>
        <span aria-hidden="true">·</span>
        <span>约 {{ reading }} 分钟阅读</span>
        <span aria-hidden="true">·</span>
        <span>{{ article.viewCount ?? 0 }} 次阅读</span>
      </div>

      <div
        v-if="(article.categories && article.categories.length) || (article.tags && article.tags.length)"
        class="mt-5 flex flex-wrap gap-2"
      >
        <NuxtLink
          v-for="category in article.categories"
          :key="category.id"
          :to="`/categories/${category.slug}`"
          class="blog-tag blog-tag-accent"
        >
          {{ category.name }}
        </NuxtLink>
        <NuxtLink
          v-for="tag in article.tags"
          :key="tag.id"
          :to="`/tags/${tag.slug}`"
          class="blog-tag"
        >
          {{ tag.name }}
        </NuxtLink>
      </div>

      <img
        v-if="article.coverImage"
        :src="article.coverImage"
        :alt="article.title"
        class="mt-8 aspect-[16/9] w-full rounded-xl border border-[var(--border-hairline)] object-cover"
      >
    </header>

    <nav
      v-if="rendered.headings.length >= 2"
      aria-label="文章目录"
      class="blog-surface mt-8 border-l-2 border-l-[var(--accent)] p-5"
    >
      <p class="flex items-center gap-2 text-xs font-semibold text-[var(--text-muted)]">
        <List :size="15" :stroke-width="1.5" aria-hidden="true" />
        <span>目录</span>
      </p>
      <ul class="mt-3 space-y-2">
        <li
          v-for="heading in rendered.headings"
          :key="heading.id"
          :class="heading.level === 3 ? 'pl-4' : ''"
        >
          <a
            :href="`#${heading.id}`"
            class="blog-focus inline-block rounded text-sm text-[var(--text-secondary)] transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
          >
            {{ heading.text }}
          </a>
        </li>
      </ul>
    </nav>

    <div class="article-prose mt-10" v-html="rendered.html" />

    <div class="mt-14 flex flex-wrap items-center justify-between gap-4 border-t border-[var(--border-hairline)] pt-6 text-xs">
      <NuxtLink
        to="/"
        class="blog-focus inline-flex items-center gap-1.5 rounded font-medium text-[var(--text-secondary)] transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
      >
        <ArrowLeft :size="15" :stroke-width="1.5" aria-hidden="true" />
        <span>返回首页</span>
      </NuxtLink>
      <span class="num font-mono text-[var(--text-muted)]">更新于 {{ formatDate(article.updatedAt) }}</span>
    </div>

    <PostComments :article-id="article.id" />
  </article>
</template>
