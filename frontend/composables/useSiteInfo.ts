import type { ApiResponse, SiteInfo } from '~/types'

export function useSiteInfo() {
  const config = useRuntimeConfig()
  const base = import.meta.server ? String(config.apiBase) : ''
  const headers: Record<string, string> = import.meta.server
    ? (useRequestHeaders(['cookie', 'x-forwarded-for']) as Record<string, string>)
    : {}

  return useAsyncData<SiteInfo>('site-info', async () => {
    try {
      const res = await $fetch<ApiResponse<SiteInfo>>(base + '/api/site', { headers })
      return res.data ?? {}
    } catch {
      return {}
    }
  }, { default: () => ({}) })
}
