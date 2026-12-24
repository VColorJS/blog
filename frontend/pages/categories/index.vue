<script setup lang="ts">
import type { Category } from '~/types'

const api = useBlogApi()
const { data: categories } = await useAsyncData<Category[]>('all-categories', () => api.get<Category[]>('/api/categories'), {
  default: () => [],
})

useSeoMeta({ title: '分类' })
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-12 sm:px-6 sm:py-16">
    <p class="tech-kicker">// categories</p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">分类</h1>
    <p class="mt-2 text-slate-500 dark:text-slate-400">按分类浏览文章。</p>

    <div v-if="categories && categories.length" class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <NuxtLink
        v-for="category in categories"
        :key="category.id"
        :to="`/categories/${category.slug}`"
        class="tech-card tech-card-hover group flex items-center justify-between gap-4 p-5"
      >
        <div class="min-w-0">
          <p class="truncate font-medium text-slate-800 dark:text-slate-200">{{ category.name }}</p>
          <p class="tech-mono mt-1 truncate text-[10px] text-slate-400">/{{ category.slug }}</p>
        </div>
        <span class="tech-mono shrink-0 text-[11px] text-cyan-600/80 dark:text-cyan-300/70">
          {{ category.articleCount ?? 0 }} 篇 →
        </span>
      </NuxtLink>
    </div>
    <p v-else class="mt-8 text-slate-500">还没有分类。</p>
  </div>
</template>
