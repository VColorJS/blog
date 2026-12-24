<script setup lang="ts">
const props = defineProps<{ site: Record<string, string> }>()
const route = useRoute()
const open = ref(false)

const links = [
  { to: '/', label: '首页' },
  { to: '/categories', label: '分类' },
  { to: '/tags', label: '标签' },
  { to: '/about', label: '关于' },
]

function isActive(to: string): boolean {
  if (to === '/') return route.path === '/'
  return route.path === to || route.path.startsWith(to + '/')
}

watch(() => route.fullPath, () => {
  open.value = false
})

const siteTitle = computed(() => props.site.site_title || '我的技术博客')
</script>

<template>
  <header class="sticky top-0 z-40 border-b border-slate-200/70 bg-[#f5f8ff]/80 backdrop-blur-xl dark:border-white/[0.06] dark:bg-[#04070f]/70">
    <div class="mx-auto flex h-16 max-w-5xl items-center justify-between gap-2 px-4 sm:px-6">
      <NuxtLink to="/" class="flex shrink-0 items-center gap-2.5">
        <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-cyan-400 to-blue-600 font-mono text-[11px] font-bold text-slate-950 shadow-[0_0_22px_-4px_rgba(34,211,238,0.85)]">
          &gt;_
        </span>
        <span class="max-w-[42vw] truncate text-[15px] font-semibold tracking-tight text-slate-900 sm:max-w-none dark:text-slate-100">
          {{ siteTitle }}
        </span>
      </NuxtLink>

      <nav class="hidden items-center gap-0.5 md:flex">
        <NuxtLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="relative rounded-md px-3 py-2 text-[13px] tracking-wide transition-colors"
          :class="isActive(link.to)
            ? 'text-cyan-700 dark:text-cyan-300'
            : 'text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'"
        >
          <span
            v-if="isActive(link.to)"
            class="absolute left-1/2 top-0 h-px w-6 -translate-x-1/2 bg-gradient-to-r from-transparent via-cyan-400 to-transparent"
          />
          {{ link.label }}
        </NuxtLink>
      </nav>

      <div class="flex items-center gap-1">
        <SearchCommand />
        <ThemeToggle />
        <button
          type="button"
          class="inline-flex h-9 w-9 items-center justify-center rounded-lg text-slate-600 transition hover:bg-slate-100 md:hidden dark:text-slate-300 dark:hover:bg-white/5"
          aria-label="切换导航菜单"
          @click="open = !open"
        >
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" class="h-5 w-5">
            <path v-if="!open" stroke-linecap="round" d="M4 7h16M4 12h16M4 17h16" />
            <path v-else stroke-linecap="round" d="M6 6l12 12M18 6 6 18" />
          </svg>
        </button>
      </div>
    </div>

    <div v-if="open" class="border-t border-slate-200/70 bg-white/90 backdrop-blur md:hidden dark:border-white/[0.06] dark:bg-[#04070f]/90">
      <nav class="mx-auto flex max-w-5xl flex-col gap-1 px-4 py-3 sm:px-6">
        <NuxtLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="rounded-md px-3 py-2 text-sm transition"
          :class="isActive(link.to)
            ? 'bg-cyan-50 font-medium text-cyan-700 dark:bg-cyan-500/10 dark:text-cyan-300'
            : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-white/5'"
        >
          {{ link.label }}
        </NuxtLink>
      </nav>
    </div>
  </header>
</template>
