import { request } from './request'

/**
 * 异步查询赠券弹窗（静默失败，不阻塞首页加载）。
 */
export async function tryShowPromoPopup(onShow) {
  const token = uni.getStorageSync('mt_token')
  if (!token) return
  try {
    const data = await request({ url: '/customer/promo/popup' })
    if (data?.show) {
      onShow(data)
    }
  } catch {
    // 频控/无资格时静默，不打扰用户
  }
}

/** 关闭弹窗审计（频控已在 popup 查询时写入） */
export async function dismissPromo(campaign) {
  try {
    await request({
      method: 'POST',
      url: '/customer/promo/dismiss',
      data: { campaign }
    })
  } catch {
    // 审计失败不影响关闭 UI
  }
}

export async function claimPromo(campaign) {
  return request({
    method: 'POST',
    url: '/customer/promo/claim',
    data: { campaign }
  })
}

export function campaignLabel(campaign) {
  if (campaign === 'NEW_USER') return '新人专享'
  if (campaign === 'RETURN_USER') return '欢迎回来'
  return '限时福利'
}
