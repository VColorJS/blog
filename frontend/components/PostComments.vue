<script setup lang="ts">
import type { ApiResponse, CommentNode } from '~/types'

const props = defineProps<{ articleId: number }>()
const api = useBlogApi()

const { data: comments, refresh } = await useAsyncData<CommentNode[]>(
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

const totalCount = computed(() => {
  const walk = (list: CommentNode[]): number =>
    list.reduce((sum, item) => sum + 1 + walk(item.children || []), 0)
  return walk(comments.value || [])
})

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
  errorMsg.value = ''
  successMsg.value = ''
  if (!form.authorName.trim() || !form.content.trim()) {
    errorMsg.value = '请填写昵称和评论内容'
    return
  }
  submitting.value = true
  try {
    const res = await $fetch<ApiResponse<void>>('/api/comments', {
      method: 'POST',
      body: {
        articleId: props.articleId,
        parentId: parentId.value,
        authorName: form.authorName,
        authorEmail: form.authorEmail || undefined,
        content: form.content,
        website: form.website,
      },
    })
    successMsg.value = res.message || '评论已提交，审核通过后显示'
    form.content = ''
    cancelReply()
    await refresh()
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '提交失败，请稍后再试'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <section id="comments" class="mt-12 border-t border-slate-200/80 pt-8 dark:border-white/[0.06]">
    <p class="tech-kicker">// comments</p>
    <h2 class="mt-2 text-xl font-semibold text-slate-900 dark:text-slate-100">
      评论
      <span class="ml-1 font-mono text-sm font-normal text-cyan-600/80 dark:text-cyan-300/70">{{ totalCount }}</span>
    </h2>

    <div v-if="comments && comments.length" class="mt-5 space-y-3">
      <CommentItem v-for="comment in comments" :key="comment.id" :comment="comment" @reply="onReply" />
    </div>
    <p v-else class="mt-4 text-sm text-slate-500 dark:text-slate-400">还没有评论，来说点什么吧。</p>

    <form class="tech-card mt-6 p-4 sm:p-5" @submit.prevent="submit">
      <h3 class="text-sm font-medium text-slate-800 dark:text-slate-200">
        {{ parentId ? `回复 @${replyName}` : '发表评论' }}
        <button v-if="parentId" type="button" class="ml-2 text-xs text-slate-400 hover:text-red-500" @click="cancelReply">
          取消回复
        </button>
      </h3>

      <div class="mt-3 grid gap-3 sm:grid-cols-2">
        <input v-model="form.authorName" class="tech-input" type="text" maxlength="50" placeholder="昵称 *" autocomplete="nickname">
        <input v-model="form.authorEmail" class="tech-input" type="email" maxlength="120" placeholder="邮箱（可选，不公开）" autocomplete="email">
      </div>

      <textarea
        v-model="form.content"
        class="tech-input mt-3 min-h-[110px] resize-y"
        maxlength="2000"
        placeholder="写下你的评论…（纯文本，支持回复）"
        required
      />

      <!-- honeypot: hidden from real humans -->
      <input v-model="form.website" type="text" name="website" tabindex="-1" autocomplete="off" class="hidden" aria-hidden="true">

      <div v-if="errorMsg" class="mt-3 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-600 dark:bg-red-500/10 dark:text-red-400">
        {{ errorMsg }}
      </div>
      <div v-if="successMsg" class="mt-3 rounded-lg bg-green-50 px-3 py-2 text-sm text-green-700 dark:bg-green-500/10 dark:text-green-400">
        {{ successMsg }}
      </div>

      <div class="mt-3 flex items-center justify-between gap-3">
        <p class="text-xs text-slate-400">评论提交后需要管理员审核，通过后才会公开展示。</p>
        <button type="submit" class="tech-btn-primary shrink-0" :disabled="submitting">
          {{ submitting ? '提交中…' : '发表评论' }}
        </button>
      </div>
    </form>
  </section>
</template>
