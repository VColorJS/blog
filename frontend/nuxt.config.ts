// https://nuxt.com/docs/api/configuration/nuxt-config
export default defineNuxtConfig({
  compatibilityDate: '2025-07-15',
  devtools: { enabled: false },

  modules: ['@nuxtjs/tailwindcss', '@nuxtjs/color-mode'],

  css: [
    '@fontsource-variable/noto-sans-sc',
    '@fontsource-variable/jetbrains-mono',
    '~/assets/css/main.css',
  ],

  tailwindcss: {
    cssPath: '~/assets/css/main.css',
    configPath: 'tailwind.config.ts',
  },

  colorMode: {
    classSuffix: '',
    preference: 'dark',
    fallback: 'dark',
    storageKey: 'my-blog-color-mode',
    dataValue: 'theme',
  },

  runtimeConfig: {
    // Server-side internal backend URL (SSR data fetching). Override with NUXT_API_BASE.
    apiBase: process.env.NUXT_API_BASE || 'http://localhost:8080',
    public: {
      siteUrl: process.env.NUXT_PUBLIC_SITE_URL || 'http://localhost:3000',
    },
  },

  // In local dev, proxy same-origin /api and /uploads to the Spring Boot backend.
  // In production Caddy routes those paths directly to the backend.
  // (`devProxy` exists in Nitro's runtime config but is missing from Nuxt's narrowed type.)
  nitro: {
    devProxy: {
      '/api': { target: 'http://localhost:8080/api', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8080/uploads', changeOrigin: true },
    },
  } as any,

  routeRules: {
    // Admin is a client-rendered app; public pages stay SSR for SEO.
    '/admin/**': { ssr: false },
  },

  app: {
    head: {
      htmlAttrs: { lang: 'zh-CN' },
      title: 'VColorJS的技术博客',
      meta: [
        { name: 'viewport', content: 'width=device-width, initial-scale=1' },
        { name: 'description', content: '记录编程、架构与折腾的日常。' },
        { name: 'theme-color', content: '#161513' },
      ],
      link: [{ rel: 'icon', type: 'image/svg+xml', href: '/favicon.svg' }],
    },
  },

  typescript: {
    strict: true,
    typeCheck: false,
  },
})
