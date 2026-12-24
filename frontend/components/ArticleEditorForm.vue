<script setup lang="ts">
import type { ApiResponse, Article, Category, Tag, UploadResult } from '~/types'

const props = defineProps<{ articleId?: number }>()
const router = useRouter()

const { data: tags, refresh: refreshTags } = await useAsyncData<Tag[]>(
  'admin-tags',
  () => $fetch<ApiResponse<Tag[]>>('/api/tags').then(r => r.data),
  { default: () => [] },
)
const { data: categories, refresh: refreshCategories } = await useAsyncData<Category[]>(
  'admin-categories',
  () => $fetch<ApiResponse<Category[]>>('/api/categories').then(r => r.data),
  { default: () => [] },
)
const { data: article } = await useAsyncData<Article | null>(
  `admin-article-${props.articleId ?? 'new'}`,
  () => props.articleId
    ? $fetch<ApiResponse<Article>>(`/api/admin/articles/${props.articleId}`).then(r => r.data)
    : Promise.resolve(null),
  { default: () => null },
)

const form = reactive({
  title: '',
  slug: '',
  content: '',
  excerpt: '',
  coverImage: '',
  status: 'DRAFT',
})
const localPublishAt = ref('')
const selectedTagIds = ref<number[]>([])
const selectedCategoryIds = ref<number[]>([])
const extraTagNames = ref<string[]>([])
const extraCategoryNames = ref<string[]>([])
const tagInput = ref('')
const categoryInput = ref('')

const saving = ref(false)
const uploading = ref(false)
const message = ref('')
const errorMsg = ref('')

function applyArticle(value: Article) {
  form.title = value.title
  form.slug = value.slug
  form.content = value.content || ''
  form.excerpt = value.excerpt || ''
  form.coverImage = value.coverImage || ''
  form.status = value.status
  localPublishAt.value = toDateTimeLocal(value.publishAt)
  selectedTagIds.value = value.tags.map(t => t.id)
  selectedCategoryIds.value = value.categories.map(c => c.id)
}

watch(article, (value) => {
  if (value) applyArticle(value)
}, { immediate: true })

function toggleTag(id: number) {
  const index = selectedTagIds.value.indexOf(id)
  if (index >= 0) selectedTagIds.value.splice(index, 1)
  else selectedTagIds.value.push(id)
}

function toggleCategory(id: number) {
  const index = selectedCategoryIds.value.indexOf(id)
  if (index >= 0) selectedCategoryIds.value.splice(index, 1)
  else selectedCategoryIds.value.push(id)
}

function addExtraTags() {
  const names = tagInput.value.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  for (const name of names) {
    if (!extraTagNames.value.includes(name)) extraTagNames.value.push(name)
  }
  tagInput.value = ''
}

function addExtraCategories() {
  const names = categoryInput.value.split(/[,，]/).map(s => s.trim()).filter(Boolean)
  for (const name of names) {
    if (!extraCategoryNames.value.includes(name)) extraCategoryNames.value.push(name)
  }
  categoryInput.value = ''
}

async function save() {
  message.value = ''
  errorMsg.value = ''
  if (!form.title.trim()) {
    errorMsg.value = '请填写文章标题'
    return
  }
  if (!form.content.trim()) {
    errorMsg.value = '请填写文章正文'
    return
  }
  if (form.status === 'SCHEDULED' && !localPublishAt.value) {
    errorMsg.value = '定时发布需要选择发布时间'
    return
  }

  saving.value = true
  try {
    const body = {
      title: form.title.trim(),
      slug: form.slug.trim() || undefined,
      content: form.content,
      excerpt: form.excerpt.trim() || undefined,
      coverImage: form.coverImage.trim() || undefined,
      status: form.status,
      publishAt: localPublishAt.value ? fromDateTimeLocal(localPublishAt.value) : null,
      tagIds: selectedTagIds.value,
      categoryIds: selectedCategoryIds.value,
      tagNames: extraTagNames.value,
      categoryNames: extraCategoryNames.value,
    }

    let saved: Article
    if (props.articleId) {
      saved = await $fetch<ApiResponse<Article>>(`/api/admin/articles/${props.articleId}`, {
        method: 'PUT',
        body,
      }).then(r => r.data)
    } else {
      saved = await $fetch<ApiResponse<Article>>('/api/admin/articles', {
        method: 'POST',
        body,
      }).then(r => r.data)
    }

    article.value = saved
    applyArticle(saved)
    extraTagNames.value = []
    extraCategoryNames.value = []
    message.value = '保存成功'

    if (!props.articleId) {
      await router.replace(`/admin/posts/${saved.id}/edit`)
    } else {
      await Promise.all([refreshTags(), refreshCategories()])
    }
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '保存失败，请稍后再试'
  } finally {
    saving.value = false
  }
}

