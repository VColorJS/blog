<script setup lang="ts">
import type { ApiResponse } from '~/types'

definePageMeta({ layout: 'admin' })

const fields = [
  { key: 'site_title', label: '站点标题', type: 'text' },
  { key: 'site_subtitle', label: '站点副标题', type: 'text' },
  { key: 'site_description', label: '站点描述（用于 SEO 与首页）', type: 'textarea' },
  { key: 'site_keywords', label: 'SEO 关键词', type: 'text' },
  { key: 'site_about', label: '关于页面内容', type: 'textarea' },
  { key: 'site_author', label: '作者名称', type: 'text' },
  { key: 'site_footer', label: '页脚文案', type: 'text' },
  { key: 'social_github', label: 'GitHub 链接', type: 'text' },
  { key: 'social_email', label: '联系邮箱', type: 'text' },
] as const

const { data: settings, refresh: refreshSettings } = await useAsyncData<Record<string, string>>(
  'admin-settings',
  () => $fetch<ApiResponse<Record<string, string>>>('/api/admin/settings').then(r => r.data),
  { default: () => ({}) },
)

const form = reactive<Record<string, string>>({})
for (const field of fields) {
  form[field.key] = settings.value?.[field.key] || ''
}

onMounted(async () => {
  await refreshSettings()
  for (const field of fields) {
    form[field.key] = settings.value?.[field.key] || form[field.key] || ''
  }
})

const saving = ref(false)
const message = ref('')
const errorMsg = ref('')

async function save() {
  saving.value = true
  message.value = ''
  errorMsg.value = ''
  try {
    await $fetch<ApiResponse<Record<string, string>>>('/api/admin/settings', {
      method: 'PUT',
      body: { ...form },
    })
    message.value = '保存成功，前台刷新后生效'
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '保存失败'
  } finally {
    saving.value = false
  }
}

useSeoMeta({ title: '站点设置 · 博客后台' })

// ------------------------------------------------------------------ change password
const pwd = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })
const pwdSaving = ref(false)
const pwdMessage = ref('')
const pwdError = ref('')

async function changePassword() {
  pwdMessage.value = ''
  pwdError.value = ''
  if (!pwd.currentPassword || !pwd.newPassword) {
    pwdError.value = '请填写当前密码和新密码'
    return
  }
  if (pwd.newPassword.length < 8) {
    pwdError.value = '新密码至少 8 位'
    return
  }
  if (pwd.newPassword !== pwd.confirmPassword) {
    pwdError.value = '两次输入的新密码不一致'
    return
  }
  pwdSaving.value = true
  try {
    await $fetch('/api/auth/password', {
      method: 'POST',
      body: { currentPassword: pwd.currentPassword, newPassword: pwd.newPassword },
    })
    pwdMessage.value = '密码修改成功，下次登录请使用新密码'
    pwd.currentPassword = ''
    pwd.newPassword = ''
    pwd.confirmPassword = ''
  } catch (e: any) {
    pwdError.value = e?.data?.message || '修改失败'
  } finally {
    pwdSaving.value = false
  }
}
</script>

<template>
  <div class="max-w-3xl">
    <h1 class="text-2xl font-bold tracking-tight">站点设置</h1>
    <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">这些信息会展示在博客前台。</p>

    <form class="mt-6 space-y-5" @submit.prevent="save">
      <div v-if="message" class="rounded-lg bg-green-50 px-4 py-2 text-sm text-green-700 dark:bg-green-500/10 dark:text-green-400">{{ message }}</div>
      <div v-if="errorMsg" class="rounded-lg bg-red-50 px-4 py-2 text-sm text-red-600 dark:bg-red-500/10 dark:text-red-400">{{ errorMsg }}</div>

      <div class="card space-y-4 p-5">
        <div v-for="field in fields" :key="field.key">
          <label class="label" :for="`setting-${field.key}`">{{ field.label }}</label>
          <textarea
            v-if="field.type === 'textarea'"
            :id="`setting-${field.key}`"
            v-model="form[field.key]"
            class="input min-h-[100px]"
          />
          <input
            v-else
            :id="`setting-${field.key}`"
            v-model="form[field.key]"
            class="input"
            type="text"
          >
        </div>
      </div>

      <button type="submit" class="btn btn-primary" :disabled="saving">
        {{ saving ? '保存中…' : '保存设置' }}
      </button>
    </form>

    <form class="card mt-8 space-y-4 p-5" @submit.prevent="changePassword">
      <h2 class="font-semibold">修改管理员密码</h2>
      <div v-if="pwdMessage" class="rounded-lg bg-green-50 px-4 py-2 text-sm text-green-700 dark:bg-green-500/10 dark:text-green-400">{{ pwdMessage }}</div>
      <div v-if="pwdError" class="rounded-lg bg-red-50 px-4 py-2 text-sm text-red-600 dark:bg-red-500/10 dark:text-red-400">{{ pwdError }}</div>
      <div class="grid gap-4 sm:grid-cols-3">
        <div>
          <label class="label" for="pwd-current">当前密码</label>
          <input id="pwd-current" v-model="pwd.currentPassword" class="input" type="password" autocomplete="current-password">
        </div>
        <div>
          <label class="label" for="pwd-new">新密码（至少 8 位）</label>
          <input id="pwd-new" v-model="pwd.newPassword" class="input" type="password" autocomplete="new-password">
        </div>
        <div>
          <label class="label" for="pwd-confirm">确认新密码</label>
          <input id="pwd-confirm" v-model="pwd.confirmPassword" class="input" type="password" autocomplete="new-password">
        </div>
      </div>
      <button type="submit" class="btn btn-secondary" :disabled="pwdSaving">
        {{ pwdSaving ? '提交中…' : '修改密码' }}
      </button>
    </form>
  </div>
</template>
