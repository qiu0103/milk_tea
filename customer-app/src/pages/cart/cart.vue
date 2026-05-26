<template>
  <view class="page">
    <view v-if="lines.length" class="list">
      <view v-for="it in lines" :key="it.id" class="row">
        <image class="thumb" :src="resolveMediaUrl(it.imageUrl, defaultImg)" mode="aspectFill" />
        <view class="body">
          <text class="name">{{ it.productName }}</text>
          <text v-if="it.optionsLabel" class="opts">{{ it.optionsLabel }}</text>
          <view class="bottom">
            <text class="price">¥{{ it.unitPrice }}</text>
            <view v-if="!it.lockedOrderId" class="stepper">
              <view :class="['btn', it.quantity <= 1 ? 'btn-off' : '']" @click="dec(it)">−</view>
              <text class="num">{{ it.quantity }}</text>
              <view :class="['btn', it.quantity >= 99 ? 'btn-off' : '']" @click="inc(it)">+</view>
            </view>
            <text v-else class="qty-readonly">× {{ it.quantity }}</text>
          </view>
          <text v-if="!it.lockedOrderId" class="del" @click="remove(it.id)">删除</text>
        </view>
      </view>
    </view>
    <view v-else class="empty">购物车是空的</view>

    <view v-if="lines.length" class="dock safe-bottom">
      <text class="total-label">合计</text>
      <text class="total-num">¥{{ total }}</text>
      <button type="primary" class="submit" @click="goCheckout">去结算</button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { fetchCart, cartTotalAmount, updateCartItemQty, removeCartItem } from '../../utils/cart'
import { resolveMediaUrl } from '../../utils/media'
import { getBranchId } from '../../utils/branch'

const lines = ref([])
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=200&h=200&fit=crop'

const total = computed(() => cartTotalAmount(lines.value))

onShow(async () => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  if (!getBranchId()) {
    uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
    return
  }
  await reload()
})

/** 处理 reload 逻辑。 */
async function reload() {
  try {
    lines.value = await fetchCart()
  } catch (e) {
    uni.showToast({ title: e.message || '购物车加载失败', icon: 'none' })
    lines.value = []
  }
}

/** 处理 dec 逻辑。 */
async function dec(it) {
  if (it.lockedOrderId || it.quantity <= 1) return
  try {
    await updateCartItemQty(it.id, it.quantity - 1)
    await reload()
  } catch (e) {
    uni.showToast({ title: e.message || '更新失败', icon: 'none' })
  }
}

/** 处理 inc 逻辑。 */
async function inc(it) {
  if (it.lockedOrderId || it.quantity >= 99) return
  try {
    await updateCartItemQty(it.id, it.quantity + 1)
    await reload()
  } catch (e) {
    uni.showToast({ title: e.message || '更新失败', icon: 'none' })
  }
}

/** 移除相关数据。 */
async function remove(id) {
  try {
    await removeCartItem(id)
    await reload()
  } catch (e) {
    uni.showToast({ title: e.message || '删除失败', icon: 'none' })
  }
}

/** 处理 goCheckout 逻辑。 */
function goCheckout() {
  if (!lines.value.length) return
  uni.navigateTo({ url: '/pages/checkout/checkout' })
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 24rpx;
  padding-bottom: 200rpx;
  box-sizing: border-box;
}
.list {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}
.row {
  display: flex;
  background: #fff;
  border-radius: 16rpx;
  padding: 20rpx;
  gap: 20rpx;
}
.qty-readonly {
  font-size: 28rpx;
  font-weight: 600;
  color: #666;
}
.thumb {
  width: 160rpx;
  height: 160rpx;
  border-radius: 12rpx;
  flex-shrink: 0;
}
.body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}
.name {
  font-size: 30rpx;
  font-weight: 600;
  color: #222;
}
.opts {
  font-size: 24rpx;
  color: #888;
  line-height: 1.4;
}
.bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8rpx;
}
.price {
  font-size: 30rpx;
  color: #c97a3c;
  font-weight: 700;
}
.stepper {
  display: flex;
  align-items: center;
  gap: 16rpx;
}
.btn {
  width: 56rpx;
  height: 56rpx;
  line-height: 52rpx;
  text-align: center;
  font-size: 32rpx;
  color: #c97a3c;
  border: 2rpx solid #c97a3c;
  border-radius: 10rpx;
  background: #fff;
}
.btn-off {
  color: #ccc;
  border-color: #e8e8e8;
  background: #fafafa;
}
.num {
  font-size: 28rpx;
  font-weight: 600;
  min-width: 40rpx;
  text-align: center;
}
.del {
  font-size: 24rpx;
  color: #999;
  align-self: flex-end;
}
.empty {
  text-align: center;
  color: #999;
  padding: 120rpx 24rpx;
  font-size: 28rpx;
}
.dock {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  gap: 20rpx;
  padding: 20rpx 24rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  background: #fff;
  box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
}
.safe-bottom {
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
}
.total-label {
  font-size: 28rpx;
  color: #666;
}
.total-num {
  flex: 1;
  font-size: 36rpx;
  font-weight: 700;
  color: #c97a3c;
}
.submit {
  margin: 0;
  border-radius: 999rpx;
  padding: 0 48rpx;
  font-size: 28rpx;
}
</style>
