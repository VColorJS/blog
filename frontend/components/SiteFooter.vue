<script setup lang="ts">
defineProps<{ site: Record<string, string> }>()
</script>

<template>
  <footer class="mt-16 border-t border-slate-200/80 dark:border-slate-800/80">
    <div class="mx-auto flex max-w-5xl flex-col gap-4 px-4 py-8 text-sm text-slate-500 sm:flex-row sm:items-center sm:justify-between sm:px-6 dark:text-slate-400">
      <div>
        <p>{{ site.site_footer || '用代码和文字记录成长' }}</p>
        <p class="mt-1 text-xs text-slate-400 dark:text-slate-500">
          © {{ new Date().getFullYear() }} {{ site.site_title || '我的技术博客' }} · Powered by Nuxt 3 + Spring Boot
        </p>
      </div>
      <div class="flex items-center gap-4">
        <a v-if="site.social_github" :href="site.social_github" target="_blank" rel="noopener noreferrer" class="hover:text-blue-600 dark:hover:text-blue-400">GitHub</a>
        <a v-if="site.social_email" :href="`mailto:${site.social_email}`" class="hover:text-blue-600 dark:hover:text-blue-400">邮箱</a>
        <NuxtLink to="/admin" class="hover:text-blue-600 dark:hover:text-blue-400">管理后台</NuxtLink>
      </div>
    </div>
  </footer>
</template>
