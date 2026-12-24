import type { ApiResponse } from '~/types'

/**
 * Returns a fetcher pre-configured for the backend.
 * During SSR it talks to the internal backend URL and forwards the visitor's
 * cookie / X-Forwarded-For; in the browser it uses same-origin `/api` (Nitro devProxy in dev,
 * Caddy in production).
 */
export function useBlogApi() {
  const config = useRuntimeConfig()
  const base = import.meta.server ? String(config.apiBase) : ''
  const headers: Record<string, string> = import.meta.server
    ? (useRequestHeaders(['cookie', 'x-forwarded-for']) as Record<string, string>)
    : {}

  return {
    base,
    headers,
    async get<T>(path: string, query?: Record<string, any>): Promise<T> {
      const res = await $fetch<ApiResponse<T>>(base + path, { query, headers })
      return res.data
    },
    async post<T>(path: string, body?: any): Promise<T> {
      const res = await $fetch<ApiResponse<T>>(base + path, { method: 'POST', body, headers })
      return res.data
    },
  }
}
