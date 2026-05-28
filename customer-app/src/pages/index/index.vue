<template>
  <view class="page" :class="{ 'page-with-dock': dockVisible }">
    <view class="store-bar">
      <view class="store-picker" hover-class="store-picker-hover" @click="goPickBranch">
        <view class="store-pin" aria-hidden="true">
          <view class="store-pin-dot" />
        </view>
        <view class="store-name-line">
          <text class="store-name">{{ branchName || '请选择门店' }}</text>
          <text class="store-chevron" aria-hidden="true">⌄</text>
        </view>
      </view>
      <view class="store-actions">
        <text class="smart-link" @click.stop="goSmartOrder">智能点单</text>
        <text class="cart-link" @click.stop="goCart">购物车{{ cartBadge }}</text>
      </view>
    </view>
    <text class="slogan">{{ sloganText }}</text>
    <view v-for="p in list" :key="p.id" class="item" @click="goDetail(p.id)">
      <image class="cover" :src="resolveMediaUrl(p.imageUrl, defaultImg)" mode="aspectFill" />
      <view class="meta">
        <text class="name">{{ p.name }}</text>
        <text class="price">¥{{ p.price }}</text>
        <text v-if="isSoldOut(p)" class="stock stock-soldout">已售罄</text>
        <text v-else-if="isLowStock(p)" class="stock stock-low">库存紧张（剩余 {{ p.inventory }}）</text>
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
import { request } from '../../utils/request'
import { resolveMediaUrl } from '../../utils/media'
import { fetchCart, cartTotalAmount, cartItemCount } from '../../utils/cart'
import { getBranchId, getBranchName } from '../../utils/branch'

const list = ref([])
const page = ref(0)
const last = ref(false)
const loading = ref(false)
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=400&h=300&fit=crop'

const cartLines = ref([])
const branchName = ref('')

const cartTotal = computed(() => cartTotalAmount(cartLines.value))
const dockVisible = computed(() => cartLines.value.length > 0)
const cartBadge = computed(() => {
  const n = cartItemCount(cartLines.value)
  return n > 0 ? `(${n})` : ''
})

const sloganText = computed(() =>
  branchName.value ? '今天喝点什么？' : '选一家门店，开始点单'
)

function lowStockThresholdOf(p) {
  const t = p && p.lowStockThreshold
  if (t === null || t === undefined || Number.isNaN(Number(t))) return 5
  return Number(t)
}

function isSoldOut(p) {
  return Number(p?.inventory ?? 0) === 0
}

function isLowStock(p) {
  const inv = Number(p?.inventory ?? 0)
  const thresh = lowStockThresholdOf(p)
  return inv > 0 && inv < thresh
}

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
  branchName.value = getBranchName()
  if (!getBranchId()) {
    uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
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
    const bid = getBranchId()
    const data = await request({
      url: `/products?page=${p}&size=50&branchId=${encodeURIComponent(bid)}`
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

function goPickBranch() {
  uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
}

function goDetail(id) {
  uni.navigateTo({ url: '/pages/product-detail/product-detail?id=' + id })
}

function goCart() {
  uni.navigateTo({ url: '/pages/cart/cart' })
}

function goSmartOrder() {
  uni.navigateTo({ url: '/pages/smart-order/smart-order' })
}

function goCheckout() {
  if (!cartLines.value.length) return
  uni.navigateTo({ url: '/pages/checkout/checkout' })
}

</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: calc(48rpx + 50px + env(safe-area-inset-bottom));
}
.page-with-dock {
  padding-bottom: calc(140rpx + 50px + env(safe-area-inset-bottom));
}
.store-bar {
  display: flex;
  align-items: stretch;
  gap: 20rpx;
  padding: 24rpx 28rpx;
  background: #fff;
  border-radius: 20rpx;
  box-shadow: 0 8rpx 28rpx rgba(22, 119, 255, 0.08);
  border: 1rpx solid rgba(22, 119, 255, 0.12);
  margin-bottom: 8rpx;
}
.store-picker {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 20rpx;
}
.store-picker-hover {
  opacity: 0.88;
}
.store-pin {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  background: linear-gradient(145deg, #e8f4ff 0%, #d6e9ff 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.store-pin-dot {
  width: 18rpx;
  height: 18rpx;
  border-radius: 50%;
  background: #1677ff;
  box-shadow: 0 0 0 6rpx rgba(22, 119, 255, 0.22);
}
.store-name-line {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 8rpx;
}
.store-name {
  font-size: 32rpx;
  font-weight: 700;
  color: #1a1a1a;
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.store-chevron {
  font-size: 28rpx;
  color: #1677ff;
  line-height: 1;
  flex-shrink: 0;
  font-weight: 300;
  transform: translateY(-2rpx);
}
.store-actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding-left: 8rpx;
  border-left: 1rpx solid #f0f0f0;
}
.smart-link {
  font-size: 26rpx;
  color: #1677ff;
  font-weight: 500;
  margin-right: 20rpx;
}
.cart-link {
  font-size: 26rpx;
  color: #c97a3c;
  font-weight: 500;
}
.slogan {
  display: block;
  font-size: 26rpx;
  color: #999;
  margin: 20rpx 8rpx 28rpx;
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
.stock {
  font-size: 24rpx;
}
.stock-low {
  color: #c97a3c;
  margin-top: 8rpx;
}
.stock-soldout {
  color: #999;
  margin-top: 8rpx;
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
  bottom: calc(50px + env(safe-area-inset-bottom));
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
