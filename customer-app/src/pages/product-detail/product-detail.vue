<template>
  <view class="page" v-if="product">
    <image class="hero" :src="resolveMediaUrl(product.imageUrl, defaultImg)" mode="aspectFill" />
    <view class="panel">
      <text class="name">{{ product.name }}</text>
      <text class="price">¥{{ product.price }}</text>
      <text class="desc">{{ product.description || '暂无描述' }}</text>

      <view v-if="product.optionGroups && product.optionGroups.length" class="specs">
        <view v-for="g in product.optionGroups" :key="g.id" class="spec-row">
          <text class="spec-label">{{ g.name }}</text>
          <view class="tags">
            <view
              v-for="v in g.values"
              :key="v.id"
              :class="['tag', selectedByGroup[g.id] === v.id ? 'on' : '']"
              @click="onPick(g.id, v.id)"
            >
              {{ v.label }}
            </view>
          </view>
        </view>
      </view>

      <view class="qty-row">
        <text class="qty-label">购买数量</text>
        <view class="qty-stepper">
          <view :class="['qty-btn', quantity <= 1 ? 'qty-btn-off' : '']" @click="decQty">−</view>
          <text class="qty-num">{{ quantity }}</text>
          <view :class="['qty-btn', quantity >= MAX_QTY ? 'qty-btn-off' : '']" @click="incQty">+</view>
        </view>
      </view>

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
const quantity = ref(1)
const MAX_QTY = 99
const selectedByGroup = ref({})
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=800&h=600&fit=crop'
let pid = 0
/** 防止连点在 buying 仍为 false 时重复 POST /orders */
let buySubmitLock = false

onLoad((q) => {
  pid = Number(q.id)
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  load()
})

/** 单规格栏内选中某一选项（groupId → valueId）。 */
function onPick(groupId, valueId) {
  selectedByGroup.value = { ...selectedByGroup.value, [groupId]: valueId }
}

function decQty() {
  if (quantity.value > 1) quantity.value--
}

function incQty() {
  if (quantity.value < MAX_QTY) quantity.value++
}

async function load() {
  try {
    product.value = await request({ url: '/products/' + pid })
    selectedByGroup.value = {}
    quantity.value = 1
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  }
}

async function buy() {
  if (buySubmitLock || buying.value) return
  const groups = (product.value && product.value.optionGroups) || []
  const ids = groups.map((g) => selectedByGroup.value[g.id])
  if (groups.length && ids.some((id) => id == null)) {
    uni.showToast({ title: '请选择全部规格', icon: 'none' })
    return
  }

  buySubmitLock = true
  buying.value = true
  try {
    const payload = {
      productId: pid,
      quantity: quantity.value,
      selectedOptionValueIds: groups.length ? ids : []
    }
    const order = await request({
      url: '/orders',
      method: 'POST',
      data: payload
    })
    uni.redirectTo({ url: '/pages/order-detail/order-detail?id=' + order.id })
  } catch (e) {
    uni.showToast({ title: e.message || '下单失败', icon: 'none' })
  } finally {
    buySubmitLock = false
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
  margin-bottom: 24rpx;
}
.specs {
  margin-bottom: 40rpx;
}
.spec-row {
  margin-bottom: 28rpx;
}
.spec-label {
  font-size: 28rpx;
  font-weight: 600;
  color: #333;
  display: block;
  margin-bottom: 16rpx;
}
.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}
.tag {
  font-size: 26rpx;
  color: #666;
  padding: 12rpx 28rpx;
  border-radius: 999rpx;
  border: 2rpx solid #e8e8e8;
  background: #fafafa;
}
.tag.on {
  color: #c97a3c;
  border-color: #c97a3c;
  background: #fff8f0;
  font-weight: 600;
}
.qty-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 32rpx;
}
.qty-label {
  font-size: 28rpx;
  font-weight: 600;
  color: #333;
}
.qty-stepper {
  display: flex;
  align-items: center;
  gap: 24rpx;
}
.qty-btn {
  width: 64rpx;
  height: 64rpx;
  line-height: 60rpx;
  text-align: center;
  font-size: 36rpx;
  font-weight: 600;
  color: #c97a3c;
  border: 2rpx solid #c97a3c;
  border-radius: 12rpx;
  background: #fff;
}
.qty-btn-off {
  color: #ccc;
  border-color: #e8e8e8;
  background: #fafafa;
}
.qty-num {
  font-size: 32rpx;
  font-weight: 600;
  min-width: 48rpx;
  text-align: center;
}
.buy {
  border-radius: 999rpx;
}
</style>
