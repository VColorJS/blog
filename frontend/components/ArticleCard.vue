<script setup lang="ts">
import type { Article } from '~/types'

withDefaults(defineProps<{ article: Article; index?: number }>(), { index: 0 })
</script>

<template>
  <article class="tech-card tech-card-hover group flex flex-col p-5">
    <NuxtLink :to="`/posts/${article.slug}`" class="flex flex-1 flex-col">
      <img
        v-if="article.coverImage"
        :src="article.coverImage"
        :alt="article.title"
        loading="lazy"
        class="mb-4 aspect-[16/9] w-full rounded-lg object-cover ring-1 ring-slate-200 dark:ring-white/10"
      >
      <div class="flex items-center gap-2 font-mono text-[11px] tracking-wide text-slate-400 dark:text-slate-500">
        <span>{{ formatDate(article.publishAt || article.createdAt) }}</span>
        <span class="text-slate-300 dark:text-slate-600">/</span>
        <span>{{ readingMinutes(article.content || article.excerpt) }} MIN READ</span>
        <span class="ml-auto text-cyan-600/60 dark:text-cyan-300/50">#{{ String(index + 1).padStart(2, '0') }}</span>
      </div>

      <h2 class="mt-3 text-[17px] font-semibold leading-snug text-slate-900 transition-colors group-hover:text-cyan-700 dark:text-slate-100 dark:group-hover:text-cyan-300">
        {{ article.title }}
        <span class="ml-0.5 inline-block -translate-x-1 text-cyan-500 opacity-0 transition duration-300 group-hover:translate-x-0 group-hover:opacity-100">→</span>
      </h2>

      <p v-if="article.excerpt" class="mt-2 line-clamp-3 text-sm leading-relaxed text-slate-500 dark:text-slate-400">
        {{ article.excerpt }}
      </p>

      <div class="mt-4 flex flex-wrap items-center gap-1.5">
        <span v-for="tag in article.tags" :key="tag.id" class="tech-chip"># {{ tag.name }}</span>
        <span class="ml-auto flex items-center gap-1 font-mono text-[11px] text-slate-400 dark:text-slate-500">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" class="h-3.5 w-3.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M2.036 12.322a1.012 1.012 0 0 1 0-.639C3.423 7.51 7.36 4.5 12 4.5c4.638 0 8.573 3.007 9.963 7.178.07.207.07.431 0 .639C20.577 16.49 16.64 19.5 12 19.5c-4.638 0-8.573-3.007-9.963-7.178Z" />
            <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0Z" />
          </svg>
          {{ article.viewCount ?? 0 }}
        </span>
      </div>
    </NuxtLink>
  </article>
</template>
