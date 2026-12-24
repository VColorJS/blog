<script setup lang="ts">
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
      <div class="tech-mono flex items-center gap-1.5 text-[11px] text-slate-400">
        <NuxtLink to="/" class="transition hover:text-cyan-600 dark:hover:text-cyan-300">~/blog</NuxtLink>
        <span class="text-slate-300 dark:text-slate-600">/</span>
        <span>posts</span>
        <span class="text-slate-300 dark:text-slate-600">/</span>
        <span class="truncate text-cyan-600 dark:text-cyan-300">{{ article.slug }}</span>
      </div>

      <div class="mt-6 flex flex-wrap items-center gap-x-3 gap-y-1 font-mono text-[11px] uppercase tracking-wide text-slate-400">
        <time :datetime="publishedAt">{{ formatDate(publishedAt) }}</time>
        <span class="text-slate-300 dark:text-slate-600">/</span>
        <span>{{ reading }} min read</span>
        <span class="text-slate-300 dark:text-slate-600">/</span>
        <span>{{ article.viewCount ?? 0 }} views</span>
      </div>

      <h1 class="mt-3 text-3xl font-bold leading-tight tracking-tight sm:text-[42px]">
        <span class="grad-text">{{ article.title }}</span>
      </h1>

      <div class="mt-5 flex flex-wrap gap-1.5">
        <NuxtLink
          v-for="category in article.categories"
          :key="category.id"
          :to="`/categories/${category.slug}`"
          class="tech-chip !border-cyan-400/40 !text-cyan-700 dark:!border-cyan-400/30 dark:!text-cyan-300"
        >
          {{ category.name }}
        </NuxtLink>
        <NuxtLink
          v-for="tag in article.tags"
          :key="tag.id"
          :to="`/tags/${tag.slug}`"
          class="tech-chip"
        >
          # {{ tag.name }}
        </NuxtLink>
      </div>

      <img
        v-if="article.coverImage"
        :src="article.coverImage"
        :alt="article.title"
        class="mt-7 aspect-[16/8] w-full rounded-xl object-cover ring-1 ring-slate-200 dark:ring-white/10"
      >
    </header>

    <nav v-if="rendered.headings.length >= 2" class="tech-card mt-8 p-4">
      <p class="tech-kicker">// on this page</p>
      <ul class="mt-3 space-y-1.5">
        <li v-for="heading in rendered.headings" :key="heading.id" :class="heading.level === 3 ? 'pl-4' : ''">
          <a
            :href="`#${heading.id}`"
            class="tech-mono text-[12px] text-slate-500 transition hover:text-cyan-600 dark:text-slate-400 dark:hover:text-cyan-300"
          >
            <span class="text-cyan-500/60">#</span> {{ heading.text }}
          </a>
        </li>
      </ul>
    </nav>

    <div class="article-prose mt-8" v-html="rendered.html" />

    <div class="mt-12 flex items-center justify-between border-t border-slate-200/80 pt-6 dark:border-white/[0.06]">
      <NuxtLink to="/" class="tech-mono text-xs text-cyan-600 transition hover:text-cyan-500 dark:text-cyan-400">← 返回首页</NuxtLink>
      <span class="tech-mono text-[11px] uppercase text-slate-400">updated {{ formatDate(article.updatedAt) }}</span>
    </div>

    <PostComments :article-id="article.id" />
  </article>
</template>
