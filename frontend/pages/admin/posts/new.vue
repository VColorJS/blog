<script setup lang="ts">
definePageMeta({ layout: 'admin' })
useSeoMeta({ title: '新建文章 · 博客后台' })
</script>

<template>
  <div>
    <div class="mb-6">
      <NuxtLink to="/admin/posts" class="text-sm text-slate-500 hover:text-blue-600 dark:text-slate-400">← 文章管理</NuxtLink>
      <h1 class="mt-1 text-2xl font-bold tracking-tight">新建文章</h1>
    </div>
    <ArticleEditorForm />
  </div>
</template>
