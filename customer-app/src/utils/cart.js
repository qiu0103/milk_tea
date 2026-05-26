import { request } from './request'
import { getBranchId } from './branch'

/** 处理 branchQ 逻辑。 */
function branchQ() {
  const bid = getBranchId()
  if (!bid) return ''
  return 'branchId=' + encodeURIComponent(bid)
}

/** GET /cart */
export async function fetchCart() {
  const q = branchQ()
  return request({ url: q ? '/cart?' + q : '/cart' })
}

/** 添加购物车条目。 */
export async function addCartItem(body) {
  const bid = getBranchId()
  return request({
    url: '/cart/items',
    method: 'POST',
    data: { ...body, branchId: Number(bid) }
  })
}

/** 更新购物车条目qty。 */
export async function updateCartItemQty(id, quantity) {
  const q = branchQ()
  const base = `/cart/items/${id}`
  return request({
    url: q ? base + '?' + q : base,
    method: 'PATCH',
    data: { quantity }
  })
}

/** 移除购物车条目。 */
export async function removeCartItem(id) {
  const q = branchQ()
  const base = `/cart/items/${id}`
  return request({ url: q ? base + '?' + q : base, method: 'DELETE' })
}

/** 处理 cartTotalAmount 逻辑。 */
export function cartTotalAmount(lines) {
  let sum = 0
  for (const it of lines || []) {
    const u = Number(it.unitPrice)
    const q = Number(it.quantity)
    if (!Number.isFinite(u) || !Number.isFinite(q)) continue
    sum += u * q
  }
  return Math.round(sum * 100) / 100
}

/** 处理 cartItemCount 逻辑。 */
export function cartItemCount(lines) {
  return (lines || []).reduce((n, it) => n + Number(it.quantity || 0), 0)
}
