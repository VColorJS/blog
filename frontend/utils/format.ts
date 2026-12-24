const TZ = 'Asia/Shanghai'

function dateParts(iso: string): { y: string; m: string; d: string; hh: string; mm: string } | null {
  const date = new Date(iso)
  if (Number.isNaN(date.getTime())) return null
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: TZ,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).formatToParts(date)
  const get = (type: string) => parts.find(p => p.type === type)?.value ?? ''
  const hour = get('hour') === '24' ? '00' : get('hour')
  return { y: get('year'), m: get('month'), d: get('day'), hh: hour, mm: get('minute') }
}

/** Formats an ISO timestamp as YYYY-MM-DD in Asia/Shanghai (stable for SSR + hydration). */
export function formatDate(iso?: string | null): string {
  if (!iso) return ''
  const p = dateParts(iso)
  return p ? `${p.y}-${p.m}-${p.d}` : ''
}

export function formatDateTime(iso?: string | null): string {
  if (!iso) return ''
  const p = dateParts(iso)
  return p ? `${p.y}-${p.m}-${p.d} ${p.hh}:${p.mm}` : ''
}

export function formatDateTimeShort(iso?: string | null): string {
  if (!iso) return ''
  const p = dateParts(iso)
  return p ? `${p.m}-${p.d} ${p.hh}:${p.mm}` : ''
}

/** Rough reading time estimate in minutes (works for mixed Chinese/English text). */
export function readingMinutes(text?: string | null): number {
  if (!text) return 1
  const cjk = (text.match(/[\u4e00-\u9fff]/g) ?? []).length
  const words = (text.replace(/[\u4e00-\u9fff]/g, ' ').match(/\b\w+\b/g) ?? []).length
  return Math.max(1, Math.round((cjk + words * 1.5) / 350))
}

export function statusLabel(status?: string | null): string {
  switch (status) {
    case 'PUBLISHED':
      return '已发布'
    case 'SCHEDULED':
      return '定时发布'
    case 'DRAFT':
      return '草稿'
    default:
      return status ?? ''
  }
}

/** Convert an ISO instant to a value usable by <input type="datetime-local"> (browser local time). */
export function toDateTimeLocal(iso?: string | null): string {
  if (!iso) return ''
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Convert a datetime-local value (browser local time) to a UTC ISO string. */
export function fromDateTimeLocal(value?: string | null): string | null {
  if (!value) return null
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return null
  return d.toISOString()
}
