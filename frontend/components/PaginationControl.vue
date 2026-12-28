<script setup lang="ts">
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'

const props = defineProps<{ page: number; totalPages: number }>()
const emit = defineEmits<{ (e: 'change', page: number): void }>()

const pages = computed(() => {
  const total = props.totalPages
  if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1)
  const current = props.page
  const result: (number | string)[] = [1]
  if (current > 4) result.push('…')
  for (let i = Math.max(2, current - 1); i <= Math.min(total - 1, current + 1); i++) result.push(i)
  if (current < total - 3) result.push('…')
  result.push(total)
  return result
})
</script>

<template>
  <nav v-if="totalPages > 1" class="mt-10 flex items-center justify-center gap-2" aria-label="分页导航">
    <button
      type="button"
      class="blog-btn-secondary h-9 px-3 text-xs"
      :disabled="page <= 1"
      @click="emit('change', page - 1)"
    >
      <ChevronLeft :size="16" :stroke-width="1.5" />
      <span>上一页</span>
    </button>

    <template v-for="(p, i) in pages" :key="`${p}-${i}`">
      <span v-if="p === '…'" class="px-1.5 font-mono text-xs text-[var(--text-muted)]" aria-hidden="true">…</span>
      <button
        v-else
        type="button"
        class="blog-focus num inline-flex h-9 w-9 items-center justify-center rounded-lg border font-mono text-xs transition-colors duration-150 ease-editorial"
        :class="p === page
          ? 'border-[var(--accent)] bg-[var(--accent-soft)] font-semibold text-[var(--accent)]'
          : 'border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] hover:border-[var(--border-strong)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]'"
        :aria-current="p === page ? 'page' : undefined"
        @click="emit('change', p as number)"
      >
        {{ p }}
      </button>
    </template>

    <button
      type="button"
      class="blog-btn-secondary h-9 px-3 text-xs"
      :disabled="page >= totalPages"
      @click="emit('change', page + 1)"
    >
      <span>下一页</span>
      <ChevronRight :size="16" :stroke-width="1.5" />
    </button>
  </nav>
</template>
