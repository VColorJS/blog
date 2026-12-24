<script setup lang="ts">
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
  <nav v-if="totalPages > 1" class="mt-12 flex items-center justify-center gap-1.5" aria-label="分页">
    <button
      type="button"
      class="tech-mono inline-flex h-9 items-center rounded-lg border border-slate-300/80 bg-white/60 px-3 text-[11px] text-slate-600 transition hover:border-cyan-400/60 hover:text-cyan-700 disabled:opacity-30 dark:border-white/10 dark:bg-white/[0.03] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300"
      :disabled="page <= 1"
      @click="emit('change', page - 1)"
    >
      ← 上一页
    </button>
    <template v-for="(p, i) in pages" :key="`${p}-${i}`">
      <span v-if="p === '…'" class="px-1.5 font-mono text-slate-400">…</span>
      <button
        v-else
        type="button"
        class="tech-mono h-9 w-9 rounded-lg text-xs transition"
        :class="p === page
          ? 'bg-gradient-to-br from-cyan-400 to-blue-500 font-bold text-slate-950 shadow-[0_0_18px_-4px_rgba(34,211,238,0.8)]'
          : 'border border-slate-300/80 bg-white/60 text-slate-500 hover:border-cyan-400/60 hover:text-cyan-700 dark:border-white/10 dark:bg-white/[0.03] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300'"
        @click="emit('change', p as number)"
      >
        {{ p }}
      </button>
    </template>
    <button
      type="button"
      class="tech-mono inline-flex h-9 items-center rounded-lg border border-slate-300/80 bg-white/60 px-3 text-[11px] text-slate-600 transition hover:border-cyan-400/60 hover:text-cyan-700 disabled:opacity-30 dark:border-white/10 dark:bg-white/[0.03] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300"
      :disabled="page >= totalPages"
      @click="emit('change', page + 1)"
    >
      下一页 →
    </button>
  </nav>
</template>
