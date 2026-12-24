<script setup lang="ts">
import type { Tag } from '~/types'

const api = useBlogApi()
const { data: tags } = await useAsyncData<Tag[]>('all-tags', () => api.get<Tag[]>('/api/tags'), {
  default: () => [],
})

useSeoMeta({ title: '标签' })
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
    <p class="tech-kicker">// tags</p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">标签</h1>
    <p class="mt-2 text-slate-500 dark:text-slate-400">按主题浏览文章。</p>

    <div v-if="tags && tags.length" class="mt-8 flex flex-wrap gap-2">
      <NuxtLink
        v-for="tag in tags"
        :key="tag.id"
        :to="`/tags/${tag.slug}`"
        class="tech-card tech-card-hover inline-flex items-center gap-2 px-4 py-2.5 text-sm text-slate-700 dark:text-slate-300"
      >
        <span class="text-cyan-500/70">#</span>
        <span>{{ tag.name }}</span>
        <span class="tech-mono text-[11px] text-slate-400">{{ tag.articleCount ?? 0 }}</span>
      </NuxtLink>
    </div>
    <p v-else class="mt-8 text-slate-500">还没有标签。</p>
  </div>
</template>
