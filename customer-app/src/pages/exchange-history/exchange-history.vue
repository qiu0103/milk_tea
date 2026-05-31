<template>
  <view class="page">
    <view v-for="row in list" :key="row.exchangeNo" class="card">
      <view class="row">
        <text class="name">{{ row.targetName }}</text>
        <text class="pts">-{{ row.pointsSpent }} 分</text>
      </view>
      <text class="sub">类型：{{ row.targetType === 'COUPON' ? '优惠券' : row.targetType }}</text>
      <text class="sub">兑换单号 {{ row.exchangeNo }}</text>
      <text class="time">{{ row.createdAt }}</text>
    </view>
    <view class="empty" v-if="!loading && !list.length">暂无兑换记录</view>
    <view class="more" v-if="hasMore && list.length" @click="loadMore">加载更多</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request, showApiError } from '../../utils/request'
import { formatExchangeRow } from '../../utils/datetime'

const list = ref([])
const loading = ref(false)
const page = ref(0)
const hasMore = ref(true)
const size = 10

async function fetchPage(reset) {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  if (reset) {
    page.value = 0
    list.value = []
    hasMore.value = true
  }
  loading.value = true
  try {
    const data = await request({
      url: `/customer/me/exchanges?page=${page.value}&size=${size}`
    })
    const chunk = (data.content || []).map(formatExchangeRow)
    if (reset) list.value = chunk
    else list.value = list.value.concat(chunk)
    hasMore.value = !data.last
  } catch (e) {
    showApiError(e, '加载失败')
  } finally {
    loading.value = false
  }
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  page.value += 1
  fetchPage(false)
}

onShow(() => fetchPage(true))
</script>

<style scoped>
.page {
  padding: 24rpx;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
}
.row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16rpx;
}
.name {
  flex: 1;
  font-size: 30rpx;
  font-weight: 600;
  color: #333;
}
.pts {
  font-size: 28rpx;
  font-weight: 600;
  color: #c97a3c;
}
.sub {
  display: block;
  font-size: 24rpx;
  color: #666;
  margin-top: 10rpx;
}
.time {
  display: block;
  font-size: 22rpx;
  color: #bbb;
  margin-top: 12rpx;
}
.empty {
  text-align: center;
  color: #999;
  margin-top: 80rpx;
}
.more {
  text-align: center;
  color: #1677ff;
  padding: 24rpx;
  font-size: 28rpx;
}
</style>
