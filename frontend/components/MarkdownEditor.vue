<script setup lang="ts">
const props = defineProps<{ modelValue: string; placeholder?: string }>()
const emit = defineEmits<{ (e: 'update:modelValue', value: string): void }>()

const textarea = ref<HTMLTextAreaElement | null>(null)
const mode = ref<'edit' | 'split' | 'preview'>('split')

const rendered = computed(() => renderMarkdown(props.modelValue).html)

function update(value: string) {
  emit('update:modelValue', value)
}

function onInput(event: Event) {
  update((event.target as HTMLTextAreaElement).value)
}

function wrapSelection(before: string, after: string, placeholder: string) {
  const el = textarea.value
  if (!el) {
    update(props.modelValue + before + placeholder + after)
    return
  }
  const start = el.selectionStart
  const end = el.selectionEnd
  const selected = props.modelValue.slice(start, end) || placeholder
  const next = props.modelValue.slice(0, start) + before + selected + after + props.modelValue.slice(end)
  update(next)
  nextTick(() => {
    el.focus()
    el.setSelectionRange(start + before.length, start + before.length + selected.length)
  })
}

function insertBlock(before: string, after: string, placeholder: string) {
  const el = textarea.value
  if (!el) {
    update(props.modelValue + '\n' + before + placeholder + after)
    return
  }
  const start = el.selectionStart
  const end = el.selectionEnd
  const selected = props.modelValue.slice(start, end) || placeholder
  const leadingNewline = start > 0 && props.modelValue[start - 1] !== '\n' ? '\n' : ''
  const insert = leadingNewline + before + selected + after
  const next = props.modelValue.slice(0, start) + insert + props.modelValue.slice(end)
  update(next)
  const cursor = start + leadingNewline.length + before.length
  nextTick(() => {
    el.focus()
    el.setSelectionRange(cursor, cursor + selected.length)
  })
}

function prefixSelectedLines(prefix: string) {
  const el = textarea.value
  if (!el) {
    update(props.modelValue + '\n' + prefix)
    return
  }
  const start = el.selectionStart
  const end = el.selectionEnd
  const lineStart = props.modelValue.lastIndexOf('\n', start - 1) + 1
  let lineEnd = props.modelValue.indexOf('\n', end)
  if (lineEnd === -1) lineEnd = props.modelValue.length
  const block = props.modelValue.slice(lineStart, lineEnd)
  const updated = block.split('\n').map(line => prefix + line).join('\n')
  const next = props.modelValue.slice(0, lineStart) + updated + props.modelValue.slice(lineEnd)
  update(next)
  nextTick(() => {
    el.focus()
    el.setSelectionRange(lineStart, lineStart + updated.length)
  })
}

const tools = [
  { label: 'H2', title: '二级标题', run: () => prefixSelectedLines('## ') },
  { label: 'H3', title: '三级标题', run: () => prefixSelectedLines('### ') },
  { label: 'B', title: '粗体', run: () => wrapSelection('**', '**', '粗体文字') },
  { label: 'I', title: '斜体', run: () => wrapSelection('*', '*', '斜体文字') },
  { label: '代码', title: '行内代码', run: () => wrapSelection('`', '`', 'code') },
  { label: '代码块', title: '代码块', run: () => insertBlock('```\n', '\n```', 'code') },
  { label: '引用', title: '引用', run: () => prefixSelectedLines('> ') },
  { label: '列表', title: '无序列表', run: () => prefixSelectedLines('- ') },
  { label: '链接', title: '链接', run: () => wrapSelection('[', '](https://)', '链接文字') },
  { label: '图片', title: '图片', run: () => wrapSelection('![', '](https://)', '图片描述') },
]

const modes = [
  { value: 'edit' as const, label: '编辑' },
  { value: 'split' as const, label: '分栏' },
  { value: 'preview' as const, label: '预览' },
]
</script>

<template>
  <div class="overflow-hidden rounded-xl border border-slate-300 dark:border-slate-700">
    <div class="flex flex-wrap items-center gap-1 border-b border-slate-200 bg-slate-50 px-2 py-1.5 dark:border-slate-800 dark:bg-slate-900">
      <button
        v-for="tool in tools"
        :key="tool.label"
        type="button"
        :title="tool.title"
        class="rounded px-2 py-1 text-xs text-slate-600 transition hover:bg-slate-200 dark:text-slate-300 dark:hover:bg-slate-700"
        @click="tool.run()"
      >
        {{ tool.label }}
      </button>

      <div class="ml-auto flex items-center gap-0.5 rounded-lg bg-slate-200/70 p-0.5 dark:bg-slate-800">
        <button
          v-for="m in modes"
          :key="m.value"
          type="button"
          class="rounded-md px-2.5 py-1 text-xs transition"
          :class="mode === m.value ? 'bg-white font-medium text-slate-900 shadow-sm dark:bg-slate-700 dark:text-slate-100' : 'text-slate-500 dark:text-slate-400'"
          @click="mode = m.value"
        >
          {{ m.label }}
        </button>
      </div>
    </div>

    <div class="grid" :class="mode === 'split' ? 'md:grid-cols-2' : ''">
      <textarea
        v-if="mode !== 'preview'"
        ref="textarea"
        :value="modelValue"
        class="min-h-[420px] w-full resize-y border-0 bg-white p-4 font-mono text-sm leading-relaxed text-slate-800 outline-none placeholder:text-slate-400 dark:bg-slate-900 dark:text-slate-200 dark:placeholder:text-slate-500"
        :placeholder="placeholder || '用 Markdown 写点什么…'"
        spellcheck="false"
        @input="onInput"
      />

      <div
        v-if="mode !== 'edit'"
        class="article-prose min-h-[420px] max-h-[70vh] overflow-y-auto p-4 md:border-l md:border-slate-200 dark:md:border-slate-800"
        v-html="rendered"
      />
    </div>
  </div>
</template>
