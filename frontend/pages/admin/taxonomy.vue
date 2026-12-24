<script setup lang="ts">
import type { ApiResponse, Category, Tag } from '~/types'

definePageMeta({ layout: 'admin' })

const { data: tags, refresh: refreshTags } = await useAsyncData<Tag[]>(
  'admin-tags',
  () => $fetch<ApiResponse<Tag[]>>('/api/tags').then(r => r.data),
  { default: () => [] },
)
const { data: categories, refresh: refreshCategories } = await useAsyncData<Category[]>(
  'admin-categories',
  () => $fetch<ApiResponse<Category[]>>('/api/categories').then(r => r.data),
  { default: () => [] },
)

onMounted(() => {
  refreshTags()
  refreshCategories()
})

useSeoMeta({ title: '标签 / 分类 · 博客后台' })
</script>

<template>
  <div>
    <h1 class="text-2xl font-bold tracking-tight">标签 / 分类</h1>
    <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">管理文章使用的标签与分类，名称和 slug 都会用于前台链接。</p>

    <div class="mt-6 grid gap-6 lg:grid-cols-2">
      <TaxonomyManager type="tags" :items="tags || []" @changed="refreshTags" />
      <TaxonomyManager type="categories" :items="categories || []" @changed="refreshCategories" />
    </div>
  </div>
</template>
