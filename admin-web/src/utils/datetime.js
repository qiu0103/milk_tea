const LOCAL_DT =
  /^(\d{4})-(\d{2})-(\d{2}) (\d{2}):(\d{2})(?::(\d{2}))?(?:\.(\d{1,9}))?$/

/** 显示为 yyyy-MM-dd HH:mm，例如 2026-05-31 16:44 */
export function formatDateTime(value) {
  if (value == null || value === '') return ''
  const s = String(value).trim()
  const local = LOCAL_DT.exec(s)
  if (local) {
    const [, y, mo, d, h, mi] = local
    return `${y}-${mo}-${d} ${h}:${mi}`
  }
  const normalized = s.includes(' ') && !s.includes('T') ? s.replace(' ', 'T') : s
  const parsed = new Date(normalized)
  if (Number.isNaN(parsed.getTime())) return s
  const y = parsed.getFullYear()
  const mo = String(parsed.getMonth() + 1).padStart(2, '0')
  const day = String(parsed.getDate()).padStart(2, '0')
  const h = String(parsed.getHours()).padStart(2, '0')
  const mi = String(parsed.getMinutes()).padStart(2, '0')
  return `${y}-${mo}-${day} ${h}:${mi}`
}

/** 仅日期 yyyy-MM-dd */
export function formatDate(value) {
  if (value == null || value === '') return ''
  const s = String(value).trim()
  if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s
  const dt = formatDateTime(value)
  return dt.length >= 10 ? dt.slice(0, 10) : s
}
