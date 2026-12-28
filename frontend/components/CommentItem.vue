<script setup lang="ts">
import { CornerDownRight } from 'lucide-vue-next'
import type { CommentNode } from '~/types'

const props = withDefaults(defineProps<{ comment: CommentNode; depth?: number }>(), { depth: 0 })
const emit = defineEmits<{ (e: 'reply', comment: CommentNode): void }>()

const initial = computed(() => (props.comment.authorName || '?').slice(0, 1).toUpperCase())
</script>

<template>
  <div class="blog-surface p-4 sm:p-5">
    <div class="flex items-center gap-3">
      <span
        class="flex h-7 w-7 shrink-0 items-center justify-center rounded-md border border-[var(--border-hairline)] bg-[var(--bg-raised)] font-mono text-xs font-medium text-[var(--text-secondary)]"
        aria-hidden="true"
      >
        {{ initial }}
      </span>
      <span class="text-sm font-medium text-[var(--text-primary)]">{{ comment.authorName }}</span>
      <time
        :datetime="comment.createdAt"
        class="num ml-auto font-mono text-xs text-[var(--text-muted)]"
      >
        {{ formatDateTime(comment.createdAt) }}
      </time>
    </div>

    <p class="mt-3 whitespace-pre-wrap break-words text-sm leading-[1.7] text-[var(--text-secondary)]">
      {{ comment.content }}
    </p>

    <button
      type="button"
      class="blog-focus mt-3 inline-flex items-center gap-1.5 rounded px-1.5 py-0.5 text-xs text-[var(--text-muted)] transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
      @click="emit('reply', comment)"
    >
      <CornerDownRight :size="14" :stroke-width="1.5" />
      <span>回复</span>
    </button>

    <div
      v-if="comment.children && comment.children.length"
      class="mt-4 space-y-3 border-l-2 border-[var(--border-strong)] pl-4"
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
