<script setup lang="ts">
import type { NuxtError } from '#app'

const props = defineProps<{ error: NuxtError }>()

function goHome() {
  clearError({ redirect: '/' })
}
</script>

<template>
  <div class="flex min-h-screen items-center justify-center bg-white px-4 text-slate-800 dark:bg-slate-950 dark:text-slate-200">
    <div class="text-center">
      <p class="text-6xl font-bold text-blue-600 dark:text-blue-400">{{ props.error.statusCode || 500 }}</p>
      <h1 class="mt-4 text-2xl font-semibold">
        {{ props.error.statusCode === 404 ? '页面不存在' : '出错了' }}
      </h1>
      <p class="mt-2 text-slate-500 dark:text-slate-400">
        {{ props.error.statusMessage || '发生了一些意外，请稍后再试。' }}
      </p>
      <button type="button" class="btn btn-primary mt-6" @click="goHome">返回首页</button>
    </div>
  </div>
</template>
