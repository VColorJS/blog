<script setup lang="ts">
const { data: site } = await useSiteInfo()
const siteData = computed(() => site.value || {})

useHead({
  titleTemplate: (titleChunk) =>
    titleChunk
      ? `${titleChunk} · ${siteData.value.site_title || '我的技术博客'}`
      : (siteData.value.site_title || '我的技术博客'),
})
</script>

<template>
  <div class="blog-shell flex min-h-screen flex-col overflow-x-clip">
    <SiteHeader :site="siteData" />

    <main class="flex-1">
      <slot />
    </main>

    <div class="h-16" aria-hidden="true" />
  </div>
</template>
