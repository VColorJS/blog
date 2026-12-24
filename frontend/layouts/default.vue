<script setup lang="ts">
const { data: site } = await useSiteInfo()
const siteData = computed(() => site.value || {})

useHead({
  titleTemplate: (titleChunk) =>
    titleChunk ? `${titleChunk} · ${siteData.value.site_title || '我的技术博客'}` : (siteData.value.site_title || '我的技术博客'),
})
</script>

<template>
  <div class="tech-shell relative flex min-h-screen flex-col overflow-x-hidden text-slate-800 dark:text-slate-200">
    <!-- decorative grid + glow backdrop -->
    <div class="pointer-events-none absolute inset-x-0 top-0 h-[620px]" aria-hidden="true">
      <div class="tech-grid absolute inset-0" />
      <div class="absolute left-1/2 top-[-240px] h-[520px] w-[820px] -translate-x-1/2 rounded-full bg-cyan-400/10 blur-3xl dark:bg-cyan-500/10" />
    </div>

    <SiteHeader :site="siteData" />

    <main class="relative z-10 flex-1">
      <slot />
    </main>

    <div class="h-14" aria-hidden="true" />
  </div>
</template>
