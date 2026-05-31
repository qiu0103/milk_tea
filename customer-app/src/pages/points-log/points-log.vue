<template>
  <view class="page">
    <view v-for="row in list" :key="row.createdAt + row.relatedNo" class="card">
      <view class="row">
        <text :class="['tag', row.changeType === 'EARN' ? 'earn' : 'ded']">
          {{ row.changeType === 'EARN' ? '获取' : '抵扣' }}
        </text>
        <text class="delta">{{ row.delta > 0 ? '+' : '' }}{{ row.delta }}</text>
      </view>
      <text class="sub">单号 {{ row.relatedNo }}</text>
      <text v-if="row.remark" class="sub faint">{{ row.remark }}</text>
      <text class="time">{{ row.createdAt }}</text>
    </view>
    <view class="empty" v-if="!loading && !list.length">暂无积分明细</view>
    <view class="more" v-if="hasMore && list.length" @click="loadMore">加载更多</view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { request, showApiError } from '../../utils/request'
import { formatPointLogRow } from '../../utils/datetime'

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
      url: `/customer/me/points/logs?page=${page.value}&size=${size}`
    })
    const chunk = (data.content || []).map(formatPointLogRow)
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
  align-items: center;
}
.tag {
  font-size: 24rpx;
  padding: 4rpx 12rpx;
  border-radius: 8rpx;
}
.tag.earn {
  background: #f6ffed;
  color: #52c41a;
}
.tag.ded {
  background: #fff2f0;
  color: #cf1322;
}
.delta {
  font-size: 32rpx;
  font-weight: 700;
  color: #333;
}
.sub {
  display: block;
  font-size: 24rpx;
  color: #666;
  margin-top: 10rpx;
}
.sub.faint {
  color: #999;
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
