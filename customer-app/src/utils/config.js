/** 与后端 API 前缀一致；构建时可通过 VITE_API_BASE 覆盖。 */
export const API_BASE = import.meta.env.VITE_API_BASE || 'http://127.0.0.1:8080/api'

/** 去掉 /api 后缀，用于拼接 /uploads 等静态资源路径。 */
export function apiOrigin() {
  return API_BASE.replace(/\/?api\/?$/i, '') || ''
}
