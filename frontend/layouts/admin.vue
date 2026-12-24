<script setup lang="ts">
const route = useRoute()
const { user, logout } = useAuth()
const open = ref(false)

const nav = [
  { to: '/admin', label: '仪表盘', exact: true },
  { to: '/admin/posts', label: '文章管理' },
  { to: '/admin/taxonomy', label: '标签 / 分类' },
  { to: '/admin/comments', label: '评论审核' },
  { to: '/admin/import', label: 'Markdown 导入' },
  { to: '/admin/settings', label: '站点设置' },
]

function isActive(item: { to: string; exact?: boolean }): boolean {
  if (item.exact) return route.path === item.to
  return route.path === item.to || route.path.startsWith(item.to + '/')
}

async function handleLogout() {
  await logout()
  await navigateTo('/admin/login')
}

watch(() => route.fullPath, () => {
  open.value = false
})
</script>

<template>
  <div class="min-h-screen bg-slate-50 text-slate-800 dark:bg-slate-950 dark:text-slate-200">
    <div class="flex">
      <!-- Overlay for mobile sidebar -->
      <div v-if="open" class="fixed inset-0 z-30 bg-slate-900/40 md:hidden" @click="open = false" />

      <aside
        class="fixed inset-y-0 left-0 z-40 flex w-60 flex-col border-r border-slate-200 bg-white transition-transform dark:border-slate-800 dark:bg-slate-900 md:sticky md:top-0 md:h-screen md:translate-x-0"
        :class="open ? 'translate-x-0' : '-translate-x-full'"
      >
        <div class="flex h-16 items-center gap-2 border-b border-slate-200 px-5 dark:border-slate-800">
          <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-600 text-sm font-bold text-white">B</span>
          <span class="font-semibold">博客后台</span>
        </div>

        <nav class="flex-1 space-y-1 overflow-y-auto p-3">
          <NuxtLink
            v-for="item in nav"
            :key="item.to"
            :to="item.to"
            class="block rounded-lg px-3 py-2 text-sm transition"
            :class="isActive(item)
              ? 'bg-blue-50 font-medium text-blue-700 dark:bg-blue-500/10 dark:text-blue-300'
              : 'text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800'"
          >
            {{ item.label }}
          </NuxtLink>
        </nav>

        <div class="border-t border-slate-200 p-3 dark:border-slate-800">
          <p class="truncate px-3 text-xs text-slate-500">{{ user?.email }}</p>
          <div class="mt-2 flex items-center gap-1">
            <NuxtLink to="/" target="_blank" class="btn btn-ghost flex-1 px-2 py-1.5 text-xs">查看站点 ↗</NuxtLink>
            <button type="button" class="btn btn-ghost px-2 py-1.5 text-xs" @click="handleLogout">退出</button>
          </div>
        </div>
      </aside>

      <div class="min-w-0 flex-1">
        <header class="sticky top-0 z-20 flex h-14 items-center justify-between border-b border-slate-200 bg-white px-4 dark:border-slate-800 dark:bg-slate-900 md:hidden">
          <button
            type="button"
            class="rounded-lg px-2 py-1 text-xl leading-none text-slate-600 hover:bg-slate-100 dark:text-slate-300 dark:hover:bg-slate-800"
            aria-label="打开后台菜单"
            @click="open = !open"
          >
            ☰
          </button>
          <span class="text-sm font-medium">博客后台</span>
          <ThemeToggle />
        </header>

        <main class="mx-auto w-full max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
          <slot />
        </main>
      </div>
    </div>
  </div>
</template>
