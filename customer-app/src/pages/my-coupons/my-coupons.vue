<template>
  <view class="page">
    <view v-for="row in list" :key="row.id" class="card">
      <view class="row">
        <text class="name">{{ row.title }}</text>
        <text :class="['tag', tagClass(row.displayStatus)]">{{ row.displayStatus }}</text>
      </view>
      <text class="sub">抵扣 ¥{{ row.deductAmount }}</text>
      <text class="sub">有效期至 {{ row.validUntil }}</text>
      <text class="time">领取时间 {{ row.obtainedAt }}</text>
    </view>
    <view class="empty" v-if="!loading && !list.length">暂无优惠券</view>
    <view class="more" v-if="hasMore && list.length" @click="loadMore">加载更多</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request, showApiError } from '../../utils/request'
import { formatMyCouponRow } from '../../utils/datetime'

const list = ref([])
const loading = ref(false)
const page = ref(0)
const hasMore = ref(true)
const size = 10

function tagClass(displayStatus) {
  if (displayStatus === '待使用') return 'ok'
  if (displayStatus === '已使用') return 'used'
  return 'bad'
}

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
      url: `/customer/me/coupons?page=${page.value}&size=${size}`
    })
    const chunk = (data.content || []).map(formatMyCouponRow)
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
.tag {
  font-size: 24rpx;
  padding: 6rpx 14rpx;
  border-radius: 8rpx;
  flex-shrink: 0;
}
.tag.ok {
  color: #0d7a3e;
  background: #e8f5e9;
}
.tag.used {
  color: #666;
  background: #f0f0f0;
}
.tag.bad {
  color: #9a3412;
  background: #ffedd5;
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
