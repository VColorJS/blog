<script setup lang="ts">
import type { ApiResponse, Stats } from '~/types'

definePageMeta({ layout: 'admin' })

const { data: stats, refresh: refreshStats } = await useAsyncData<Stats>(
  'admin-stats',
  () => $fetch<ApiResponse<Stats>>('/api/admin/stats').then(r => r.data),
  {
    default: () => ({
      totalViews: 0,
      articleCount: 0,
      publishedCount: 0,
      draftCount: 0,
      scheduledCount: 0,
      commentCount: 0,
      pendingComments: 0,
      topArticles: [],
      dailyViews: [],
    }),
  },
)

onMounted(() => refreshStats())

const maxDaily = computed(() => Math.max(1, ...(stats.value?.dailyViews || []).map(d => d.views)))

function barHeight(views: number): string {
  return `${Math.max(3, Math.round((views / maxDaily.value) * 100))}%`
}

const cards = computed(() => [
  { label: '总阅读量', value: stats.value?.totalViews ?? 0, hint: '全部文章累计', accent: 'text-blue-600 dark:text-blue-400' },
  { label: '文章总数', value: stats.value?.articleCount ?? 0, hint: `已发布 ${stats.value?.publishedCount ?? 0} · 草稿 ${stats.value?.draftCount ?? 0}`, accent: 'text-slate-900 dark:text-slate-100' },
  { label: '待审核评论', value: stats.value?.pendingComments ?? 0, hint: `评论总数 ${stats.value?.commentCount ?? 0}`, accent: 'text-amber-600 dark:text-amber-400' },
  { label: '定时发布', value: stats.value?.scheduledCount ?? 0, hint: '已排期的文章', accent: 'text-violet-600 dark:text-violet-400' },
])

useSeoMeta({ title: '仪表盘 · 博客后台' })
</script>

<template>
  <div>
    <div class="flex flex-wrap items-center justify-between gap-3">
      <div>
        <h1 class="text-2xl font-bold tracking-tight">仪表盘</h1>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">博客内容与阅读情况概览。</p>
      </div>
      <div class="flex flex-wrap gap-2">
        <NuxtLink to="/admin/posts/new" class="btn btn-primary">＋ 新建文章</NuxtLink>
        <NuxtLink to="/admin/comments" class="btn btn-secondary">审核评论</NuxtLink>
      </div>
    </div>

    <div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <div v-for="card in cards" :key="card.label" class="card p-5">
        <p class="text-sm text-slate-500 dark:text-slate-400">{{ card.label }}</p>
        <p class="mt-2 text-3xl font-bold" :class="card.accent">{{ card.value }}</p>
        <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">{{ card.hint }}</p>
      </div>
    </div>

    <div class="mt-6 grid gap-4 lg:grid-cols-3">
      <div class="card p-5 lg:col-span-2">
        <div class="flex items-center justify-between">
          <h2 class="font-semibold">近 14 天阅读趋势</h2>
          <span class="text-xs text-slate-400">按 UTC 日期统计</span>
        </div>
        <div class="mt-6 flex h-44 items-end gap-1 sm:gap-2">
          <div v-for="day in stats?.dailyViews || []" :key="day.date" class="group flex h-full flex-1 flex-col justify-end">
            <div
              class="relative w-full rounded-t-md bg-blue-500/75 transition group-hover:bg-blue-600"
              :style="{ height: barHeight(day.views) }"
            >
              <span class="absolute -top-5 left-1/2 -translate-x-1/2 text-[10px] text-slate-500 opacity-0 transition group-hover:opacity-100 dark:text-slate-400">
                {{ day.views }}
              </span>
            </div>
            <span class="mt-1 hidden text-center text-[10px] text-slate-400 sm:block">{{ day.date.slice(5) }}</span>
          </div>
        </div>
      </div>

      <div class="card p-5">
        <h2 class="font-semibold">热门文章 Top 5</h2>
        <ul v-if="stats && stats.topArticles.length" class="mt-3 space-y-3">
          <li v-for="(item, index) in stats.topArticles" :key="item.id" class="flex items-start gap-2">
            <span
              class="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded text-xs font-semibold"
              :class="index < 3 ? 'bg-blue-100 text-blue-700 dark:bg-blue-500/20 dark:text-blue-300' : 'bg-slate-100 text-slate-500 dark:bg-slate-800'"
            >
              {{ index + 1 }}
            </span>
            <div class="min-w-0 flex-1">
              <NuxtLink :to="`/posts/${item.slug}`" target="_blank" class="line-clamp-2 text-sm font-medium text-slate-700 hover:text-blue-600 dark:text-slate-300 dark:hover:text-blue-400">
                {{ item.title }}
              </NuxtLink>
              <p class="mt-0.5 text-xs text-slate-400">{{ item.viewCount }} 次阅读</p>
            </div>
          </li>
        </ul>
        <p v-else class="mt-3 text-sm text-slate-500">暂无数据。</p>
      </div>
    </div>

    <div class="mt-6 grid gap-4 sm:grid-cols-3">
      <NuxtLink to="/admin/posts" class="card p-5 transition hover:border-blue-300 dark:hover:border-blue-700">
        <p class="font-medium">文章管理</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">新建、编辑、定时发布与导出 Markdown</p>
      </NuxtLink>
      <NuxtLink to="/admin/import" class="card p-5 transition hover:border-blue-300 dark:hover:border-blue-700">
        <p class="font-medium">Markdown 导入</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">把本地 .md 文件导入为文章</p>
      </NuxtLink>
      <NuxtLink to="/admin/settings" class="card p-5 transition hover:border-blue-300 dark:hover:border-blue-700">
        <p class="font-medium">站点设置</p>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">修改站点标题、简介与社交链接</p>
      </NuxtLink>
    </div>
  </div>
</template>
