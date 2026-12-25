<script setup lang="ts">
import { Menu, X } from 'lucide-vue-next'

const props = defineProps<{ site: Record<string, string> }>()
const route = useRoute()
const open = ref(false)

const links = [
  { to: '/', label: '首页' },
  { to: '/categories', label: '分类' },
  { to: '/tags', label: '标签' },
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
  <header class="sticky top-0 z-40 border-b border-[var(--border-hairline)] bg-[var(--bg-page)]/90 backdrop-blur-md">
    <div class="mx-auto flex h-16 max-w-4xl items-center justify-between gap-4 px-4 sm:px-6">
      <NuxtLink to="/" class="blog-focus flex shrink-0 items-center gap-2.5 rounded-md py-1">
        <span
          class="flex h-7 w-7 items-center justify-center rounded-[6px] border border-[var(--border-strong)] bg-[var(--bg-surface)]"
          aria-hidden="true"
        >
          <svg viewBox="0 0 24 24" fill="none" class="h-4 w-4">
            <rect x="3" y="4" width="2.5" height="16" rx="1.25" fill="var(--accent)" />
            <path d="M9.5 5.5H12l3.2 9.6 3.2-9.6h2.5L16.4 18.5h-2.4L9.5 5.5Z" fill="var(--text-primary)" />
          </svg>
        </span>
        <span class="max-w-[44vw] truncate text-[15px] font-semibold text-[var(--text-primary)] sm:max-w-none">
          {{ siteTitle }}
        </span>
      </NuxtLink>

      <nav class="hidden items-center gap-1 md:flex" aria-label="主导航">
        <NuxtLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="blog-focus inline-flex h-9 items-center gap-2 rounded-lg px-3 text-sm transition-colors duration-150 ease-editorial"
          :class="isActive(link.to)
            ? 'font-medium text-[var(--text-primary)]'
            : 'text-[var(--text-secondary)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]'"
          :aria-current="isActive(link.to) ? 'page' : undefined"
        >
          <span
            v-if="isActive(link.to)"
            class="h-3.5 w-[2px] rounded-full bg-[var(--accent)]"
            aria-hidden="true"
          />
          {{ link.label }}
        </NuxtLink>
      </nav>

      <div class="flex items-center gap-2">
        <SearchCommand />
        <ThemeToggle />
        <button
          type="button"
          class="blog-focus inline-flex h-9 w-9 items-center justify-center rounded-lg border border-[var(--border-hairline)] bg-[var(--bg-surface)] text-[var(--text-secondary)] transition-colors duration-150 ease-editorial hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)] md:hidden"
          aria-label="切换导航菜单"
          aria-controls="mobile-site-nav"
          :aria-expanded="open"
          @click="open = !open"
        >
          <X v-if="open" :size="18" :stroke-width="1.5" />
          <Menu v-else :size="18" :stroke-width="1.5" />
        </button>
      </div>
    </div>

    <div
      v-if="open"
      id="mobile-site-nav"
      class="border-t border-[var(--border-hairline)] bg-[var(--bg-page)] md:hidden"
    >
      <nav class="mx-auto flex max-w-4xl flex-col gap-1 px-4 py-3 sm:px-6" aria-label="移动端导航">
        <NuxtLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="blog-focus flex h-10 items-center rounded-lg px-3 text-sm transition-colors duration-150 ease-editorial"
          :class="isActive(link.to)
            ? 'border-l-2 border-[var(--accent)] bg-[var(--bg-raised)] font-medium text-[var(--text-primary)]'
            : 'text-[var(--text-secondary)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]'"
          :aria-current="isActive(link.to) ? 'page' : undefined"
        >
          {{ link.label }}
        </NuxtLink>
      </nav>
    </div>
  </header>
</template>
