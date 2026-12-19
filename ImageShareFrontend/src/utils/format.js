const FILE_BASE_URL = import.meta.env.VITE_FILE_BASE_URL || 'http://localhost:8080'

function pad(value) {
  return String(value).padStart(2, '0')
}

export function resolveFileUrl(url) {
  if (!url) return ''
  if (/^(https?:)?\/\//i.test(url) || url.startsWith('data:') || url.startsWith('blob:')) {
    return url
  }
  return `${FILE_BASE_URL}${url.startsWith('/') ? '' : '/'}${url}`
}

export function formatDate(value) {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function formatDateTime(value) {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return `${formatDate(date)} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatMonth(value) {
  if (!value) return '--'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}`
}

// 将 Date 转为接口要求的 ISO 8601 带时区格式，例如 2025-03-20T18:00:00+08:00
export function toIsoWithOffset(value) {
  if (!value) return null
  const date = value instanceof Date ? value : new Date(value)
  if (Number.isNaN(date.getTime())) return null
  const offsetMinutes = -date.getTimezoneOffset()
  const sign = offsetMinutes >= 0 ? '+' : '-'
  const absOffset = Math.abs(offsetMinutes)
  const offsetHours = pad(Math.floor(absOffset / 60))
  const offsetRest = pad(absOffset % 60)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}${sign}${offsetHours}:${offsetRest}`
}

export const IMAGE_STATUS_TEXT = {
  pending: '待标注',
  assigned: '已分配',
  annotated: '已标注',
  expired: '已过期',
  done: '已完成',
}

export function imageStatusText(status) {
  return IMAGE_STATUS_TEXT[status] || status || '--'
}
