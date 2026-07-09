import { apiOrigin, API_BASE } from './config'

/**
 * 将后台返回的相对路径（如 /uploads/xxx.jpg）补全为可加载 URL；已是 http(s) 则原样返回。
 */
export function resolveMediaUrl(url, fallback) {
  if (!url) return fallback
  if (url.startsWith('http://') || url.startsWith('https://')) return url
  if (url.startsWith('/')) {
    const origin = apiOrigin()
    return (origin || '') + url
  }
  return url
}

export { API_BASE }
