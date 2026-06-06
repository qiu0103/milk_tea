<template>
  <view class="page" v-if="order">
    <view class="card">
      <text class="row">订单号 {{ order.orderNo }}</text>
      <text v-if="order.branchName" class="row sub site">门店 {{ order.branchName }}</text>
      <text class="row">状态 {{ statusText }}</text>
      <text class="row strong">实付 ¥{{ displayPayable }}</text>
      <text class="row sub highlight" v-if="isPreparing(order.status) && order.estimatedPickupAt">
        预估取餐 {{ order.estimatedPickupAt }}
        <text v-if="order.estimatedWaitMinutes != null">（约 {{ order.estimatedWaitMinutes }} 分钟）</text>
      </text>
      <text v-if="isPickedUpLike(order.status)" class="row picked">
        已取餐
        <text v-if="order.pickedUpAt" class="sub-block">（{{ order.pickedUpAt }}）</text>
      </text>
    </view>

    <!-- 金额明细 -->
    <view class="card">
      <text class="h">金额明细</text>
      <view class="amount-row">
        <text>商品金额</text>
        <text>¥{{ displaySubtotal }}</text>
      </view>
      <view class="amount-row" v-if="isPending">
        <text>优惠券抵扣</text>
        <text class="discount">-¥{{ displayDiscount }}</text>
      </view>
      <view class="amount-row" v-else-if="hasCouponUsed">
        <text>优惠券抵扣</text>
        <text class="discount">-¥{{ displayDiscount }}</text>
      </view>
      <view class="amount-row payable-row">
        <text>实付金额</text>
        <text class="payable">¥{{ displayPayable }}</text>
      </view>
    </view>

    <!-- 待支付：优惠券选择 -->
    <view class="card coupon-card" v-if="isPending">
      <view
        class="coupon-entry"
        :class="{ disabled: couponPreviewLoading }"
        @click="openCouponPicker"
      >
        <text class="h">优惠券</text>
        <view class="coupon-right">
          <text v-if="couponPreviewLoading" class="coupon-hint">计算中…</text>
          <template v-else>
            <text v-if="selectedUserCouponId" class="coupon-selected">
              {{ selectedCouponTitle || '已选优惠券' }}
              <text class="coupon-deduct">-¥{{ displayDiscount }}</text>
            </text>
            <text v-else-if="availableCoupons.length" class="coupon-hint">不使用优惠券</text>
            <text v-else class="coupon-hint">暂无可用优惠券</text>
          </template>
          <text class="arrow">›</text>
        </view>
      </view>
    </view>

    <!-- 已支付：券信息只读 -->
    <view class="card" v-else-if="hasCouponUsed">
      <text class="h">优惠券</text>
      <text class="row sub">{{ order.selectedCouponTitle || '已使用优惠券' }}</text>
    </view>

    <view class="card">
      <text class="h">商品明细</text>
      <view v-for="it in order.items" :key="it.id" class="line">
        <view class="line-main">
          <text>{{ it.productNameSnapshot }} × {{ it.quantity }}</text>
          <text>¥{{ it.lineTotal }}</text>
        </view>
        <text v-if="optionsLine(it.optionsSnapshot)" class="line-opts">{{ optionsLine(it.optionsSnapshot) }}</text>
      </view>
    </view>

    <button
      v-if="isPending"
      type="primary"
      class="pay"
      :loading="paying || couponPreviewLoading"
      :disabled="couponPreviewLoading"
      @click="pay"
    >
      确认支付 ¥{{ displayPayable }}（模拟）
    </button>
    <button
      v-if="order.canCancelAfterPay"
      type="default"
      plain
      class="cancel-pay"
      hover-class="cancel-pay-hover"
      :loading="cancelling"
      @click="cancelAfterPay"
    >
      申请退单（限时）
    </button>
    <view v-else-if="isPreparing(order.status)" class="done">制作中，请到店取餐</view>
    <view v-else-if="order.status === 'USER_CANCELLED_AFTER_PAY'" class="cancelled">
      已退单（支付后限时）
      <text v-if="order.cancelledAt" class="sub-block">退单时间 {{ order.cancelledAt }}</text>
    </view>
    <view v-else-if="order.status === 'CANCELLED'" class="cancelled">订单已取消</view>

    <!-- 优惠券选择器 -->
    <view v-if="pickerVisible" class="picker-mask" @click="closeCouponPicker">
      <view class="picker-panel" @click.stop>
        <text class="picker-title">选择优惠券</text>
        <scroll-view scroll-y class="picker-list">
          <view
            class="picker-item"
            :class="{ active: selectedUserCouponId === null }"
            @click="selectCoupon(null)"
          >
            <text>不使用优惠券</text>
            <text v-if="selectedUserCouponId === null" class="check">✓</text>
          </view>
          <view
            v-for="c in availableCoupons"
            :key="c.id"
            class="picker-item"
            :class="{ active: selectedUserCouponId === c.id }"
            @click="selectCoupon(c.id)"
          >
            <view class="picker-item-main">
              <text class="picker-coupon-title">{{ c.title }}</text>
              <text class="picker-coupon-meta">减 ¥{{ c.deductAmount }} · 至 {{ c.validUntil }}</text>
            </view>
            <text v-if="selectedUserCouponId === c.id" class="check">✓</text>
          </view>
        </scroll-view>
        <button class="picker-close" @click="closeCouponPicker">关闭</button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { request, showApiError } from '../../utils/request'
