<template>
  <view class="page">
    <text class="hint">请选择取餐门店（切换门店后购物车互不共用）</text>
    <view v-for="b in branches" :key="b.id" class="card" @click="pick(b)">
      <text class="name">{{ b.name }}</text>
      <text v-if="b.address" class="sub">{{ b.address }}</text>
    </view>
    <view v-if="!loading && !branches.length" class="empty">暂无营业中的门店</view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { request } from '../../utils/request'
import { setBranch } from '../../utils/branch'

const branches = ref([])
const loading = ref(false)

onMounted(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  loading.value = true
  try {
    branches.value = await request({ url: '/branches' })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
    branches.value = []
  } finally {
    loading.value = false
  }
})

/** 选择相关数据。 */
function pick(b) {
  setBranch(b.id, b.name)
  uni.navigateBack({ fail: () => uni.switchTab({ url: '/pages/index/index' }) })
}
</script>

<style scoped>
.page {
  padding: 28rpx;
}
.hint {
  display: block;
  font-size: 26rpx;
  color: #666;
  margin-bottom: 24rpx;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
}
.name {
  font-size: 32rpx;
  font-weight: 600;
  color: #222;
}
.sub {
  display: block;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: #888;
}
.empty {
  text-align: center;
  color: #999;
  margin-top: 48rpx;
}
</style>
