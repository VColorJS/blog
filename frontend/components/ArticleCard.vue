<script setup lang="ts">
import type { Article } from '~/types'

defineProps<{ article: Article }>()
</script>

<template>
  <article class="group card p-5 transition hover:border-blue-300 hover:shadow-md dark:hover:border-blue-700">
    <NuxtLink :to="`/posts/${article.slug}`" class="block">
      <img
        v-if="article.coverImage"
        :src="article.coverImage"
        :alt="article.title"
        loading="lazy"
        class="mb-4 aspect-[16/9] w-full rounded-xl object-cover"
      >
      <div class="flex items-center gap-2 text-xs text-slate-500 dark:text-slate-400">
        <time :datetime="article.publishAt || article.createdAt">{{ formatDate(article.publishAt || article.createdAt) }}</time>
        <span aria-hidden="true">·</span>
        <span>{{ readingMinutes(article.content || article.excerpt) }} 分钟阅读</span>
      </div>
      <h2 class="mt-2 text-lg font-semibold leading-snug text-slate-900 transition group-hover:text-blue-600 dark:text-slate-100 dark:group-hover:text-blue-400">
        {{ article.title }}
      </h2>
      <p v-if="article.excerpt" class="mt-2 line-clamp-3 text-sm leading-relaxed text-slate-600 dark:text-slate-400">
        {{ article.excerpt }}
      </p>
    </NuxtLink>

    <div class="mt-4 flex flex-wrap items-center gap-2 text-xs">
      <NuxtLink
        v-for="tag in article.tags"
        :key="tag.id"
        :to="`/tags/${tag.slug}`"
        class="badge bg-slate-100 text-slate-600 transition hover:bg-blue-100 hover:text-blue-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-blue-500/20 dark:hover:text-blue-300"
      >
        # {{ tag.name }}
      </NuxtLink>
      <span class="ml-auto flex items-center gap-1 text-slate-400 dark:text-slate-500">
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" class="h-3.5 w-3.5">
          <path stroke-linecap="round" stroke-linejoin="round" d="M2.036 12.322a1.012 1.012 0 0 1 0-.639C3.423 7.51 7.36 4.5 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.207.07.431 0 .639C20.577 16.49 16.64 19.5 12 19.5c-4.638 0-8.573-3.007-9.963-7.178Z" />
          <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z" />
        </svg>
        {{ article.viewCount ?? 0 }}
      </span>
    </div>
  </article>
</template>
