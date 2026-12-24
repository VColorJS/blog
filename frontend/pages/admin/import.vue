<script setup lang="ts">
import type { ApiResponse, Article } from '~/types'

definePageMeta({ layout: 'admin' })

interface PendingFile {
  id: number
  name: string
  size: number
  content: string
}

interface ImportResult {
  name: string
  ok: boolean
  message: string
  id?: number
}

const files = ref<PendingFile[]>([])
const importing = ref(false)
const results = ref<ImportResult[]>([])
let seq = 0

const sample = `---
title: 我的第一篇文章
slug: my-first-post
excerpt: 一句话摘要（可选）
date: 2026-12-24T10:00:00+08:00
tags: [Java, Spring Boot]
categories: [后端]
draft: false
---

# 正文标题

这里用 Markdown 写正文……`

async function onFilesSelected(event: Event) {
  const input = event.target as HTMLInputElement
  const selected = Array.from(input.files || [])
  for (const file of selected) {
    if (!/\.(md|markdown)$/i.test(file.name)) {
      results.value.push({ name: file.name, ok: false, message: '仅支持 .md / .markdown 文件' })
      continue
    }
    const content = await file.text()
    files.value.push({ id: ++seq, name: file.name, size: file.size, content })
  }
  input.value = ''
}

function removeFile(id: number) {
  files.value = files.value.filter(f => f.id !== id)
}

async function importAll() {
  if (!files.value.length || importing.value) return
  importing.value = true
  results.value = []
  for (const file of files.value) {
    try {
      const res = await $fetch<ApiResponse<Article>>('/api/admin/articles/import', {
        method: 'POST',
        body: { filename: file.name, content: file.content },
      })
      results.value.push({ name: file.name, ok: true, message: `已导入：${res.data.title}`, id: res.data.id })
    } catch (e: any) {
      results.value.push({ name: file.name, ok: false, message: e?.data?.message || '导入失败' })
    }
  }
  files.value = []
  importing.value = false
}

function formatSize(size: number): string {
  if (size < 1024) return `${size} B`
  return `${(size / 1024).toFixed(1)} KB`
}

useSeoMeta({ title: 'Markdown 导入 · 博客后台' })
</script>

<template>
  <div class="max-w-4xl">
    <h1 class="text-2xl font-bold tracking-tight">Markdown 导入</h1>
    <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">
      上传本地 <code class="rounded bg-slate-100 px-1 py-0.5 text-xs dark:bg-slate-800">.md</code> 文件，自动解析 YAML frontmatter 并创建文章。
    </p>

    <div class="card mt-5 p-5">
      <h2 class="font-semibold">支持的 frontmatter 字段</h2>
      <pre class="mt-3 overflow-x-auto rounded-xl bg-slate-950 p-4 text-xs leading-relaxed text-slate-100">{{ sample }}</pre>
      <ul class="mt-3 space-y-1 text-sm text-slate-600 dark:text-slate-400">
        <li>· <code class="rounded bg-slate-100 px-1 dark:bg-slate-800">title</code> 缺省时使用文件名；<code class="rounded bg-slate-100 px-1 dark:bg-slate-800">tags</code>/<code class="rounded bg-slate-100 px-1 dark:bg-slate-800">categories</code> 支持数组或逗号分隔。</li>
        <li>· <code class="rounded bg-slate-100 px-1 dark:bg-slate-800">date</code> 在未来则自动设为定时发布；<code class="rounded bg-slate-100 px-1 dark:bg-slate-800">draft: true</code> 存为草稿。</li>
        <li>· 缺失或非法 frontmatter 不会中断导入，整篇内容会当作正文且用文件名作标题。</li>
      </ul>
    </div>

    <div class="card mt-5 p-5">
      <label class="label" for="import-files">选择 .md 文件（可多选）</label>
      <input
        id="import-files"
        type="file"
        accept=".md,.markdown,text/markdown"
        multiple
        class="block w-full text-sm text-slate-500 file:mr-3 file:rounded-lg file:border-0 file:bg-slate-100 file:px-4 file:py-2 file:text-sm file:font-medium file:text-slate-700 dark:file:bg-slate-800 dark:file:text-slate-200"
        @change="onFilesSelected"
      >

      <div v-if="files.length" class="mt-4 space-y-2">
        <div v-for="file in files" :key="file.id" class="flex items-center gap-2 rounded-lg bg-slate-50 px-3 py-2 text-sm dark:bg-slate-800/60">
          <span class="truncate font-medium">{{ file.name }}</span>
          <span class="text-xs text-slate-400">{{ formatSize(file.size) }}</span>
          <button type="button" class="ml-auto text-xs text-red-500 hover:underline" @click="removeFile(file.id)">移除</button>
        </div>
      </div>

      <button type="button" class="btn btn-primary mt-4" :disabled="!files.length || importing" @click="importAll">
        {{ importing ? '导入中…' : `开始导入（${files.length} 个文件）` }}
      </button>
    </div>

    <div v-if="results.length" class="card mt-5 p-5">
      <h2 class="font-semibold">导入结果</h2>
      <ul class="mt-3 space-y-2 text-sm">
        <li v-for="(result, index) in results" :key="index" class="flex flex-wrap items-center gap-2">
          <span class="badge" :class="result.ok ? 'bg-green-50 text-green-700 dark:bg-green-500/10 dark:text-green-400' : 'bg-red-50 text-red-600 dark:bg-red-500/10 dark:text-red-400'">
            {{ result.ok ? '成功' : '失败' }}
          </span>
          <span class="text-slate-600 dark:text-slate-300">{{ result.name }}</span>
          <span class="text-slate-400">· {{ result.message }}</span>
          <NuxtLink v-if="result.ok && result.id" :to="`/admin/posts/${result.id}/edit`" class="text-blue-600 hover:underline dark:text-blue-400">
            去编辑 →
          </NuxtLink>
        </li>
      </ul>
    </div>
  </div>
</template>
