<script setup lang="ts">
const { data: site } = await useSiteInfo()
const about = computed(() => (site.value || {}).site_about || (site.value || {}).site_description || '')

useSeoMeta({ title: '关于' })
</script>

<template>
  <div class="mx-auto max-w-3xl px-4 py-12 sm:px-6 sm:py-16">
    <p class="tech-kicker">// about</p>
    <h1 class="mt-2 text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-100 sm:text-4xl">关于</h1>

    <div class="tech-card mt-6 p-6 sm:p-8">
      <p class="whitespace-pre-wrap text-lg leading-8 text-slate-700 dark:text-slate-300">{{ about }}</p>

      <div class="mt-6 flex flex-wrap gap-2">
        <a
          v-if="(site || {}).social_github"
          :href="(site || {}).social_github"
          target="_blank"
          rel="noopener noreferrer"
          class="tech-mono inline-flex h-10 items-center gap-2 rounded-lg border border-slate-300/80 bg-white/60 px-4 text-xs text-slate-600 transition hover:border-cyan-400/70 hover:text-cyan-700 dark:border-white/10 dark:bg-white/[0.04] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300"
        >
          GitHub ↗
        </a>
        <a
          v-if="(site || {}).social_email"
          :href="`mailto:${(site || {}).social_email}`"
          class="tech-mono inline-flex h-10 items-center gap-2 rounded-lg border border-slate-300/80 bg-white/60 px-4 text-xs text-slate-600 transition hover:border-cyan-400/70 hover:text-cyan-700 dark:border-white/10 dark:bg-white/[0.04] dark:text-slate-300 dark:hover:border-cyan-400/40 dark:hover:text-cyan-300"
        >
          邮箱联系
        </a>
      </div>
    </div>
  </div>
</template>
