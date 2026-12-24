<script setup lang="ts">
import type { ApiResponse, CommentAdmin, PageResult } from '~/types'

definePageMeta({ layout: 'admin' })

const statusFilter = ref('PENDING')
const page = ref(1)
const size = 10

const { data, pending, refresh } = await useAsyncData<PageResult<CommentAdmin>>(
  'admin-comments',
  () => $fetch<ApiResponse<PageResult<CommentAdmin>>>('/api/admin/comments', {
    query: { page: page.value, size, status: statusFilter.value || undefined },
  }).then(r => r.data),
  { default: () => ({ list: [], total: 0, page: 1, size, totalPages: 0 }) },
)

onMounted(() => refresh())

const tabs = [
  { value: 'PENDING', label: '待审核' },
  { value: 'APPROVED', label: '已通过' },
  { value: 'REJECTED', label: '已驳回' },
  { value: '', label: '全部' },
]

async function switchTab(value: string) {
  statusFilter.value = value
  page.value = 1
  await refresh()
}

async function changePage(next: number) {
  page.value = next
  await refresh()
  if (import.meta.client) window.scrollTo({ top: 0, behavior: 'smooth' })
}

async function moderate(id: number, status: string) {
  try {
    await $fetch(`/api/admin/comments/${id}`, { method: 'PATCH', body: { status } })
    await refresh()
  } catch (e: any) {
    window.alert(e?.data?.message || '操作失败')
  }
}

async function remove(id: number) {
  if (!window.confirm('确定删除该评论吗？它的回复也会一并删除。')) return
  try {
    await $fetch(`/api/admin/comments/${id}`, { method: 'DELETE' })
    await refresh()
  } catch (e: any) {
    window.alert(e?.data?.message || '删除失败')
  }
}

function moderationLabel(status: string): string {
  if (status === 'APPROVED') return '已通过'
  if (status === 'REJECTED') return '已驳回'
  return '待审核'
}

function moderationClass(status: string): string {
  if (status === 'APPROVED') return 'bg-green-50 text-green-700 dark:bg-green-500/10 dark:text-green-400'
  if (status === 'REJECTED') return 'bg-red-50 text-red-600 dark:bg-red-500/10 dark:text-red-400'
  return 'bg-amber-50 text-amber-700 dark:bg-amber-500/10 dark:text-amber-400'
}

useSeoMeta({ title: '评论审核 · 博客后台' })
</script>

<template>
  <div>
    <h1 class="text-2xl font-bold tracking-tight">评论审核</h1>
    <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">读者提交的评论默认待审核，通过后才会在文章页显示。</p>

    <div class="mt-5 flex flex-wrap gap-1.5">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        type="button"
        class="rounded-lg px-3 py-1.5 text-sm transition"
        :class="statusFilter === tab.value
          ? 'bg-blue-600 font-medium text-white'
          : 'bg-white text-slate-600 hover:bg-slate-100 dark:bg-slate-900 dark:text-slate-300 dark:hover:bg-slate-800'"
        @click="switchTab(tab.value)"
      >
        {{ tab.label }}
      </button>
    </div>

    <p class="mt-4 text-sm text-slate-500 dark:text-slate-400">共 {{ data?.total || 0 }} 条评论</p>

    <div v-if="pending" class="mt-4 space-y-3">
      <div v-for="i in 3" :key="i" class="card h-28 animate-pulse" />
    </div>

    <div v-else-if="data && data.list.length" class="mt-4 space-y-3">
      <article v-for="comment in data.list" :key="comment.id" class="card p-4">
        <div class="flex flex-wrap items-center gap-2 text-sm">
          <span class="font-medium text-slate-800 dark:text-slate-200">{{ comment.authorName }}</span>
          <span v-if="comment.authorEmail" class="text-xs text-slate-400">{{ comment.authorEmail }}</span>
          <span class="badge" :class="moderationClass(comment.status)">{{ moderationLabel(comment.status) }}</span>
          <span class="ml-auto text-xs text-slate-400">{{ formatDateTime(comment.createdAt) }}</span>
        </div>

        <p class="mt-2 whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700 dark:text-slate-300">{{ comment.content }}</p>

        <div class="mt-3 flex flex-wrap items-center gap-2 text-xs">
          <NuxtLink
            v-if="comment.articleSlug"
            :to="`/posts/${comment.articleSlug}`"
            target="_blank"
            class="text-blue-600 hover:underline dark:text-blue-400"
          >
            文章：{{ comment.articleTitle }}
          </NuxtLink>
          <span class="text-slate-400">IP：{{ comment.ip || '-' }}</span>

          <div class="ml-auto flex flex-wrap gap-1.5">
            <button
              v-if="comment.status !== 'APPROVED'"
              type="button"
              class="btn bg-green-600 px-3 py-1 text-xs text-white hover:bg-green-700"
              @click="moderate(comment.id, 'APPROVED')"
            >
              通过
            </button>
            <button
              v-if="comment.status !== 'REJECTED'"
              type="button"
              class="btn btn-secondary px-3 py-1 text-xs"
              @click="moderate(comment.id, 'REJECTED')"
            >
              驳回
            </button>
            <button
              type="button"
              class="btn px-3 py-1 text-xs text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-500/10"
              @click="remove(comment.id)"
            >
              删除
            </button>
          </div>
        </div>
      </article>
    </div>

    <div v-else class="card mt-4 p-10 text-center text-slate-500">暂无该状态的评论。</div>

    <PaginationControl :page="data?.page || 1" :total-pages="data?.totalPages || 0" @change="changePage" />
  </div>
</template>
