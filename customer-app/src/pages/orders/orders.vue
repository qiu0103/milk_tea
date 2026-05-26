<template>
  <view class="page">
    <view v-for="o in list" :key="o.id" class="card" @click="open(o.id)">
      <view class="row">
        <text class="no">{{ o.orderNo }}</text>
        <text :class="['tag', statusTagClass(o.status)]">{{ orderStatusText(o.status) }}</text>
      </view>
      <text class="amt">¥{{ o.totalAmount }}</text>
      <text class="time">{{ o.createdAt }}</text>
    </view>
    <view class="empty" v-if="!loading && !list.length">暂无订单</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request } from '../../utils/request'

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
    list.value = data.content
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
})

/** 打开相关数据。 */
function open(id) {
  uni.navigateTo({ url: '/pages/order-detail/order-detail?id=' + id })
}

/** 处理 orderStatusText 逻辑。 */
function orderStatusText(s) {
  if (s === 'PAID') return '已支付'
  if (s === 'USER_CANCELLED_AFTER_PAY') return '已退单'
  if (s === 'CANCELLED') return '已取消'
  return '待支付'
}

/** 处理 statusTagClass 逻辑。 */
function statusTagClass(s) {
  if (s === 'PAID') return 'ok'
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
.tag.ok {
  color: #52c41a;
  background: #f6ffed;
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
