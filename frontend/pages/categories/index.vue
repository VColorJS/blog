<script setup lang="ts">
import { AlertCircle, ArrowRight, RotateCw } from 'lucide-vue-next'
import type { Category } from '~/types'

const api = useBlogApi()
const { data: categories, pending, error, refresh } = await useAsyncData<Category[]>(
  'all-categories',
  () => api.get<Category[]>('/api/categories'),
  { default: () => [] },
)

useSeoMeta({ title: '分类' })
</script>

<template>
  <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 sm:py-16">
    <header class="border-b border-[var(--border-hairline)] pb-6">
      <h1 class="heading-balance text-3xl font-bold tracking-[-0.02em] text-[var(--text-primary)] sm:text-4xl">
        分类
      </h1>
      <p class="mt-2 text-sm text-[var(--text-secondary)]">按主题目录浏览已发布文章</p>
    </header>

    <div v-if="pending" class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-label="分类加载中">
      <div v-for="i in 3" :key="i" class="blog-surface p-5">
        <div class="h-5 w-24 rounded bg-[var(--bg-raised)]" />
        <div class="mt-2 h-3.5 w-16 rounded bg-[var(--bg-raised)]" />
      </div>
    </div>

    <div
      v-else-if="error"
      class="blog-surface mt-8 flex flex-wrap items-center justify-between gap-4 p-6 text-sm"
      role="alert"
    >
      <span class="inline-flex items-center gap-2 text-[var(--semantic-neg)]">
        <AlertCircle :size="18" :stroke-width="1.5" />
        分类列表加载失败，请重试
      </span>
      <button type="button" class="blog-btn-secondary h-9 px-3 text-xs" @click="refresh()">
        <RotateCw :size="14" :stroke-width="1.5" />
        重试
      </button>
    </div>

    <div v-else-if="categories && categories.length" class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <NuxtLink
        v-for="category in categories"
        :key="category.id"
        :to="`/categories/${category.slug}`"
        class="blog-surface blog-focus group flex items-center justify-between gap-4 p-5 transition-colors duration-150 ease-editorial hover:border-[var(--border-strong)] hover:bg-[var(--bg-raised)]"
      >
        <div class="min-w-0">
          <p class="truncate text-base font-semibold text-[var(--text-primary)] transition-colors duration-150 group-hover:text-[var(--accent)]">
            {{ category.name }}
          </p>
          <p class="mt-1 truncate font-mono text-xs text-[var(--text-muted)]">/{{ category.slug }}</p>
        </div>
        <span class="num inline-flex shrink-0 items-center gap-1 font-mono text-xs text-[var(--text-muted)] group-hover:text-[var(--text-primary)]">
          <span>{{ category.articleCount ?? 0 }} 篇</span>
          <ArrowRight :size="14" :stroke-width="1.5" aria-hidden="true" />
        </span>
      </NuxtLink>
    </div>

    <div v-else class="blog-surface mt-8 p-10 text-center text-sm text-[var(--text-muted)]">
      暂时还没有分类
    </div>
  </div>
</template>
