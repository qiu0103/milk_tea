const BASE = import.meta.env.VITE_API_BASE || 'http://127.0.0.1:8080/api'
//const BASE = import.meta.env.VITE_API_BASE || 'http://127.0.0.1:8080/api'

export function request({ url, method = 'GET', data, auth = true }) {
  const token = auth ? uni.getStorageSync('mt_token') : ''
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
        const body = res.data
        const msg = (body && body.message) || '请求失败 (' + res.statusCode + ')'
        reject(new Error(msg))
      },
      fail: (err) => reject(err)
    })
  })
}

export function clearAuth() {
  uni.removeStorageSync('mt_token')
  uni.removeStorageSync('mt_user')
}
