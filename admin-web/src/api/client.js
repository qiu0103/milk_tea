import axios from 'axios'
import { ElMessage } from 'element-plus'

const baseURL = import.meta.env.VITE_API_BASE || '/api'

const api = axios.create({
  baseURL,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

let onUnauthorized = null
let authRedirecting = false

export function setupApiAuth(handler) {
  onUnauthorized = handler
}

export function isAuthRedirectError(err) {
  return !!(err && err.authRedirect)
}

/** 401 跳转登录时不弹 toast，其它错误照常提示 */
export function reportApiError(err, fallback = '请求失败') {
  if (isAuthRedirectError(err)) return
  ElMessage.error(err?.message || fallback)
}

function authRedirectError() {
  return Object.assign(new Error(''), { authRedirect: true, status: 401 })
}

api.interceptors.response.use(
  (res) => res,
  (err) => {
    const status = err.response?.status
    const isLoginRequest = String(err.config?.url || '').includes('/auth/login')

    if (status === 401 && !isLoginRequest) {
      if (!authRedirecting) {
        authRedirecting = true
        Promise.resolve(onUnauthorized?.()).finally(() => {
          setTimeout(() => {
            authRedirecting = false
          }, 300)
        })
      }
      return Promise.reject(authRedirectError())
    }

    const msg =
      err.response?.data?.message ||
      err.message ||
      '请求失败'
    const e = new Error(msg)
    e.status = status
    e.code = err.response?.data?.code
    return Promise.reject(e)
  }
)

export default api

function getErrorMessage(err) {
  if (isAuthRedirectError(err)) return ''
  return err.response?.data?.message || err.message || '请求失败'
}

export { getErrorMessage }
