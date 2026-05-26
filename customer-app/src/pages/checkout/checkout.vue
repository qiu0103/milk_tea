<template>
  <view class="page" v-if="lines.length">
    <view class="back-row" @click="back">
      <text class="back-icon">‹</text>
      <text class="back-text">返回</text>
    </view>

    <view class="card">
      <text class="h">确认订单</text>
      <text class="sub">请核对商品与规格，修改数量请返回购物车</text>
    </view>

    <view class="card">
      <text class="h">商品明细</text>
      <view v-for="it in lines" :key="it.id" class="line">
        <view class="line-main">
          <text>{{ it.productName }} × {{ it.quantity }}</text>
          <text>¥{{ lineTotal(it) }}</text>
        </view>
        <text v-if="it.optionsLabel" class="line-opts">{{ it.optionsLabel }}</text>
      </view>
    </view>

    <view class="card">
      <text class="row strong">应付 ¥{{ total }}</text>
    </view>

    <button type="primary" class="pay" :loading="submitting" @click="submit">提交订单</button>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request'
import { fetchCart, cartTotalAmount } from '../../utils/cart'
import { getBranchId } from '../../utils/branch'

const lines = ref([])
const submitting = ref(false)
let submitLock = false

const total = computed(() => cartTotalAmount(lines.value))

/** 处理 lineTotal 逻辑。 */
function lineTotal(it) {
  const u = Number(it.unitPrice)
  const q = Number(it.quantity)
  if (!Number.isFinite(u) || !Number.isFinite(q)) return '0'
  return Math.round(u * q * 100) / 100
}

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  if (!getBranchId()) {
    uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
    return
  }
  try {
    lines.value = await fetchCart()
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
    lines.value = []
  }
  if (!lines.value.length) {
    uni.showToast({ title: '购物车为空', icon: 'none' })
    setTimeout(() => uni.navigateBack(), 400)
  }
})

/** 处理 back 逻辑。 */
function back() {
  uni.navigateBack()
}

/** 提交相关数据。 */
async function submit() {
  if (submitLock || submitting.value || !lines.value.length) return
  submitLock = true
  submitting.value = true
  try {
    const bid = getBranchId()
    const order = await request({
      url: '/orders/from-cart?branchId=' + encodeURIComponent(bid),
      method: 'POST',
      data: {}
    })
    uni.redirectTo({ url: '/pages/order-detail/order-detail?id=' + order.id })
  } catch (e) {
    uni.showToast({ title: e.message || '下单失败', icon: 'none' })
  } finally {
    submitLock = false
    submitting.value = false
  }
}
</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: 48rpx;
}
.back-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-bottom: 24rpx;
}
.back-icon {
  font-size: 44rpx;
  color: #c97a3c;
  line-height: 1;
}
.back-text {
  font-size: 30rpx;
  color: #c97a3c;
  font-weight: 600;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
}
.h {
  font-weight: 600;
  display: block;
  margin-bottom: 12rpx;
  font-size: 30rpx;
}
.sub {
  font-size: 24rpx;
  color: #888;
  line-height: 1.5;
  display: block;
}
.row {
  display: block;
  font-size: 28rpx;
  color: #333;
}
.strong {
  font-weight: 700;
  font-size: 32rpx;
  color: #c97a3c;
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
  margin-top: 16rpx;
  border-radius: 999rpx;
}
</style>
