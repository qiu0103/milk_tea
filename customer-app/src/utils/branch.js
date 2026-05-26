const KEY_ID = 'mt_branch_id'
const KEY_NAME = 'mt_branch_name'

/** 获取门店ID。 */
export function getBranchId() {
  const v = uni.getStorageSync(KEY_ID)
  if (v === null || v === undefined || v === '') return ''
  return String(v)
}

/** 获取门店名称。 */
export function getBranchName() {
  return uni.getStorageSync(KEY_NAME) || ''
}

/** 设置门店。 */
export function setBranch(id, name) {
  uni.setStorageSync(KEY_ID, String(id))
  uni.setStorageSync(KEY_NAME, name || '')
}

/** 清理门店。 */
export function clearBranch() {
  uni.removeStorageSync(KEY_ID)
  uni.removeStorageSync(KEY_NAME)
}
