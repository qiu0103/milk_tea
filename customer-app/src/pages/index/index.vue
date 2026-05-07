<template>
  <view class="page" :class="{ 'page-with-dock': dockVisible }">
    <view class="toolbar">
      <text class="welcome">今天喝点什么？</text>
      <view class="actions">
        <text class="mini" @click="goCart">购物车{{ cartBadge }}</text>
        <text class="mini" @click="goOrders">订单</text>
        <text class="mini" @click="logout">退出</text>
      </view>
    </view>
    <view v-for="p in list" :key="p.id" class="item" @click="goDetail(p.id)">
      <image class="cover" :src="resolveMediaUrl(p.imageUrl, defaultImg)" mode="aspectFill" />
      <view class="meta">
        <text class="name">{{ p.name }}</text>
        <text class="price">¥{{ p.price }}</text>
      </view>
    </view>
    <view class="more" v-if="!last && list.length">加载更多…</view>
    <view class="empty" v-if="!loading && !list.length">暂无商品，请管理员上架</view>

    <view v-if="dockVisible" class="dock safe-bottom">
      <view class="dock-info">
        <text class="dock-label">合计</text>
        <text class="dock-total">¥{{ cartTotal }}</text>
      </view>
      <button type="primary" class="dock-btn" @click="goCheckout">去结算</button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow, onReachBottom } from '@dcloudio/uni-app'
import { request, clearAuth } from '../../utils/request'
import { resolveMediaUrl } from '../../utils/media'
import { fetchCart, cartTotalAmount, cartItemCount } from '../../utils/cart'

const list = ref([])
const page = ref(0)
const last = ref(false)
const loading = ref(false)
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=400&h=300&fit=crop'

const cartLines = ref([])

const cartTotal = computed(() => cartTotalAmount(cartLines.value))
const dockVisible = computed(() => cartLines.value.length > 0)
const cartBadge = computed(() => {
  const n = cartItemCount(cartLines.value)
  return n > 0 ? `(${n})` : ''
})

async function refreshCart() {
  try {
    cartLines.value = await fetchCart()
  } catch {
    cartLines.value = []
  }
}

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  await refreshCart()
  page.value = 0
  last.value = false
  await load(true)
})

onReachBottom(() => {
  if (!last.value && !loading.value) load(false)
})

async function load(reset) {
  loading.value = true
  try {
    const p = reset ? 0 : page.value
    const data = await request({
      url: '/products?page=' + p + '&size=10'
    })
    if (reset) {
      list.value = data.content
    } else {
      list.value = list.value.concat(data.content)
    }
    page.value = p + 1
    last.value = data.last
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function goDetail(id) {
  uni.navigateTo({ url: '/pages/product-detail/product-detail?id=' + id })
}

function goOrders() {
  uni.navigateTo({ url: '/pages/orders/orders' })
}

function goCart() {
  uni.navigateTo({ url: '/pages/cart/cart' })
}

function goCheckout() {
  if (!cartLines.value.length) return
  uni.navigateTo({ url: '/pages/checkout/checkout' })
}

function logout() {
  clearAuth()
  uni.reLaunch({ url: '/pages/login/login' })
}
</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: 48rpx;
}
.page-with-dock {
  padding-bottom: calc(140rpx + env(safe-area-inset-bottom));
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24rpx;
}
.welcome {
  font-size: 36rpx;
  font-weight: 600;
  color: #333;
}
.actions {
  display: flex;
  gap: 24rpx;
}
.mini {
  font-size: 26rpx;
  color: #c97a3c;
}
.item {
  display: flex;
  background: #fff;
  border-radius: 16rpx;
  overflow: hidden;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.05);
}
.cover {
  width: 200rpx;
  height: 200rpx;
  flex-shrink: 0;
}
.meta {
  flex: 1;
  padding: 24rpx;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 16rpx;
}
.name {
  font-size: 30rpx;
  color: #222;
}
.price {
  font-size: 32rpx;
  color: #c97a3c;
  font-weight: 600;
}
.more,
.empty {
  text-align: center;
  color: #999;
  font-size: 26rpx;
  padding: 24rpx;
}
.dock {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  gap: 24rpx;
  padding: 20rpx 24rpx;
  background: #fff;
  box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
}
.safe-bottom {
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
}
.dock-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}
.dock-label {
  font-size: 24rpx;
  color: #888;
}
.dock-total {
  font-size: 36rpx;
  font-weight: 700;
  color: #c97a3c;
}
.dock-btn {
  margin: 0;
  border-radius: 999rpx;
  padding: 0 40rpx;
  font-size: 28rpx;
}
</style>
