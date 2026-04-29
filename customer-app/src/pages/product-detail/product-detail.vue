<template>
  <view class="page" v-if="product">
    <image class="hero" :src="resolveMediaUrl(product.imageUrl, defaultImg)" mode="aspectFill" />
    <view class="panel">
      <text class="name">{{ product.name }}</text>
      <text class="price">¥{{ product.price }}</text>
      <text class="desc">{{ product.description || '暂无描述' }}</text>
      <button type="primary" class="buy" :loading="buying" @click="buy">立即购买</button>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request'
import { resolveMediaUrl } from '../../utils/media'

const product = ref(null)
const buying = ref(false)
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=800&h=600&fit=crop'
let pid = 0

onLoad((q) => {
  pid = Number(q.id)
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  load()
})

async function load() {
  try {
    product.value = await request({ url: '/products/' + pid })
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  }
}

async function buy() {
  buying.value = true
  try {
    const order = await request({
      url: '/orders',
      method: 'POST',
      data: { productId: pid, quantity: 1 }
    })
    uni.redirectTo({ url: '/pages/order-detail/order-detail?id=' + order.id })
  } catch (e) {
    uni.showToast({ title: e.message || '下单失败', icon: 'none' })
  } finally {
    buying.value = false
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
}
.hero {
  width: 100%;
  height: 480rpx;
}
.panel {
  padding: 32rpx;
  background: #fff;
  border-radius: 24rpx 24rpx 0 0;
  margin-top: -24rpx;
  position: relative;
}
.name {
  font-size: 36rpx;
  font-weight: 600;
  display: block;
}
.price {
  font-size: 40rpx;
  color: #c97a3c;
  font-weight: 700;
  margin: 16rpx 0 24rpx;
  display: block;
}
.desc {
  font-size: 28rpx;
  color: #666;
  line-height: 1.6;
  display: block;
  margin-bottom: 48rpx;
}
.buy {
  border-radius: 999rpx;
}
</style>
