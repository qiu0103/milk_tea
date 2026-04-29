import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../api/client'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('mt_admin_token') || '')
  const user = ref(null)

  if (localStorage.getItem('mt_admin_user')) {
    try {
      user.value = JSON.parse(localStorage.getItem('mt_admin_user'))
    } catch {
      user.value = null
    }
  }

  const isAdmin = computed(() => user.value?.role === 'ADMIN')

  async function login(username, password) {
    const { data } = await api.post('/auth/login', { username, password })
    if (data.user.role !== 'ADMIN') {
      throw new Error('非管理员账号，请使用后台账号登录')
    }
    token.value = data.token
    user.value = data.user
    localStorage.setItem('mt_admin_token', data.token)
    localStorage.setItem('mt_admin_user', JSON.stringify(data.user))
    api.defaults.headers.common.Authorization = `Bearer ${data.token}`
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('mt_admin_token')
    localStorage.removeItem('mt_admin_user')
    delete api.defaults.headers.common.Authorization
  }

  if (token.value) {
    api.defaults.headers.common.Authorization = `Bearer ${token.value}`
  }

  return { token, user, isAdmin, login, logout }
})
