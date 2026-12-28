<script setup lang="ts">
import { ArrowLeft } from 'lucide-vue-next'
import type { NuxtError } from '#app'

const props = defineProps<{ error: NuxtError }>()

function goHome() {
  clearError({ redirect: '/' })
}
</script>

<template>
  <div class="blog-shell flex min-h-screen items-center justify-center px-4">
    <div class="w-full max-w-md border-l-2 border-[var(--accent)] pl-6">
      <p class="num font-mono text-5xl font-bold text-[var(--accent)]">
        {{ props.error.statusCode || 500 }}
      </p>
      <h1 class="heading-balance mt-4 text-2xl font-bold text-[var(--text-primary)]">
        {{ props.error.statusCode === 404 ? '页面不存在' : '页面暂时无法访问' }}
      </h1>
      <p class="mt-2 text-sm leading-[1.7] text-[var(--text-secondary)]">
        {{ props.error.statusMessage || '发生了一些意外，请稍后再试。' }}
      </p>
      <button type="button" class="blog-btn-primary mt-6" @click="goHome">
        <ArrowLeft :size="16" :stroke-width="1.5" aria-hidden="true" />
        <span>返回首页</span>
      </button>
    </div>
  </div>
</template>
