const BASE = import.meta.env.VITE_API_BASE || 'http://159.75.123.224:8080/api'

/**
 * 将后台返回的相对路径（如 /uploads/xxx.jpg）补全为可加载 URL；已是 http(s) 则原样返回。
 */
export function resolveMediaUrl(url, fallback) {
  if (!url) return fallback
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  if (url.startsWith('/')) {
    const origin = BASE.replace(/\/?api\/?$/i, '') || ''
    return origin + url
  }
  return url
}
