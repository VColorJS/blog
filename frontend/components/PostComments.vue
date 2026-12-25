<script setup lang="ts">
import { AlertCircle, CheckCircle2, RotateCw, X } from 'lucide-vue-next'
import type { ApiResponse, CommentNode } from '~/types'

const props = defineProps<{ articleId: number }>()
const api = useBlogApi()

const { data: comments, pending, error, refresh } = await useAsyncData<CommentNode[]>(
  `comments-${props.articleId}`,
  () => api.get<CommentNode[]>('/api/comments', { articleId: props.articleId }),
  { default: () => [] },
)

const form = reactive({
  authorName: '',
  authorEmail: '',
  content: '',
  website: '', // honeypot
})
const parentId = ref<number | null>(null)
const replyName = ref('')
const submitting = ref(false)
const successMsg = ref('')
const errorMsg = ref('')

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const totalCount = computed(() => {
  const walk = (list: CommentNode[]): number =>
    list.reduce((sum, item) => sum + 1 + walk(item.children || []), 0)
  return walk(comments.value || [])
})

function extractErrorMessage(err: unknown, fallback: string): string {
  if (typeof err === 'object' && err !== null && 'data' in err) {
    const data = (err as { data?: { message?: unknown } }).data
    if (typeof data?.message === 'string' && data.message.trim()) {
      return data.message
    }
  }
  return fallback
}

function onReply(comment: CommentNode) {
  parentId.value = comment.id
  replyName.value = comment.authorName
  successMsg.value = ''
  errorMsg.value = ''
}

function cancelReply() {
  parentId.value = null
  replyName.value = ''
}

async function submit() {
  if (submitting.value) return
  errorMsg.value = ''
  successMsg.value = ''

  const authorName = form.authorName.trim()
  const authorEmail = form.authorEmail.trim()
  const content = form.content.trim()

  if (!authorName) {
    errorMsg.value = '请填写昵称'
    return
  }
  if (authorEmail && !EMAIL_RE.test(authorEmail)) {
    errorMsg.value = '请输入有效的邮箱格式'
    return
  }
  if (!content) {
    errorMsg.value = '请填写评论内容'
    return
  }

  submitting.value = true
  try {
    const res = await $fetch<ApiResponse<void>>('/api/comments', {
      method: 'POST',
      body: {
        articleId: props.articleId,
        parentId: parentId.value,
        authorName,
        authorEmail: authorEmail || undefined,
        content,
        website: form.website,
      },
    })
    successMsg.value = res.message || '评论已提交，审核通过后显示'
    form.content = ''
    cancelReply()
    await refresh()
  } catch (err: unknown) {
    errorMsg.value = extractErrorMessage(err, '提交失败，请稍后再试')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section id="comments" class="mt-14 border-t border-[var(--border-hairline)] pt-10" aria-labelledby="comments-heading">
    <div class="flex items-baseline justify-between gap-4">
      <h2 id="comments-heading" class="text-xl font-semibold text-[var(--text-primary)]">
        评论
        <span class="num ml-1.5 font-mono text-sm font-normal text-[var(--text-muted)]">{{ totalCount }}</span>
      </h2>
    </div>

    <div v-if="pending" class="mt-6 space-y-3" aria-label="评论加载中">
      <div v-for="i in 2" :key="i" class="blog-surface p-5">
        <div class="h-4 w-32 rounded bg-[var(--bg-raised)]" />
        <div class="mt-3 h-4 w-3/4 rounded bg-[var(--bg-raised)]" />
      </div>
    </div>

    <div
      v-else-if="error"
      class="blog-surface mt-6 flex flex-wrap items-center justify-between gap-3 p-5 text-sm text-[var(--semantic-neg)]"
      role="alert"
    >
      <span class="inline-flex items-center gap-2">
        <AlertCircle :size="16" :stroke-width="1.5" />
        评论加载失败，请重试
      </span>
      <button type="button" class="blog-btn-secondary h-8 px-3 text-xs" @click="refresh()">
        <RotateCw :size="14" :stroke-width="1.5" />
        重试
      </button>
    </div>

    <div v-else-if="comments && comments.length" class="mt-6 space-y-4">
      <CommentItem v-for="comment in comments" :key="comment.id" :comment="comment" @reply="onReply" />
    </div>

    <p v-else class="mt-5 text-sm text-[var(--text-muted)]">还没有评论，欢迎留下你的想法</p>

    <form class="blog-surface mt-8 p-5 sm:p-6" novalidate @submit.prevent="submit">
      <div class="flex items-center justify-between gap-2">
        <h3 class="text-sm font-semibold text-[var(--text-primary)]">
          {{ parentId ? `回复 @${replyName}` : '发表评论' }}
        </h3>
        <button
          v-if="parentId"
          type="button"
          class="blog-focus inline-flex items-center gap-1 rounded px-2 py-1 text-xs text-[var(--text-muted)] hover:bg-[var(--bg-raised)] hover:text-[var(--text-primary)]"
          @click="cancelReply"
        >
          <X :size="14" :stroke-width="1.5" />
          取消回复
        </button>
      </div>

      <div class="mt-4 grid gap-3 sm:grid-cols-2">
        <div>
          <label for="comment-author" class="sr-only">昵称</label>
          <input
            id="comment-author"
            v-model="form.authorName"
            class="blog-input"
            type="text"
            maxlength="50"
            placeholder="昵称 *"
            autocomplete="nickname"
            required
          >
        </div>
        <div>
          <label for="comment-email" class="sr-only">邮箱</label>
          <input
            id="comment-email"
            v-model="form.authorEmail"
            class="blog-input"
            type="email"
            maxlength="120"
            placeholder="邮箱（可选，不公开）"
            autocomplete="email"
          >
        </div>
      </div>

      <div class="mt-3">
        <label for="comment-content" class="sr-only">评论内容</label>
        <textarea
          id="comment-content"
          v-model="form.content"
          class="blog-input min-h-[112px] resize-y"
          maxlength="2000"
          placeholder="写下你的评论…（纯文本，支持回复）"
          required
        />
        <div class="mt-1.5 flex items-center justify-between gap-2 text-xs text-[var(--text-muted)]">
          <span>评论经审核后公开展示</span>
          <span class="num font-mono">{{ form.content.length }} / 2000</span>
        </div>
      </div>

      <!-- honeypot: hidden from real humans -->
      <input
        v-model="form.website"
        type="text"
        name="website"
        tabindex="-1"
        autocomplete="off"
        class="hidden"
        aria-hidden="true"
      >

      <div
        v-if="errorMsg"
        class="mt-4 flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-[var(--semantic-neg)]"
        style="background-color: var(--semantic-neg-bg)"
        role="alert"
      >
        <AlertCircle :size="16" :stroke-width="1.5" class="shrink-0" />
        <span>{{ errorMsg }}</span>
      </div>

      <div
        v-if="successMsg"
        class="mt-4 flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-[var(--semantic-pos)]"
        style="background-color: var(--semantic-pos-bg)"
        role="status"
      >
        <CheckCircle2 :size="16" :stroke-width="1.5" class="shrink-0" />
        <span>{{ successMsg }}</span>
      </div>

      <div class="mt-4 flex justify-end">
        <button type="submit" class="blog-btn-primary" :disabled="submitting">
          {{ submitting ? '提交中…' : '发表评论' }}
        </button>
      </div>
    </form>
  </section>
</template>
