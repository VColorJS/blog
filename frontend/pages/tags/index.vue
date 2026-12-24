<script setup lang="ts">
import type { Tag } from '~/types'

const api = useBlogApi()
const { data: tags } = await useAsyncData<Tag[]>('all-tags', () => api.get<Tag[]>('/api/tags'), {
  default: () => [],
})

useSeoMeta({ title: '标签' })
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-14">
    <h1 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">标签</h1>
    <p class="mt-2 text-slate-500 dark:text-slate-400">按主题浏览文章。</p>

    <div v-if="tags && tags.length" class="mt-8 flex flex-wrap gap-3">
      <NuxtLink
        v-for="tag in tags"
        :key="tag.id"
        :to="`/tags/${tag.slug}`"
        class="card inline-flex items-center gap-2 px-4 py-2 text-sm text-slate-700 transition hover:border-blue-300 hover:text-blue-600 dark:text-slate-300 dark:hover:border-blue-700 dark:hover:text-blue-400"
      >
        <span># {{ tag.name }}</span>
        <span class="badge bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-400">{{ tag.articleCount ?? 0 }}</span>
      </NuxtLink>
    </div>
    <p v-else class="mt-8 text-slate-500">还没有标签。</p>
  </div>
</template>
