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
  <nav v-if="totalPages > 1" class="mt-10 flex items-center justify-center gap-1.5" aria-label="分页">
    <button
      type="button"
      class="btn btn-secondary px-3 py-1.5 disabled:opacity-40"
      :disabled="page <= 1"
      @click="emit('change', page - 1)"
    >
      上一页
    </button>
    <template v-for="(p, i) in pages" :key="`${p}-${i}`">
      <span v-if="p === '…'" class="px-1.5 text-slate-400">…</span>
      <button
        v-else
        type="button"
        class="h-9 w-9 rounded-lg text-sm transition"
        :class="p === page ? 'bg-blue-600 font-medium text-white' : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'"
        @click="emit('change', p as number)"
      >
        {{ p }}
      </button>
    </template>
    <button
      type="button"
      class="btn btn-secondary px-3 py-1.5 disabled:opacity-40"
      :disabled="page >= totalPages"
      @click="emit('change', page + 1)"
    >
      下一页
    </button>
  </nav>
</template>
