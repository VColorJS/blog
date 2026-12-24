<script setup lang="ts">
definePageMeta({ layout: 'admin' })

const route = useRoute()
const id = computed(() => Number(route.params.id))
useSeoMeta({ title: '编辑文章 · 博客后台' })
</script>

<template>
  <div>
    <div class="mb-6 flex flex-wrap items-center justify-between gap-2">
      <div>
        <NuxtLink to="/admin/posts" class="text-sm text-slate-500 hover:text-blue-600 dark:text-slate-400">← 文章管理</NuxtLink>
        <h1 class="mt-1 text-2xl font-bold tracking-tight">编辑文章</h1>
      </div>
    </div>
    <ArticleEditorForm :article-id="id" />
  </div>
</template>
