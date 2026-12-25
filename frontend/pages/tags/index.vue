<script setup lang="ts">
import { AlertCircle, RotateCw } from 'lucide-vue-next'
import type { Tag } from '~/types'

const api = useBlogApi()
const { data: tags, pending, error, refresh } = await useAsyncData<Tag[]>(
  'all-tags',
  () => api.get<Tag[]>('/api/tags'),
  { default: () => [] },
)

useSeoMeta({ title: '标签' })
</script>

<template>
  <div class="mx-auto max-w-4xl px-4 py-12 sm:px-6 sm:py-16">
    <header class="border-b border-[var(--border-hairline)] pb-6">
      <h1 class="heading-balance text-3xl font-bold tracking-[-0.02em] text-[var(--text-primary)] sm:text-4xl">
        标签
      </h1>
      <p class="mt-2 text-sm text-[var(--text-secondary)]">按技术关键词筛选相关文章</p>
    </header>

    <div v-if="pending" class="mt-8 flex flex-wrap gap-3" aria-label="标签加载中">
      <div v-for="i in 6" :key="i" class="h-10 w-24 rounded-lg bg-[var(--bg-raised)]" />
    </div>

    <div
      v-else-if="error"
      class="blog-surface mt-8 flex flex-wrap items-center justify-between gap-4 p-6 text-sm"
      role="alert"
    >
      <span class="inline-flex items-center gap-2 text-[var(--semantic-neg)]">
        <AlertCircle :size="18" :stroke-width="1.5" />
        标签列表加载失败，请重试
      </span>
      <button type="button" class="blog-btn-secondary h-9 px-3 text-xs" @click="refresh()">
        <RotateCw :size="14" :stroke-width="1.5" />
        重试
      </button>
    </div>

    <div v-else-if="tags && tags.length" class="mt-8 flex flex-wrap gap-3">
      <NuxtLink
        v-for="tag in tags"
        :key="tag.id"
        :to="`/tags/${tag.slug}`"
        class="blog-surface blog-focus inline-flex h-10 items-center gap-2.5 px-4 text-sm text-[var(--text-primary)] transition-colors duration-150 ease-editorial hover:border-[var(--border-strong)] hover:bg-[var(--bg-raised)] hover:text-[var(--accent)]"
      >
        <span>{{ tag.name }}</span>
        <span class="num font-mono text-xs text-[var(--text-muted)]">{{ tag.articleCount ?? 0 }}</span>
      </NuxtLink>
    </div>

    <div v-else class="blog-surface mt-8 p-10 text-center text-sm text-[var(--text-muted)]">
      暂时还没有标签
    </div>
  </div>
</template>