import { formatOrderDetail } from '../../utils/datetime'

const order = ref(null)
const paying = ref(false)
const cancelling = ref(false)
const couponPreviewLoading = ref(false)
const pickerVisible = ref(false)

/** 当前选中用户券（null = 不使用）；切换后由预览接口更新 pricing */
const selectedUserCouponId = ref(null)
const selectedCouponTitle = ref(null)
const pricing = ref({ subtotalAmount: 0, couponDiscount: 0, payableAmount: 0 })
const availableCoupons = ref([])

let oid = 0

const isPending = computed(() => order.value?.status === 'PENDING_PAYMENT')

const hasCouponUsed = computed(() => {
  const d = Number(order.value?.couponDiscount || 0)
  return d > 0 || !!order.value?.selectedUserCouponId
})

const displaySubtotal = computed(() => fmtMoney(pricing.value.subtotalAmount ?? order.value?.subtotalAmount))
const displayDiscount = computed(() => fmtMoney(pricing.value.couponDiscount ?? order.value?.couponDiscount))
const displayPayable = computed(() => fmtMoney(pricing.value.payableAmount ?? order.value?.payableAmount))

function fmtMoney(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

function isPreparing(s) {
  return s === 'PREPARING'
}

function isPickedUpLike(s) {
  return s === 'PICKED_UP' || s === 'PAID'
}

const statusText = computed(() => {
  if (!order.value) return ''
  const s = order.value.status
  if (isPreparing(s)) return '制作中'
  if (isPickedUpLike(s)) return '已取餐'
  if (s === 'USER_CANCELLED_AFTER_PAY') return '已退单'
  if (s === 'CANCELLED') return '已取消'
  return '待支付'
})

function optionsLine(snapshot) {
  if (!snapshot) return ''
  try {
    const arr = typeof snapshot === 'string' ? JSON.parse(snapshot) : snapshot
    if (!Array.isArray(arr) || !arr.length) return ''
    return arr.map((x) => `${x.groupName || ''}：${x.valueLabel || ''}`).join(' · ')
  } catch {
    return ''
  }
}

function applyOrderDetail(raw) {
  order.value = formatOrderDetail(raw)
  if (raw.status === 'PENDING_PAYMENT') {
    selectedUserCouponId.value = raw.selectedUserCouponId ?? null
    selectedCouponTitle.value = raw.selectedCouponTitle ?? null
    availableCoupons.value = raw.availableCoupons || []
    pricing.value = {
      subtotalAmount: raw.subtotalAmount,
      couponDiscount: raw.couponDiscount ?? 0,
      payableAmount: raw.payableAmount ?? raw.subtotalAmount
    }
  } else {
    pricing.value = {
      subtotalAmount: raw.subtotalAmount,
      couponDiscount: raw.couponDiscount ?? 0,
      payableAmount: raw.payableAmount ?? raw.totalAmount
    }
  }
}

onLoad(async (q) => {
  oid = Number(q.id || 0)
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  await load()
})

// 待支付页不轮询订单详情；仅在 onLoad / 支付成功 / 退单后 load，切换券走 coupon-preview
onShow(() => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
  }
})

async function load() {
  try {
    applyOrderDetail(await request({ url: '/orders/' + oid }))
  } catch (e) {
    showApiError(e, '加载失败')
  }
}

function openCouponPicker() {
  if (couponPreviewLoading.value) return
  pickerVisible.value = true
}

function closeCouponPicker() {
  pickerVisible.value = false
}

async function selectCoupon(userCouponId) {
  if (couponPreviewLoading.value) return
  couponPreviewLoading.value = true
  try {
    const preview = await request({
      url: '/orders/' + oid + '/coupon-preview',
      method: 'POST',
      data: { userCouponId }
    })
    selectedUserCouponId.value = preview.selectedUserCouponId ?? null
    selectedCouponTitle.value = preview.selectedCouponTitle ?? null
    pricing.value = {
      subtotalAmount: preview.subtotalAmount,
      couponDiscount: preview.couponDiscount,
      payableAmount: preview.payableAmount
    }
    closeCouponPicker()
  } catch (e) {
    showApiError(e, '优惠券不可用')
  } finally {
    couponPreviewLoading.value = false
  }
}

