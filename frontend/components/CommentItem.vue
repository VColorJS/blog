<script setup lang="ts">
import type { CommentNode } from '~/types'

const props = withDefaults(defineProps<{ comment: CommentNode; depth?: number }>(), { depth: 0 })
const emit = defineEmits<{ (e: 'reply', comment: CommentNode): void }>()

const initial = computed(() => (props.comment.authorName || '?').slice(0, 1).toUpperCase())
</script>

<template>
  <div class="rounded-xl border border-slate-200 bg-white p-4 dark:border-slate-800 dark:bg-slate-900">
    <div class="flex items-center gap-2">
      <span class="flex h-7 w-7 items-center justify-center rounded-full bg-blue-100 text-xs font-semibold text-blue-700 dark:bg-blue-500/20 dark:text-blue-300">
        {{ initial }}
      </span>
      <span class="text-sm font-medium text-slate-800 dark:text-slate-200">{{ comment.authorName }}</span>
      <span class="text-xs text-slate-400 dark:text-slate-500">{{ formatDateTime(comment.createdAt) }}</span>
    </div>

    <p class="mt-2 whitespace-pre-wrap break-words text-sm leading-relaxed text-slate-700 dark:text-slate-300">{{ comment.content }}</p>

    <button type="button" class="mt-2 text-xs text-blue-600 hover:underline dark:text-blue-400" @click="emit('reply', comment)">
      回复
    </button>

    <div
      v-if="comment.children && comment.children.length"
      class="mt-3 space-y-3 border-l-2 border-slate-100 pl-3 sm:pl-4 dark:border-slate-800"
    >
      <CommentItem
        v-for="child in comment.children"
        :key="child.id"
        :comment="child"
        :depth="depth + 1"
        @reply="(c: CommentNode) => emit('reply', c)"
      />
    </div>
  </div>
</template>
