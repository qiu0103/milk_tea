/** 与后端 API 前缀一致；构建时可通过 VITE_API_BASE 覆盖。H5 开发默认走 Vite 同源代理。 */
export const API_BASE = import.meta.env.VITE_API_BASE || '/api'

/** 去掉 /api 后缀，用于拼接 /uploads 等静态资源路径。 */
export function apiOrigin() {
  const base = String(API_BASE || '').trim()
  if (!base || base === '/api') return ''
  // 绝对地址：http://host:8080/api → http://host:8080
  if (/^https?:\/\//i.test(base)) {
    return base.replace(/\/?api\/?$/i, '') || ''
  }
  // 其它相对前缀（少见）也去掉末尾 /api
  return base.replace(/\/?api\/?$/i, '') || ''
}
