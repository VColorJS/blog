<script setup lang="ts">
const { data: site } = await useSiteInfo()
const siteData = computed(() => site.value || {})

useHead({
  titleTemplate: (titleChunk) =>
    titleChunk ? `${titleChunk} · ${siteData.value.site_title || '我的技术博客'}` : (siteData.value.site_title || '我的技术博客'),
})
</script>

<template>
  <div class="flex min-h-screen flex-col bg-white text-slate-800 dark:bg-slate-950 dark:text-slate-200">
    <SiteHeader :site="siteData" />
    <main class="flex-1">
      <slot />
    </main>
    <SiteFooter :site="siteData" />
  </div>
</template>
