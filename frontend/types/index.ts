export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
  totalPages: number
}

export interface Tag {
  id: number
  name: string
  slug: string
  articleCount?: number | null
}

export interface Category {
  id: number
  name: string
  slug: string
  articleCount?: number | null
}

export type ArticleStatus = 'DRAFT' | 'PUBLISHED' | 'SCHEDULED'

export interface Article {
  id: number
  slug: string
  title: string
  excerpt: string | null
  coverImage: string | null
  status: ArticleStatus | string
  publishAt: string | null
  createdAt: string
  updatedAt: string
  viewCount: number
  authorId: number | null
  content: string | null
  tags: Tag[]
  categories: Category[]
}

export interface CommentNode {
  id: number
  parentId: number | null
  authorName: string
  content: string
  createdAt: string
  children: CommentNode[]
}

export interface CommentAdmin {
  id: number
  articleId: number
  parentId: number | null
  authorName: string
  authorEmail: string | null
  content: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | string
  ip: string | null
  createdAt: string
  articleTitle: string | null
  articleSlug: string | null
}

export interface User {
  id: number
  email: string
  name: string
  role: string
}

export interface ArticleStat {
  id: number
  slug: string
  title: string
  viewCount: number
}

export interface DailyView {
  date: string
  views: number
}

export interface Stats {
  totalViews: number
  articleCount: number
  publishedCount: number
  draftCount: number
  scheduledCount: number
  commentCount: number
  pendingComments: number
  topArticles: ArticleStat[]
  dailyViews: DailyView[]
}

export type SiteInfo = Record<string, string>

export interface UploadResult {
  url: string
  filename: string
  size: number
}
