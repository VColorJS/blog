<script setup lang="ts">
import type { ApiResponse, Article, PageResult } from '~/types'

definePageMeta({ layout: 'admin' })

const page = ref(1)
const size = 10
const statusFilter = ref('')
const keyword = ref('')
const appliedKeyword = ref('')

const { data, pending, refresh } = await useAsyncData<PageResult<Article>>(
  'admin-articles',
  () => $fetch<ApiResponse<PageResult<Article>>>('/api/admin/articles', {
    query: {
      page: page.value,
      size,
      status: statusFilter.value || undefined,
      q: appliedKeyword.value || undefined,
    },
  }).then(r => r.data),
  { default: () => ({ list: [], total: 0, page: 1, size, totalPages: 0 }) },
)

// Admin pages are client-rendered SPAs; force a fresh list when returning from an edit.
onMounted(() => refresh())

async function changePage(next: number) {
  page.value = next
  await refresh()
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function changeStatus() {
  page.value = 1
  await refresh()
}

async function applySearch() {
  appliedKeyword.value = keyword.value.trim()
  page.value = 1
  await refresh()
}

async function remove(article: Article) {
  if (!window.confirm(`确定删除文章「${article.title}」吗？此操作不可恢复，相关评论与阅读记录也会被删除。`)) return
  try {
    await $fetch(`/api/admin/articles/${article.id}`, { method: 'DELETE' })
    await refresh()
  } catch (e: any) {
    window.alert(e?.data?.message || '删除失败')
  }
}

function exportArticle(article: Article) {
  window.open(`/api/admin/articles/${article.id}/export`, '_blank')
}

function statusClass(status: string): string {
  if (status === 'PUBLISHED') return 'bg-green-50 text-green-700 dark:bg-green-500/10 dark:text-green-400'
  if (status === 'SCHEDULED') return 'bg-violet-50 text-violet-700 dark:bg-violet-500/10 dark:text-violet-400'
  return 'bg-slate-100 text-slate-600 dark:bg-slate-800 dark:text-slate-300'
}

useSeoMeta({ title: '文章管理 · 博客后台' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">文章管理</h1>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">共 {{ data?.total || 0 }} 篇文章</p>
      </div>
      <NuxtLink to="/admin/posts/new" class="btn btn-primary">＋ 新建文章</NuxtLink>
    </div>

    <div class="card mt-5 flex flex-wrap items-center gap-2 p-3">
      <select v-model="statusFilter" class="input w-auto min-w-[130px]" aria-label="按状态筛选" @change="changeStatus">
        <option value="">全部状态</option>
        <option value="PUBLISHED">已发布</option>
        <option value="DRAFT">草稿</option>
        <option value="SCHEDULED">定时发布</option>
      </select>
      <form class="flex flex-1 items-center gap-2" @submit.prevent="applySearch">
        <input v-model="keyword" class="input min-w-[140px] flex-1" type="search" placeholder="搜索标题或 slug…">
        <button type="submit" class="btn btn-secondary shrink-0">搜索</button>
      </form>
    </div>

    <div v-if="pending" class="card mt-4 space-y-3 p-4">
      <div v-for="i in 5" :key="i" class="h-8 animate-pulse rounded bg-slate-100 dark:bg-slate-800" />
    </div>

    <div v-else-if="data && data.list.length" class="card mt-4 overflow-x-auto">
      <table class="w-full min-w-[760px] text-left text-sm">
        <thead class="border-b border-slate-200 text-xs uppercase tracking-wide text-slate-400 dark:border-slate-800">
          <tr>
            <th class="px-4 py-3 font-medium">标题</th>
            <th class="px-4 py-3 font-medium">状态</th>
            <th class="hidden px-4 py-3 font-medium lg:table-cell">发布时间</th>
            <th class="hidden px-4 py-3 font-medium md:table-cell">阅读</th>
            <th class="px-4 py-3 text-right font-medium">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="article in data.list" :key="article.id" class="border-b border-slate-100 last:border-0 dark:border-slate-800/70">
            <td class="max-w-[320px] px-4 py-3">
              <NuxtLink :to="`/admin/posts/${article.id}/edit`" class="line-clamp-2 font-medium text-slate-800 hover:text-blue-600 dark:text-slate-200 dark:hover:text-blue-400">
                {{ article.title }}
              </NuxtLink>
              <p class="mt-0.5 truncate text-xs text-slate-400">/posts/{{ article.slug }}</p>
            </td>
            <td class="px-4 py-3">
              <span class="badge" :class="statusClass(article.status)">{{ statusLabel(article.status) }}</span>
              <p v-if="article.status === 'SCHEDULED' && article.publishAt" class="mt-1 text-xs text-slate-400">{{ formatDateTime(article.publishAt) }}</p>
            </td>
            <td class="hidden px-4 py-3 text-xs text-slate-500 lg:table-cell">{{ formatDateTime(article.publishAt || article.createdAt) }}</td>
            <td class="hidden px-4 py-3 text-xs text-slate-500 md:table-cell">{{ article.viewCount ?? 0 }}</td>
            <td class="px-4 py-3">
              <div class="flex items-center justify-end gap-1.5 text-xs">
                <NuxtLink :to="`/admin/posts/${article.id}/edit`" class="rounded px-2 py-1 text-blue-600 hover:bg-blue-50 dark:text-blue-400 dark:hover:bg-blue-500/10">编辑</NuxtLink>
                <NuxtLink v-if="article.status === 'PUBLISHED'" :to="`/posts/${article.slug}`" target="_blank" class="rounded px-2 py-1 text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800">查看</NuxtLink>
                <button type="button" class="rounded px-2 py-1 text-slate-500 hover:bg-slate-100 dark:hover:bg-slate-800" @click="exportArticle(article)">导出</button>
                <button type="button" class="rounded px-2 py-1 text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-500/10" @click="remove(article)">删除</button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-else class="card mt-4 p-10 text-center">
      <p class="text-slate-500">没有符合条件的文章。</p>
      <NuxtLink to="/admin/posts/new" class="btn btn-primary mt-4">写第一篇文章</NuxtLink>
    </div>

    <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="changePage" />
  </div>
</template>
