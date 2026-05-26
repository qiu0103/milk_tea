import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../api/client'

/** 后端角色：{@code ADMIN_HQ} 总部；{@code ADMIN_BRANCH} 网点；历史库可能仍为 {@code ADMIN}。 */
function isHeadquartersRole(role) {
  return role === 'ADMIN_HQ' || role === 'ADMIN'
}

/** 判断是否门店员工角色。 */
function isBranchStaffRole(role) {
  return role === 'ADMIN_BRANCH'
}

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

  const role = computed(() => user.value?.role || '')
  const isAdmin = computed(() => isHeadquartersRole(role.value) || isBranchStaffRole(role.value))
  const isHeadquarters = computed(() => isHeadquartersRole(role.value))
  const isBranchStaff = computed(() => isBranchStaffRole(role.value))
  const branchId = computed(() => user.value?.branchId ?? null)

  /** 处理 login 逻辑。 */
  async function login(username, password) {
    const { data } = await api.post('/auth/login', { username, password })
    const r = data.user.role
    if (!isHeadquartersRole(r) && !isBranchStaffRole(r)) {
      throw new Error('请使用后台账号（总部或网点）登录')
    }
    token.value = data.token
    user.value = data.user
    localStorage.setItem('mt_admin_token', data.token)
    localStorage.setItem('mt_admin_user', JSON.stringify(data.user))
    api.defaults.headers.common.Authorization = `Bearer ${data.token}`
  }

  /** 处理 logout 逻辑。 */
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

  return { token, user, role, isAdmin, isHeadquarters, isBranchStaff, branchId, login, logout }
})
