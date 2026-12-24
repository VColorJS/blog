<script setup lang="ts">
interface TaxonomyItem {
  id: number
  name: string
  slug: string
  articleCount?: number | null
}

const props = defineProps<{ type: 'tags' | 'categories'; items: TaxonomyItem[] }>()
const emit = defineEmits<{ (e: 'changed'): void }>()

const label = computed(() => (props.type === 'tags' ? '标签' : '分类'))

const name = ref('')
const slug = ref('')
const busy = ref(false)
const errorMsg = ref('')

const editingId = ref<number | null>(null)
const editName = ref('')
const editSlug = ref('')

function endpoint(id?: number): string {
  return `/api/admin/${props.type}${id ? `/${id}` : ''}`
}

async function create() {
  errorMsg.value = ''
  if (!name.value.trim()) {
    errorMsg.value = `请填写${label.value}名称`
    return
  }
  busy.value = true
  try {
    await $fetch(endpoint(), {
      method: 'POST',
      body: { name: name.value.trim(), slug: slug.value.trim() || undefined },
    })
    name.value = ''
    slug.value = ''
    emit('changed')
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '创建失败'
  } finally {
    busy.value = false
  }
}

function startEdit(item: TaxonomyItem) {
  editingId.value = item.id
  editName.value = item.name
  editSlug.value = item.slug
}

function cancelEdit() {
  editingId.value = null
}

async function saveEdit() {
  if (editingId.value == null) return
  busy.value = true
  errorMsg.value = ''
  try {
    await $fetch(endpoint(editingId.value), {
      method: 'PUT',
      body: { name: editName.value.trim(), slug: editSlug.value.trim() || undefined },
    })
    editingId.value = null
    emit('changed')
  } catch (e: any) {
    errorMsg.value = e?.data?.message || '保存失败'
  } finally {
    busy.value = false
  }
}

async function remove(item: TaxonomyItem) {
  if (!window.confirm(`确定删除${label.value}「${item.name}」吗？已关联的文章不会被删除。`)) return
  try {
    await $fetch(endpoint(item.id), { method: 'DELETE' })
    emit('changed')
  } catch (e: any) {
    window.alert(e?.data?.message || '删除失败')
  }
}

onMounted(() => {
  const onKey = (event: KeyboardEvent) => {
    if (event.key === 'Escape') cancelEdit()
  }
  window.addEventListener('keydown', onKey)
  onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
})
</script>

<template>
  <section class="card p-5">
    <div class="flex items-center justify-between">
      <h2 class="font-semibold">{{ label }}</h2>
      <span class="text-xs text-slate-400">{{ items.length }} 个</span>
    </div>

    <form class="mt-4 grid gap-2 sm:grid-cols-[1fr_1fr_auto]" @submit.prevent="create">
      <input v-model="name" class="input" :placeholder="`${label}名称`" maxlength="64">
      <input v-model="slug" class="input" placeholder="slug（可选）" maxlength="100">
      <button type="submit" class="btn btn-primary" :disabled="busy">新增</button>
    </form>
    <p v-if="errorMsg" class="mt-2 text-sm text-red-600 dark:text-red-400">{{ errorMsg }}</p>

    <ul class="mt-4 divide-y divide-slate-100 dark:divide-slate-800">
      <li v-for="item in items" :key="item.id" class="flex flex-wrap items-center gap-2 py-2.5">
        <template v-if="editingId === item.id">
          <input v-model="editName" class="input min-w-[120px] flex-1" maxlength="64">
          <input v-model="editSlug" class="input min-w-[100px] flex-1" maxlength="100">
          <button type="button" class="btn btn-primary px-3 py-1 text-xs" :disabled="busy" @click="saveEdit">保存</button>
          <button type="button" class="btn btn-secondary px-3 py-1 text-xs" @click="cancelEdit">取消</button>
        </template>
        <template v-else>
          <div class="min-w-0 flex-1">
            <p class="truncate text-sm font-medium text-slate-800 dark:text-slate-200">{{ item.name }}</p>
            <p class="truncate text-xs text-slate-400">/{{ item.slug }}</p>
          </div>
          <span class="badge bg-slate-100 text-slate-500 dark:bg-slate-800 dark:text-slate-400">{{ item.articleCount ?? 0 }}</span>
          <button type="button" class="rounded px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 dark:text-blue-400 dark:hover:bg-blue-500/10" @click="startEdit(item)">编辑</button>
          <button type="button" class="rounded px-2 py-1 text-xs text-red-600 hover:bg-red-50 dark:text-red-400 dark:hover:bg-red-500/10" @click="remove(item)">删除</button>
        </template>
      </li>
    </ul>
    <p v-if="!items.length" class="mt-4 text-sm text-slate-500">还没有{{ label }}，先在上面新增一个吧。</p>
  </section>
</template>
