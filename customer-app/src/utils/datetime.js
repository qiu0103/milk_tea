const LOCAL_DT =
  /^(\d{4})-(\d{2})-(\d{2}) (\d{2}):(\d{2})(?::(\d{2}))?(?:\.(\d{1,9}))?$/

const DT_PREFIX = /^(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2})/

/** 显示为 yyyy-MM-dd HH:mm，例如 2026-05-31 16:44 */
export function formatDateTime(value) {
  if (value == null || value === '') return ''
  const s = String(value).trim()
  const local = LOCAL_DT.exec(s)
  if (local) {
    const [, y, mo, d, h, mi] = local
    return `${y}-${mo}-${d} ${h}:${mi}`
  }
  const hasExplicitZone = /[zZ]$|[+-]\d{2}:\d{2}$/.test(s)
  const prefix = DT_PREFIX.exec(s)
  if (prefix && !hasExplicitZone) return `${prefix[1]} ${prefix[2]}`
  const normalized = s.includes(' ') && !s.includes('T') ? s.replace(' ', 'T') : s
  const parsed = new Date(normalized)
  if (Number.isNaN(parsed.getTime())) return s
  const y = parsed.getFullYear()
  const mo = String(parsed.getMonth() + 1).padStart(2, '0')
  const day = String(parsed.getDate()).padStart(2, '0')
  const h = String(parsed.getHours()).padStart(2, '0')
  const mi = String(parsed.getMinutes()).padStart(2, '0')
  return `${y}-${mo}-${day} ${h}:${mi}`
}

/** 仅日期 yyyy-MM-dd */
export function formatDate(value) {
  if (value == null || value === '') return ''
  const s = String(value).trim()
  if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s
  const dt = formatDateTime(value)
  return dt.length >= 10 ? dt.slice(0, 10) : s
}

export function formatOrderListItem(order) {
  if (!order) return order
  return {
    ...order,
    createdAt: formatDateTime(order.createdAt),
    estimatedPickupAt: order.estimatedPickupAt
      ? formatDateTime(order.estimatedPickupAt)
      : order.estimatedPickupAt
  }
}

export function formatOrderDetail(order) {
  if (!order) return order
  return {
    ...order,
    paidAt: order.paidAt ? formatDateTime(order.paidAt) : order.paidAt,
    estimatedPickupAt: order.estimatedPickupAt
      ? formatDateTime(order.estimatedPickupAt)
      : order.estimatedPickupAt,
    refundableUntil: order.refundableUntil
      ? formatDateTime(order.refundableUntil)
      : order.refundableUntil,
    pickedUpAt: order.pickedUpAt ? formatDateTime(order.pickedUpAt) : order.pickedUpAt,
    cancelledAt: order.cancelledAt ? formatDateTime(order.cancelledAt) : order.cancelledAt
  }
}

export function formatPointLogRow(row) {
  if (!row) return row
  return { ...row, createdAt: formatDateTime(row.createdAt) }
}

export function formatExchangeRow(row) {
  if (!row) return row
  return { ...row, createdAt: formatDateTime(row.createdAt) }
}

export function formatMyCouponRow(row) {
  if (!row) return row
  return {
    ...row,
    validUntil: formatDate(row.validUntil),
    obtainedAt: formatDateTime(row.obtainedAt)
  }
}

export function formatExchangeableCoupon(coupon) {
  if (!coupon) return coupon
  return { ...coupon, validUntil: formatDate(coupon.validUntil) }
}