async function onCoverSelected(event: Event) {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return
  const formData = new FormData()
  formData.append('file', file)
  uploading.value = true
  errorMsg.value = ''
  try {
    const res = await $fetch<ApiResponse<UploadResult>>('/api/admin/upload', {
      method: 'POST',
      body: formData,
    })
    form.coverImage = res.data.url
    message.value = '封面上传成功'
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '上传失败'
  } finally {
    uploading.value = false
    target.value = ''
  }
}
</script>

<template>
  <form class="space-y-4" @submit.prevent="save">
    <div v-if="message" class="rounded-lg bg-green-50 px-4 py-2 text-sm text-green-700 dark:bg-green-500/10 dark:text-green-400">
      {{ message }}
    </div>
    <div v-if="errorMsg" class="rounded-lg bg-red-50 px-4 py-2 text-sm text-red-600 dark:bg-red-500/10 dark:text-red-400">
      {{ errorMsg }}
    </div>

    <div class="grid gap-6 xl:grid-cols-[minmax(0,1fr)_320px]">
      <div class="space-y-5">
        <div>
          <label class="label" for="article-title">标题</label>
          <input
            id="article-title"
            v-model="form.title"
            class="input text-lg font-medium"
            placeholder="文章标题"
            maxlength="200"
            required
          >
        </div>

        <div>
          <label class="label">正文（Markdown）</label>
          <MarkdownEditor v-model="form.content" />
        </div>

        <div>
          <label class="label" for="article-excerpt">摘要（可选）</label>
          <textarea
            id="article-excerpt"
            v-model="form.excerpt"
            class="input min-h-[80px]"
            maxlength="500"
            placeholder="留空会自动从正文截取"
          />
        </div>
      </div>

      <aside class="space-y-4">
        <div class="card space-y-4 p-4">
          <h3 class="text-sm font-semibold">发布</h3>
          <div>
            <label class="label" for="article-status">状态</label>
            <select id="article-status" v-model="form.status" class="input">
              <option value="DRAFT">草稿</option>
              <option value="PUBLISHED">立即发布</option>
              <option value="SCHEDULED">定时发布</option>
            </select>
          </div>
          <div v-if="form.status !== 'DRAFT'">
            <label class="label" for="article-publish-at">
              {{ form.status === 'SCHEDULED' ? '定时发布时间' : '发布时间（留空 = 立即）' }}
            </label>
            <input id="article-publish-at" v-model="localPublishAt" class="input" type="datetime-local">
            <p class="mt-1 text-xs text-slate-400">按你的本地时区选择，保存时转换为 UTC。</p>
          </div>
          <button type="submit" class="btn btn-primary w-full" :disabled="saving">
            {{ saving ? '保存中…' : (articleId ? '保存修改' : '创建文章') }}
          </button>
        </div>

        <div class="card space-y-2 p-4">
          <h3 class="text-sm font-semibold">Slug</h3>
          <input v-model="form.slug" class="input" placeholder="留空则由标题自动生成" maxlength="200">
        </div>

        <div class="card space-y-3 p-4">
          <h3 class="text-sm font-semibold">标签</h3>
          <div class="flex flex-wrap gap-1.5">
            <button
              v-for="tag in tags"
              :key="tag.id"
              type="button"
              class="badge border transition"
              :class="selectedTagIds.includes(tag.id)
                ? 'border-blue-500 bg-blue-50 text-blue-700 dark:bg-blue-500/20 dark:text-blue-300'
                : 'border-slate-200 text-slate-600 hover:border-blue-300 dark:border-slate-700 dark:text-slate-300'"
              @click="toggleTag(tag.id)"
            >
              # {{ tag.name }}
            </button>
          </div>
          <div class="flex gap-2">
            <input v-model="tagInput" class="input" placeholder="新增标签，回车确认" @keydown.enter.prevent="addExtraTags">
            <button type="button" class="btn btn-secondary shrink-0 px-3" @click="addExtraTags">添加</button>
          </div>
          <div v-if="extraTagNames.length" class="flex flex-wrap gap-1.5">
            <span
              v-for="name in extraTagNames"
              :key="name"
              class="badge bg-blue-50 text-blue-700 dark:bg-blue-500/20 dark:text-blue-300"
            >
              # {{ name }}
              <button
                type="button"
                class="ml-1 hover:text-red-500"
                :aria-label="`移除 ${name}`"
                @click="extraTagNames = extraTagNames.filter(n => n !== name)"
              >
                ×
              </button>
            </span>
          </div>
        </div>

        <div class="card space-y-3 p-4">
          <h3 class="text-sm font-semibold">分类</h3>
          <div class="flex flex-wrap gap-1.5">
            <button
              v-for="category in categories"
              :key="category.id"
              type="button"
              class="badge border transition"
              :class="selectedCategoryIds.includes(category.id)
                ? 'border-blue-500 bg-blue-50 text-blue-700 dark:bg-blue-500/20 dark:text-blue-300'
                : 'border-slate-200 text-slate-600 hover:border-blue-300 dark:border-slate-700 dark:text-slate-300'"
              @click="toggleCategory(category.id)"
            >
              {{ category.name }}
            </button>
          </div>
          <div class="flex gap-2">
            <input v-model="categoryInput" class="input" placeholder="新增分类，回车确认" @keydown.enter.prevent="addExtraCategories">
            <button type="button" class="btn btn-secondary shrink-0 px-3" @click="addExtraCategories">添加</button>
          </div>
          <div v-if="extraCategoryNames.length" class="flex flex-wrap gap-1.5">
            <span
              v-for="name in extraCategoryNames"
              :key="name"
              class="badge bg-blue-50 text-blue-700 dark:bg-blue-500/20 dark:text-blue-300"
            >
              {{ name }}
              <button
                type="button"
                class="ml-1 hover:text-red-500"
                :aria-label="`移除 ${name}`"
                @click="extraCategoryNames = extraCategoryNames.filter(n => n !== name)"
              >
                ×
              </button>
            </span>
          </div>
        </div>

        <div class="card space-y-3 p-4">
          <h3 class="text-sm font-semibold">封面图</h3>
          <input v-model="form.coverImage" class="input" placeholder="/uploads/xxx.png 或 https://…">
          <input
            type="file"
            accept="image/jpeg,image/png,image/gif,image/webp"
            class="block w-full text-xs text-slate-500 file:mr-3 file:rounded-lg file:border-0 file:bg-slate-100 file:px-3 file:py-1.5 file:text-xs file:font-medium file:text-slate-700 dark:file:bg-slate-800 dark:file:text-slate-200"
            :disabled="uploading"
            @change="onCoverSelected"
          >
          <p v-if="uploading" class="text-xs text-slate-400">上传中…</p>
          <img v-if="form.coverImage" :src="form.coverImage" alt="封面预览" class="aspect-video w-full rounded-lg object-cover">
        </div>
      </aside>
    </div>
  </form>
</template>
