import type { ApiResponse, User } from '~/types'

export function useAuth() {
  const user = useState<User | null>('auth-user', () => null)

  async function fetchMe(): Promise<boolean> {
    try {
      const res = await $fetch<ApiResponse<User>>('/api/auth/me')
      user.value = res.data
      return true
    } catch {
      user.value = null
      return false
    }
  }

  async function login(email: string, password: string): Promise<User> {
    const res = await $fetch<ApiResponse<User>>('/api/auth/login', {
      method: 'POST',
      body: { email, password },
    })
    user.value = res.data
    return res.data
  }

  async function logout(): Promise<void> {
    try {
      await $fetch('/api/auth/logout', { method: 'POST' })
    } finally {
      user.value = null
    }
  }

  return { user, fetchMe, login, logout }
}
