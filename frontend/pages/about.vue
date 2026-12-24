<script setup lang="ts">
const { data: site } = await useSiteInfo()
const about = computed(() => (site.value || {}).site_about || (site.value || {}).site_description || '')

useSeoMeta({ title: '关于' })
</script>

<template>
  <div class="mx-auto max-w-3xl px-4 py-10 sm:px-6 sm:py-14">
    <h1 class="text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100">关于</h1>
    <p class="mt-6 whitespace-pre-wrap text-lg leading-8 text-slate-700 dark:text-slate-300">{{ about }}</p>

    <div class="mt-8 flex flex-wrap gap-3">
      <a
        v-if="(site || {}).social_github"
        :href="(site || {}).social_github"
        target="_blank"
        rel="noopener noreferrer"
        class="btn btn-secondary"
      >
        GitHub
      </a>
      <a
        v-if="(site || {}).social_email"
        :href="`mailto:${(site || {}).social_email}`"
        class="btn btn-secondary"
      >
        邮箱联系
      </a>
    </div>
  </div>
</template>
