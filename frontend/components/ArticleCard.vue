<script setup lang="ts">
import { Eye } from 'lucide-vue-next'
import type { Article } from '~/types'

defineProps<{ article: Article }>()
</script>

<template>
  <article class="group py-6 first:pt-2">
    <div class="grid gap-3 sm:grid-cols-[108px_minmax(0,1fr)] sm:gap-6">
      <div class="flex items-center justify-between gap-2 sm:flex-col sm:items-start sm:justify-start sm:pt-1">
        <time
          :datetime="article.publishAt || article.createdAt"
          class="num font-mono text-xs text-[var(--text-muted)]"
        >
          {{ formatDate(article.publishAt || article.createdAt) }}
        </time>
        <span class="num inline-flex items-center gap-1 font-mono text-xs text-[var(--text-muted)] sm:mt-1.5">
          <Eye :size="14" :stroke-width="1.5" aria-hidden="true" />
          <span>{{ article.viewCount ?? 0 }}</span>
        </span>
      </div>

      <div class="min-w-0">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-start">
          <div class="min-w-0 flex-1">
            <h2 class="heading-balance text-[18px] font-semibold leading-snug text-[var(--text-primary)]">
              <NuxtLink
                :to="`/posts/${article.slug}`"
                class="blog-focus rounded-sm transition-colors duration-150 ease-editorial hover:text-[var(--accent)]"
              >
                {{ article.title }}
              </NuxtLink>
            </h2>

            <p v-if="article.excerpt" class="mt-2 line-clamp-2 text-sm leading-[1.7] text-[var(--text-secondary)]">
              {{ article.excerpt }}
            </p>

            <div
              v-if="(article.categories && article.categories.length) || (article.tags && article.tags.length)"
              class="mt-3 flex flex-wrap items-center gap-2"
            >
              <NuxtLink
                v-for="category in article.categories"
                :key="`cat-${category.id}`"
                :to="`/categories/${category.slug}`"
                class="blog-tag blog-tag-accent"
              >
                {{ category.name }}
              </NuxtLink>
              <NuxtLink
                v-for="tag in article.tags"
                :key="`tag-${tag.id}`"
                :to="`/tags/${tag.slug}`"
                class="blog-tag"
              >
                {{ tag.name }}
              </NuxtLink>
            </div>
          </div>

          <NuxtLink
            v-if="article.coverImage"
            :to="`/posts/${article.slug}`"
            class="blog-focus shrink-0 overflow-hidden rounded-lg border border-[var(--border-hairline)] sm:w-40"
            tabindex="-1"
            aria-hidden="true"
          >
            <img
              :src="article.coverImage"
              :alt="article.title"
              loading="lazy"
              class="aspect-[16/10] w-full object-cover"
            >
          </NuxtLink>
        </div>
      </div>
    </div>
  </article>
</template>
