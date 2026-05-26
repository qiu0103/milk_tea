import axios from 'axios'

const baseURL = import.meta.env.VITE_API_BASE || '/api'

const api = axios.create({
  baseURL,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

api.interceptors.response.use(
  (res) => res,
  (err) => {
    const msg =
      err.response?.data?.message ||
      err.message ||
      '请求失败'
    const e = new Error(msg)
    e.status = err.response?.status
    e.code = err.response?.data?.code
    return Promise.reject(e)
  }
)

export default api

/** 获取错误message。 */
function getErrorMessage(err) {
  return err.response?.data?.message || err.message || '请求失败'
}

export { getErrorMessage }
