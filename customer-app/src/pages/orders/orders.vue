<template>
  <view class="page">
    <view v-for="o in list" :key="o.id" class="card" @click="open(o.id)">
      <view class="row">
        <text class="no">{{ o.orderNo }}</text>
        <text :class="['tag', statusTagClass(o.status)]">{{ orderStatusText(o.status) }}</text>
      </view>
      <text class="amt">¥{{ orderPayable(o) }}</text>
      <text class="time">{{ o.createdAt }}</text>
      <text class="eta" v-if="isPreparing(o.status) && o.estimatedPickupAt">
        预估取餐 {{ o.estimatedPickupAt }}
      </text>
    </view>
    <view class="empty" v-if="!loading && !list.length">暂无订单</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request, showApiError } from '../../utils/request'
import { formatOrderListItem } from '../../utils/datetime'

const list = ref([])
const loading = ref(false)

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  loading.value = true
  try {
    const data = await request({
      url: '/orders?page=0&size=50'
    })
    list.value = (data.content || []).map(formatOrderListItem)
  } catch (e) {
    showApiError(e, '加载失败')
  } finally {
    loading.value = false
  }
})

function open(id) {
  uni.navigateTo({ url: '/pages/order-detail/order-detail?id=' + id })
}

/** 列表展示实付金额（Q8）；兼容历史字段 totalAmount */
function orderPayable(o) {
  const v = o.payableAmount != null ? o.payableAmount : o.totalAmount
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : v
}

function isPreparing(s) {
  return s === 'PREPARING'
}

function isPickedUpLike(s) {
  return s === 'PICKED_UP' || s === 'PAID'
}

function orderStatusText(s) {
  if (isPreparing(s)) return '制作中'
  if (isPickedUpLike(s)) return '已取餐'
  if (s === 'USER_CANCELLED_AFTER_PAY') return '已退单'
  if (s === 'CANCELLED') return '已取消'
  return '待支付'
}

function statusTagClass(s) {
  if (isPreparing(s)) return 'prep'
  if (isPickedUpLike(s)) return 'ok'
  if (s === 'USER_CANCELLED_AFTER_PAY') return 'off'
  if (s === 'CANCELLED') return 'off'
  return ''
}
</script>

<style scoped>
.page {
  padding: 24rpx;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}
.row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}
.no {
  font-size: 26rpx;
  color: #666;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
}
.tag {
  font-size: 22rpx;
  color: #fa8c16;
  background: #fff7e6;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
}
.tag.prep {
  color: #d48806;
  background: #fffbe6;
}
.tag.ok {
  color: #52c41a;
  background: #f6ffed;
}
.eta {
  font-size: 22rpx;
  color: #c97a3c;
  margin-top: 6rpx;
  display: block;
}
.tag.off {
  color: #8c8c8c;
  background: #f5f5f5;
}
.amt {
  font-size: 32rpx;
  font-weight: 600;
  color: #c97a3c;
  display: block;
}
.time {
  font-size: 22rpx;
  color: #999;
  margin-top: 8rpx;
  display: block;
}
.empty {
  text-align: center;
  color: #999;
  margin-top: 80rpx;
}
</style>
