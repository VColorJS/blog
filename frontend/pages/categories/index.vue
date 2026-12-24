<script setup lang="ts">
import type { Category } from '~/types'

const api = useBlogApi()
const { data: categories } = await useAsyncData<Category[]>('all-categories', () => api.get<Category[]>('/api/categories'), {
  default: () => [],
})

useSeoMeta({ title: '分类' })
</script>

<template>
  <div class="mx-auto max-w-5xl px-4 py-10 sm:px-6 sm:py-14">
    <h1 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">分类</h1>
    <p class="mt-2 text-slate-500 dark:text-slate-400">按分类浏览文章。</p>

    <div v-if="categories && categories.length" class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <NuxtLink
        v-for="category in categories"
        :key="category.id"
        :to="`/categories/${category.slug}`"
        class="card flex items-center justify-between gap-4 p-5 transition hover:border-blue-300 hover:shadow-sm dark:hover:border-blue-700"
      >
        <span class="font-medium text-slate-800 dark:text-slate-200">{{ category.name }}</span>
        <span class="badge bg-blue-50 text-blue-700 dark:bg-blue-500/10 dark:text-blue-300">{{ category.articleCount ?? 0 }} 篇</span>
      </NuxtLink>
    </div>
    <p v-else class="mt-8 text-slate-500">还没有分类。</p>
  </div>
</template>
