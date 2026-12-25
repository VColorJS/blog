<script setup lang="ts">
import type { ComponentPublicInstance } from 'vue'
import { ArrowUp, ChevronDown, List } from 'lucide-vue-next'
import type { Heading } from '~/utils/markdown'

const props = withDefaults(
  defineProps<{
    headings: Heading[]
    contentSelector?: string
  }>(),
  {
    contentSelector: '.article-prose',
  },
)

const HEADER_OFFSET = 88
const listId = 'article-toc-list'

const mobileOpen = ref(false)
const activeId = ref<string>(props.headings[0]?.id ?? '')
const progress = ref(0)
const scrollContainerRef = ref<HTMLElement | null>(null)
const linkRefs = new Map<string, HTMLAnchorElement>()

let observer: IntersectionObserver | null = null
const visibleIds = new Set<string>()
let clickLockUntil = 0
let clickLockTimer: ReturnType<typeof setTimeout> | null = null
let scrollEndCleanup: (() => void) | null = null
let rafId: number | null = null

function prefersReducedMotion(): boolean {
  if (typeof window === 'undefined' || !window.matchMedia) return false
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

function safeDecodeHash(raw: string): string {
  try {
    return decodeURIComponent(raw)
  } catch {
    return raw
  }
}

function setLinkRef(id: string, el: Element | ComponentPublicInstance | null): void {
  if (el instanceof HTMLAnchorElement) {
    linkRefs.set(id, el)
  } else {
    linkRefs.delete(id)
  }
}

function keepActiveLinkVisible(id: string): void {
  const container = scrollContainerRef.value
  const link = linkRefs.get(id)
  if (!container || !link) return

  const cRect = container.getBoundingClientRect()
  if (cRect.height === 0) return

  const lRect = link.getBoundingClientRect()
  const padding = 24
  if (lRect.top < cRect.top + padding) {
    container.scrollTop -= cRect.top + padding - lRect.top
  } else if (lRect.bottom > cRect.bottom - padding) {
    container.scrollTop += lRect.bottom - (cRect.bottom - padding)
  }
}

function resolveActiveHeading(): string {
  if (props.headings.length === 0) return ''

  for (const heading of props.headings) {
    if (visibleIds.has(heading.id)) {
      return heading.id
    }
  }

  let candidate = ''
  for (const heading of props.headings) {
    const el = document.getElementById(heading.id)
    if (!el) continue
    if (el.getBoundingClientRect().top <= HEADER_OFFSET + 24) {
      candidate = heading.id
    } else {
      break
    }
  }

  if (candidate) return candidate

  const nearBottom = window.innerHeight + window.scrollY >= document.documentElement.scrollHeight - 24
  if (nearBottom) {
    const last = props.headings[props.headings.length - 1]
    if (last) {
      const lastEl = document.getElementById(last.id)
      if (lastEl && lastEl.getBoundingClientRect().top < window.innerHeight) {
        return last.id
      }
    }
  }

  return props.headings[0]?.id ?? ''
}

function updateProgress(): void {
  const proseEl = document.querySelector<HTMLElement>(props.contentSelector)
  if (!proseEl) {
    progress.value = 0
    return
  }

  const rect = proseEl.getBoundingClientRect()
  const viewportReadingHeight = Math.max(1, window.innerHeight - HEADER_OFFSET)
  const scrollableDistance = Math.max(1, proseEl.offsetHeight - viewportReadingHeight)
  const scrolled = HEADER_OFFSET - rect.top
  const ratio = Math.min(1, Math.max(0, scrolled / scrollableDistance))
  progress.value = Math.round(ratio * 100)
}

function onScrollOrResize(): void {
  if (rafId !== null) return
  rafId = window.requestAnimationFrame(() => {
    rafId = null
    updateProgress()
    if (performance.now() >= clickLockUntil && visibleIds.size === 0) {
      const nextId = resolveActiveHeading()
      if (nextId && nextId !== activeId.value) {
        activeId.value = nextId
      }
    }
  })
}

function teardownObserver(): void {
  if (observer) {
    observer.disconnect()
    observer = null
  }
  visibleIds.clear()
}

function setupObserver(): void {
  teardownObserver()
  if (typeof window === 'undefined' || props.headings.length === 0) return

  const elements: HTMLElement[] = []
  for (const heading of props.headings) {
    const el = document.getElementById(heading.id)
    if (el) elements.push(el)
  }
  if (elements.length === 0) return

  if (typeof IntersectionObserver !== 'undefined') {
    observer = new IntersectionObserver(
      (entries: IntersectionObserverEntry[]) => {
        for (const entry of entries) {
          const id = entry.target.id
          if (!id) continue
          if (entry.isIntersecting) {
            visibleIds.add(id)
          } else {
            visibleIds.delete(id)
          }
        }
        if (performance.now() < clickLockUntil) return
        const nextId = resolveActiveHeading()
        if (nextId) {
          activeId.value = nextId
        }
      },
      {
        rootMargin: `-${HEADER_OFFSET}px 0px -65% 0px`,
        threshold: [0, 1],
      },
    )

    for (const el of elements) {
      observer.observe(el)
    }
  }

  const hash = window.location.hash.slice(1)
  const decodedHash = hash ? safeDecodeHash(hash) : ''
  if (decodedHash && props.headings.some((h) => h.id === decodedHash)) {
    activeId.value = decodedHash
  } else {
    const resolved = resolveActiveHeading()
    if (resolved) activeId.value = resolved
  }

  updateProgress()
}

function clearScrollLock(): void {
  clickLockUntil = 0
  if (clickLockTimer !== null) {
    clearTimeout(clickLockTimer)
    clickLockTimer = null
  }
  if (scrollEndCleanup) {
    scrollEndCleanup()
    scrollEndCleanup = null
  }
}

function lockObserverBriefly(durationMs: number): void {
  clearScrollLock()
  clickLockUntil = performance.now() + durationMs

  const onScrollEnd = (): void => {
    clearScrollLock()
    updateProgress()
  }
  window.addEventListener('scrollend', onScrollEnd, { once: true })
  scrollEndCleanup = () => window.removeEventListener('scrollend', onScrollEnd)

  clickLockTimer = setTimeout(() => {
    clearScrollLock()
    updateProgress()
  }, durationMs)
}

function handleSelect(id: string): void {
  activeId.value = id
  mobileOpen.value = false

  const reduced = prefersReducedMotion()
  lockObserverBriefly(reduced ? 120 : 1000)

  const target = document.getElementById(id)
  if (target) {
    target.scrollIntoView({
      behavior: reduced ? 'auto' : 'smooth',
      block: 'start',
    })
  }

  const nextHash = `#${encodeURIComponent(id)}`
  if (window.location.hash !== nextHash && window.location.hash !== `#${id}`) {
    window.history.replaceState(window.history.state, '', nextHash)
  }
}

function scrollToTop(): void {
  const reduced = prefersReducedMotion()
  lockObserverBriefly(reduced ? 120 : 1000)
  activeId.value = props.headings[0]?.id ?? ''
  window.scrollTo({
    top: 0,
    behavior: reduced ? 'auto' : 'smooth',
  })
  if (window.location.hash) {
    window.history.replaceState(
      window.history.state,
      '',
      `${window.location.pathname}${window.location.search}`,
    )
  }
}

watch(activeId, (id) => {
  if (id) keepActiveLinkVisible(id)
})

watch(
  () => props.headings,
  async (next) => {
    mobileOpen.value = false
    activeId.value = next[0]?.id ?? ''
    if (import.meta.client) {
      await nextTick()
      setupObserver()
    }
  },
)

onMounted(() => {
  setupObserver()
  window.addEventListener('scroll', onScrollOrResize, { passive: true })
  window.addEventListener('resize', onScrollOrResize, { passive: true })
})

onBeforeUnmount(() => {
  teardownObserver()
  clearScrollLock()
  window.removeEventListener('scroll', onScrollOrResize)
  window.removeEventListener('resize', onScrollOrResize)
  if (rafId !== null) {
    window.cancelAnimationFrame(rafId)
    rafId = null
  }
  linkRefs.clear()
})
</script>

<template>
  <nav
    aria-label="文章目录"
    class="rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-surface)] shadow-[var(--shadow-subtle)] lg:flex lg:max-h-[calc(100vh-7.5rem)] lg:flex-col lg:rounded-none lg:border-0 lg:bg-transparent lg:shadow-none"
  >
    <!-- Mobile & tablet collapsible header (< lg) -->
    <button
      type="button"
      class="blog-focus flex w-full items-center justify-between gap-2 rounded-xl px-4 py-3 text-left text-xs font-semibold text-[var(--text-primary)] lg:hidden"
      :aria-expanded="mobileOpen"
      :aria-controls="listId"
      @click="mobileOpen = !mobileOpen"
    >
      <span class="flex items-center gap-2">
        <List :size="15" :stroke-width="1.5" class="text-[var(--accent)]" aria-hidden="true" />
        <span>目录</span>
        <span class="num font-mono text-[11px] font-normal text-[var(--text-muted)]">
          {{ headings.length }}
        </span>
      </span>
      <ChevronDown
        :size="15"
        :stroke-width="1.5"
        class="text-[var(--text-muted)] transition-transform duration-150 ease-editorial motion-reduce:transition-none"
        :class="mobileOpen ? 'rotate-180' : ''"
        aria-hidden="true"
      />
    </button>

    <!-- Desktop sticky rail header (>= lg) -->
    <div class="hidden shrink-0 items-center justify-between gap-2 pb-3 lg:flex">
      <p class="flex items-center gap-1.5 text-xs font-semibold text-[var(--text-muted)]">
        <List :size="14" :stroke-width="1.5" aria-hidden="true" />
        <span>目录</span>
      </p>
      <div class="flex items-center gap-2">
        <span
          class="num font-mono text-[11px] text-[var(--text-muted)]"
          aria-label="阅读进度"
        >
          {{ progress }}%
        </span>
        <button
          type="button"
          class="blog-focus inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[11px] text-[var(--text-muted)] transition-colors duration-150 ease-editorial hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]"
          aria-label="回到顶部"
          title="回到顶部"
          @click="scrollToTop"
        >
          <ArrowUp :size="12" :stroke-width="1.75" aria-hidden="true" />
          <span>顶部</span>
        </button>
      </div>
    </div>

    <!-- Scrollable TOC list -->
    <div
      :id="listId"
      ref="scrollContainerRef"
      class="toc-scroll max-h-[60vh] overflow-y-auto border-t border-[var(--border-hairline)] px-4 py-3 lg:min-h-0 lg:max-h-none lg:flex-1 lg:border-t-0 lg:px-1 lg:py-1"
      :class="mobileOpen ? 'block' : 'hidden lg:block'"
    >
      <ul class="border-l border-[var(--border-hairline)]">
        <li v-for="heading in headings" :key="heading.id">
          <a
            :ref="(el) => setLinkRef(heading.id, el)"
            :href="`#${heading.id}`"
            :aria-current="activeId === heading.id ? 'location' : undefined"
            class="blog-focus -ml-px block break-words rounded-r border-l-2 py-1.5 pr-1 transition-colors duration-150 ease-editorial"
            :class="[
              heading.level === 3
                ? 'pl-6 text-[12.5px] leading-[1.45]'
                : 'pl-3.5 text-[13px] leading-[1.5]',
              activeId === heading.id
                ? 'border-[var(--accent)] font-medium text-[var(--accent)]'
                : heading.level === 3
                  ? 'border-transparent text-[var(--text-muted)] hover:border-[var(--border-strong)] hover:text-[var(--text-primary)]'
                  : 'border-transparent text-[var(--text-secondary)] hover:border-[var(--border-strong)] hover:text-[var(--text-primary)]',
            ]"
            @click.prevent="handleSelect(heading.id)"
          >
            {{ heading.text }}
          </a>
        </li>
      </ul>
    </div>
  </nav>
</template>
