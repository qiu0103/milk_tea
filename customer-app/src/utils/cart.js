import { request } from './request'

/** GET /cart */
export async function fetchCart() {
  return request({ url: '/cart' })
}

export async function addCartItem(body) {
  return request({ url: '/cart/items', method: 'POST', data: body })
}

export async function updateCartItemQty(id, quantity) {
  return request({ url: '/cart/items/' + id, method: 'PATCH', data: { quantity } })
}

export async function removeCartItem(id) {
  return request({ url: '/cart/items/' + id, method: 'DELETE' })
}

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

export function cartItemCount(lines) {
  return (lines || []).reduce((n, it) => n + Number(it.quantity || 0), 0)
}
