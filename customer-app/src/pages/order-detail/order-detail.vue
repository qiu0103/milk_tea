<template>
  <view class="page" v-if="order">
    <view class="card">
      <text class="row">订单号 {{ order.orderNo }}</text>
      <text v-if="order.branchName" class="row sub site">门店 {{ order.branchName }}</text>
      <text class="row">状态 {{ statusText }}</text>
      <text class="row strong">应付 ¥{{ order.totalAmount }}</text>
      <text class="row sub" v-if="order.paidAt">支付时间 {{ order.paidAt }}</text>
      <text class="row sub highlight" v-if="isPreparing(order.status) && order.estimatedPickupAt">
        预估取餐 {{ order.estimatedPickupAt }}
        <text v-if="order.estimatedWaitMinutes != null">（约 {{ order.estimatedWaitMinutes }} 分钟）</text>
      </text>
      <text class="row sub" v-if="order.refundableUntil && isPreparing(order.status)">
        退单截止 {{ order.refundableUntil }}
      </text>
      <text v-if="isPickedUpLike(order.status)" class="row picked">
        已取餐
        <text v-if="order.pickedUpAt" class="sub-block">（{{ order.pickedUpAt }}）</text>
      </text>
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
      v-if="order.status === 'PENDING_PAYMENT'"
      type="primary"
      class="pay"
      :loading="paying"
      @click="pay"
    >
      确认支付（模拟）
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
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request'

const order = ref(null)
const paying = ref(false)
const cancelling = ref(false)
let oid = 0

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

onLoad(async (q) => {
  oid = Number(q.id || 0)
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  await load()
})

onShow(() => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
  }
})

async function load() {
  try {
    order.value = await request({ url: '/orders/' + oid })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  }
}

async function pay() {
  paying.value = true
  try {
    await request({ url: '/orders/' + oid + '/pay', method: 'POST' })
    await load()
    uni.showToast({ title: '支付成功', icon: 'success' })
  } catch (e) {
    uni.showToast({ title: e.message || '支付失败', icon: 'none' })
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
        uni.showToast({ title: e.message || '退单失败', icon: 'none' })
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
</style>
