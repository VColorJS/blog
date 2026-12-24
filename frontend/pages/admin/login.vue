<script setup lang="ts">
definePageMeta({ layout: false })

const { login } = useAuth()
const route = useRoute()

const email = ref('')
const password = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function submit() {
  errorMsg.value = ''
  if (!email.value.trim() || !password.value) {
    errorMsg.value = '请输入邮箱和密码'
    return
  }
  loading.value = true
  try {
    await login(email.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/admin'
    await navigateTo(redirect.startsWith('/admin') ? redirect : '/admin')
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '登录失败，请检查邮箱和密码'
  } finally {
    loading.value = false
  }
}

useSeoMeta({ title: '登录后台' })
</script>

<template>
  <div class="relative flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-950">
    <div class="absolute right-4 top-4">
      <ThemeToggle />
    </div>

    <div class="w-full max-w-sm">
      <div class="flex items-center justify-center gap-2">
        <span class="flex h-9 w-9 items-center justify-center rounded-lg bg-blue-600 text-sm font-bold text-white">B</span>
        <span class="text-lg font-semibold text-slate-900 dark:text-slate-100">博客后台</span>
      </div>

      <form class="card mt-6 p-6" @submit.prevent="submit">
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">管理员登录</h1>
        <p class="mt-1 text-sm text-slate-500 dark:text-slate-400">使用管理员账号进入文章管理后台。</p>

        <div class="mt-5 space-y-4">
          <div>
            <label class="label" for="login-email">邮箱</label>
            <input
              id="login-email"
              v-model="email"
              class="input"
              type="email"
              autocomplete="username"
              placeholder="admin@example.com"
              required
            >
          </div>
          <div>
            <label class="label" for="login-password">密码</label>
            <input
              id="login-password"
              v-model="password"
              class="input"
              type="password"
              autocomplete="current-password"
              placeholder="••••••••"
              required
            >
          </div>
        </div>

        <p v-if="errorMsg" class="mt-4 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-600 dark:bg-red-500/10 dark:text-red-400">
          {{ errorMsg }}
        </p>

        <button type="submit" class="btn btn-primary mt-5 w-full" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="mt-4 text-center text-xs text-slate-400">
        返回 <NuxtLink to="/" class="text-blue-600 hover:underline dark:text-blue-400">博客首页</NuxtLink>
      </p>
    </div>
  </div>
</template>
