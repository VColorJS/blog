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
      <div class="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm text-slate-500 dark:text-slate-400">
        <time :datetime="publishedAt">{{ formatDate(publishedAt) }}</time>
        <span aria-hidden="true">·</span>
        <span>{{ reading }} 分钟阅读</span>
        <span aria-hidden="true">·</span>
        <span>{{ article.viewCount ?? 0 }} 次阅读</span>
      </div>

      <h1 class="mt-3 text-3xl font-bold leading-tight tracking-tight text-slate-900 sm:text-4xl dark:text-slate-100">
        {{ article.title }}
      </h1>

      <div class="mt-4 flex flex-wrap gap-2 text-xs">
        <NuxtLink
          v-for="category in article.categories"
          :key="category.id"
          :to="`/categories/${category.slug}`"
          class="badge bg-blue-50 text-blue-700 transition hover:bg-blue-100 dark:bg-blue-500/10 dark:text-blue-300 dark:hover:bg-blue-500/20"
        >
          {{ category.name }}
        </NuxtLink>
        <NuxtLink
          v-for="tag in article.tags"
          :key="tag.id"
          :to="`/tags/${tag.slug}`"
          class="badge bg-slate-100 text-slate-600 transition hover:bg-slate-200 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-700"
        >
          # {{ tag.name }}
        </NuxtLink>
      </div>

      <img
        v-if="article.coverImage"
        :src="article.coverImage"
        :alt="article.title"
        class="mt-6 aspect-[16/8] w-full rounded-2xl object-cover"
      >
    </header>

    <nav v-if="rendered.headings.length >= 2" class="mt-8 rounded-xl border border-slate-200 bg-slate-50 p-4 text-sm dark:border-slate-800 dark:bg-slate-900">
      <p class="font-medium text-slate-800 dark:text-slate-200">目录</p>
      <ul class="mt-2 space-y-1">
        <li v-for="heading in rendered.headings" :key="heading.id" :class="heading.level === 3 ? 'pl-4' : ''">
          <a :href="`#${heading.id}`" class="text-slate-600 hover:text-blue-600 dark:text-slate-400 dark:hover:text-blue-400">
            {{ heading.text }}
          </a>
        </li>
      </ul>
    </nav>

    <div class="article-prose mt-8" v-html="rendered.html" />

    <div class="mt-10 flex items-center justify-between border-t border-slate-200 pt-6 dark:border-slate-800">
      <NuxtLink to="/" class="text-sm text-blue-600 hover:underline dark:text-blue-400">← 返回首页</NuxtLink>
      <span class="text-xs text-slate-400">最后更新于 {{ formatDate(article.updatedAt) }}</span>
    </div>

    <PostComments :article-id="article.id" />
  </article>
</template>