async function pay() {
  paying.value = true
  try {
    await request({
      url: '/orders/' + oid + '/pay',
      method: 'POST',
      data: { userCouponId: selectedUserCouponId.value }
    })
    await load()
    uni.showToast({ title: '支付成功', icon: 'success' })
  } catch (e) {
    showApiError(e, '支付失败')
  } finally {
    paying.value = false
  }
}

async function cancelAfterPay() {
  uni.showModal({
    title: '确认退单',
    content: '支付后限时内退单，商品将回到购物车（模拟退款即时到账）',
    success: async (res) => {
      if (!res.confirm) return
      cancelling.value = true
      try {
        await request({ url: '/orders/' + oid + '/cancel-after-pay', method: 'POST' })
        await load()
        uni.showToast({ title: '退单成功', icon: 'success' })
      } catch (e) {
        showApiError(e, '退单失败')
      } finally {
        cancelling.value = false
      }
    }
  })
}
</script>

<style scoped>
.page {
  padding: 24rpx;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
}
.row {
  display: block;
  font-size: 28rpx;
  margin-bottom: 12rpx;
  color: #333;
}
.strong {
  font-weight: 700;
  font-size: 32rpx;
  color: #c97a3c;
}
.sub {
  color: #888;
  font-size: 24rpx;
}
.h {
  font-weight: 600;
  display: block;
  margin-bottom: 16rpx;
}
.amount-row {
  display: flex;
  justify-content: space-between;
  font-size: 26rpx;
  color: #555;
  margin-bottom: 12rpx;
}
.discount {
  color: #52c41a;
}
.payable-row {
  margin-top: 8rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0f0f0;
}
.payable {
  font-weight: 700;
  font-size: 30rpx;
  color: #c97a3c;
}
.coupon-card {
  padding: 0;
}
.coupon-entry {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 28rpx;
}
.coupon-entry.disabled {
  opacity: 0.6;
}
.coupon-right {
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex: 1;
  justify-content: flex-end;
  margin-left: 24rpx;
}
.coupon-selected {
  font-size: 26rpx;
  color: #333;
  text-align: right;
}
.coupon-deduct {
  color: #52c41a;
  margin-left: 8rpx;
}
.coupon-hint {
  font-size: 26rpx;
  color: #999;
}
.arrow {
  font-size: 32rpx;
  color: #ccc;
  margin-left: 8rpx;
}
.line {
  margin-bottom: 16rpx;
}
.line-main {
  display: flex;
  justify-content: space-between;
  font-size: 26rpx;
  color: #555;
}
.line-opts {
  display: block;
  font-size: 24rpx;
  color: #888;
  margin-top: 6rpx;
  line-height: 1.5;
}
.pay {
  margin-top: 32rpx;
  border-radius: 999rpx;
}
.done {
  text-align: center;
  margin-top: 32rpx;
  color: #52c41a;
  font-size: 30rpx;
}
.cancelled {
  text-align: center;
  margin-top: 32rpx;
  color: #8c8c8c;
  font-size: 30rpx;
}
.sub-block {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #aaa;
}
.cancel-pay {
  margin-top: 40rpx;
  max-width: 420rpx;
  margin-left: auto;
  margin-right: auto;
  padding: 0 20rpx;
  height: auto;
  min-height: 64rpx;
  line-height: 64rpx;
  font-size: 26rpx;
  font-weight: 400;
  color: #8c8c8c !important;
  border-color: #d9d9d9 !important;
  background-color: transparent !important;
  border-radius: 8rpx;
}
.cancel-pay-hover {
  opacity: 0.75;
}
.highlight {
  color: #c97a3c;
  font-size: 26rpx;
}
.picked {
  color: #52c41a;
  font-weight: 600;
}
.picker-mask {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 100;
  display: flex;
  align-items: flex-end;
}
.picker-panel {
  width: 100%;
  background: #fff;
  border-radius: 24rpx 24rpx 0 0;
  padding: 32rpx 24rpx;
  max-height: 70vh;
  display: flex;
  flex-direction: column;
}
.picker-title {
  font-size: 30rpx;
  font-weight: 600;
  text-align: center;
  margin-bottom: 24rpx;
}
.picker-list {
  flex: 1;
  max-height: 50vh;
}
.picker-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24rpx 16rpx;
  border-bottom: 1rpx solid #f5f5f5;
}
.picker-item.active {
  background: #fff7e6;
}
.picker-item-main {
  flex: 1;
}
.picker-coupon-title {
  display: block;
  font-size: 28rpx;
  color: #333;
}
.picker-coupon-meta {
  display: block;
  font-size: 24rpx;
  color: #999;
  margin-top: 6rpx;
}
.check {
  color: #c97a3c;
  font-weight: 700;
  margin-left: 16rpx;
}
.picker-close {
  margin-top: 24rpx;
  border-radius: 999rpx;
  font-size: 28rpx;
}
</style>
