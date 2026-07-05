const BASE = 'http://159.75.123.224:8080/api'
// const BASE = import.meta.env.VITE_API_BASE || 'http://159.75.123.224:8080/api'

let authRedirecting = false

export function clearAuth() {
  uni.removeStorageSync('mt_token')
  uni.removeStorageSync('mt_user')
}

export function redirectToLogin() {
  if (authRedirecting) return
  authRedirecting = true
  clearAuth()
  uni.reLaunch({
    url: '/pages/login/login',
    complete: () => {
      authRedirecting = false
    }
  })
}

export function isAuthRedirectError(err) {
  return !!(err && err.authRedirect)
}

/** 401 跳转登录时不弹 toast，其它错误照常提示 */
export function showApiError(err, fallback) {
  if (isAuthRedirectError(err)) return
  uni.showToast({ title: (err && err.message) || fallback, icon: 'none' })
}

function authRedirectError() {
  return Object.assign(new Error(''), { authRedirect: true })
}

export function request({ url, method = 'GET', data, auth = true }) {
  const token = auth ? uni.getStorageSync('mt_token') : ''
  if (auth && !token) {
    redirectToLogin()
    return Promise.reject(authRedirectError())
  }
  return new Promise((resolve, reject) => {
    uni.request({
      url: BASE + url,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: 'Bearer ' + token } : {})
      },
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data)
          return
        }
        if (res.statusCode === 401 && auth) {
          redirectToLogin()
          reject(authRedirectError())
          return
        }
        const body = res.data
        const msg = (body && body.message) || '请求失败 (' + res.statusCode + ')'
        reject(new Error(msg))
      },
      fail: (err) => reject(err)
    })
  })
}
