const KEY_ID = 'mt_branch_id'
const KEY_NAME = 'mt_branch_name'

export function getBranchId() {
  const v = uni.getStorageSync(KEY_ID)
  if (v === null || v === undefined || v === '') return ''
  return String(v)
}

export function getBranchName() {
  return uni.getStorageSync(KEY_NAME) || ''
}

export function setBranch(id, name) {
  uni.setStorageSync(KEY_ID, String(id))
  uni.setStorageSync(KEY_NAME, name || '')
}

export function clearBranch() {
  uni.removeStorageSync(KEY_ID)
  uni.removeStorageSync(KEY_NAME)
}
