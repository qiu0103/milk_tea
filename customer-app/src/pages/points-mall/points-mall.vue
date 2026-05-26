<template>
  <view class="page">
    <view class="top-bar">
      <text class="balance">当前积分：{{ totalPoints }}</text>
      <view class="links">
        <text class="link" @click="goLogs">积分明细</text>
        <text class="sep">|</text>
        <text class="link" @click="goExchanges">兑换记录</text>
      </view>
    </view>

    <view v-if="!loading && !coupons.length" class="empty">暂无可兑换优惠券</view>

    <view v-for="c in coupons" :key="c.id" class="card">
      <text class="title">{{ c.title }}</text>
      <text class="line">减免 ¥{{ fmtMoney(c.deductAmount) }}</text>
      <text class="line points">需 {{ c.pointsRequired }} 积分</text>
      <text class="line muted">有效期至 {{ c.validUntil }}</text>
      <button class="btn" type="primary" @click="redeem(c)">立即兑换</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request'

const coupons = ref([])
const loading = ref(false)
const totalPoints = ref(0)

/** 处理 fmtMoney 逻辑。 */
function fmtMoney(v) {
  const n = Number(v)
  if (Number.isNaN(n)) return v
  return n.toFixed(2)
}

/** 加载balance。 */
async function loadBalance() {
  try {
    const data = await request({ url: '/customer/me' })
    if (typeof data.points === 'number') totalPoints.value = data.points
  } catch {
    /* toast elsewhere */
  }
}

/** 加载coupons。 */
async function loadCoupons() {
  loading.value = true
  try {
    const data = await request({ url: '/customer/points-mall/coupons' })
    coupons.value = Array.isArray(data) ? data : []
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

/** 处理 goLogs 逻辑。 */
function goLogs() {
  uni.navigateTo({ url: '/pages/points-log/points-log' })
}

/** 处理 goExchanges 逻辑。 */
function goExchanges() {
  uni.navigateTo({ url: '/pages/exchange-history/exchange-history' })
}

/** 兑换相关数据。 */
async function redeem(c) {
  try {
    await new Promise((resolve, reject) => {
      uni.showModal({
        title: '确认兑换',
        content: `消耗 ${c.pointsRequired} 积分兑换「${c.title}」？`,
        success: (r) => (r.confirm ? resolve() : reject(new Error('cancel'))),
        fail: reject
      })
    })
  } catch {
    return
  }
  try {
    const res = await request({
      url: '/customer/points-mall/redeem',
      method: 'POST',
      data: { couponId: c.id }
    })
    totalPoints.value = res.remainingPoints
    uni.showToast({ title: '兑换成功', icon: 'success' })
    await loadCoupons()
  } catch (e) {
    uni.showToast({ title: e.message || '兑换失败', icon: 'none' })
  }
}

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  await Promise.all([loadBalance(), loadCoupons()])
})
</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
}
.top-bar {
  background: #fff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
}
.balance {
  display: block;
  font-size: 30rpx;
  font-weight: 600;
  color: #c97a3c;
}
.links {
  margin-top: 16rpx;
  display: flex;
  align-items: center;
  gap: 16rpx;
}
.link {
  font-size: 26rpx;
  color: #1677ff;
}
.sep {
  font-size: 22rpx;
  color: #ddd;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
}
.title {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #333;
  margin-bottom: 12rpx;
}
.line {
  display: block;
  font-size: 26rpx;
  color: #555;
  margin-top: 8rpx;
}
.line.points {
  color: #c97a3c;
  font-weight: 600;
}
.line.muted {
  color: #999;
  font-size: 24rpx;
}
.btn {
  margin-top: 24rpx;
  background: linear-gradient(145deg, #ffd4a8, #c97a3c);
  color: #fff;
  border-radius: 999rpx;
  font-size: 28rpx;
}
.empty {
  text-align: center;
  color: #999;
  margin-top: 80rpx;
}
</style>
