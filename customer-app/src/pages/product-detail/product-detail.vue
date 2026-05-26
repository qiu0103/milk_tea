<template>
  <view class="page" v-if="product">
    <image class="hero" :src="resolveMediaUrl(product.imageUrl, defaultImg)" mode="aspectFill" />
    <view class="panel">
      <text class="name">{{ product.name }}</text>
      <text class="price">¥{{ product.price }}</text>
      <text v-if="soldOut" class="stock-banner soldout">已售罄，暂不可购买</text>
      <text v-else-if="lowStockHint" class="stock-banner warn">库存紧张（剩余 {{ product.inventory }}）</text>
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
          <view :class="['qty-btn', quantity >= maxQty ? 'qty-btn-off' : '']" @click="incQty">+</view>
        </view>
      </view>

      <view class="actions">
        <button class="cart-btn" :disabled="adding || soldOut" @click="addCart">加入购物车</button>
        <button type="primary" class="buy" :loading="buying" :disabled="soldOut" @click="buy">
          {{ soldOut ? '已售罄' : '立即购买' }}
        </button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request'
import { resolveMediaUrl } from '../../utils/media'
import { addCartItem } from '../../utils/cart'
import { getBranchId } from '../../utils/branch'

const product = ref(null)
const buying = ref(false)
const adding = ref(false)
const quantity = ref(1)
const MAX_QTY = 99
const selectedByGroup = ref({})
const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=800&h=600&fit=crop'
let pid = 0

const soldOut = computed(() => Number(product.value?.inventory ?? 0) === 0)

const maxQty = computed(() => {
  const inv = Number(product.value?.inventory ?? 0)
  if (!Number.isFinite(inv) || inv <= 0) return 1
  return Math.min(MAX_QTY, inv)
})

const lowStockHint = computed(() => {
  if (!product.value || soldOut.value) return false
  const inv = Number(product.value.inventory ?? 0)
  const th =
    product.value.lowStockThreshold == null ? 5 : Number(product.value.lowStockThreshold)
  const lim = Number.isFinite(th) ? th : 5
  return inv > 0 && inv < lim
})

watch(maxQty, (cap) => {
  if (quantity.value > cap) quantity.value = cap
  if (quantity.value < 1) quantity.value = 1
})

/** 防止连点在 buying 仍为 false 时重复 POST /orders */
let buySubmitLock = false
let addCartLock = false

onLoad((q) => {
  pid = Number(q.id)
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  if (!getBranchId()) {
    uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
    return
  }
  load()
})

/** 单规格栏内选中某一选项（groupId → valueId）。 */
function onPick(groupId, valueId) {
  selectedByGroup.value = { ...selectedByGroup.value, [groupId]: valueId }
}

/** 处理 decQty 逻辑。 */
function decQty() {
  if (quantity.value > 1) quantity.value--
}

/** 处理 incQty 逻辑。 */
function incQty() {
  if (quantity.value < maxQty.value) quantity.value++
}

/** 加载相关数据。 */
async function load() {
  try {
    const bid = getBranchId()
    product.value = await request({ url: `/products/${pid}?branchId=${encodeURIComponent(bid)}` })
    selectedByGroup.value = {}
    quantity.value = 1
  } catch (e) {
    uni.showToast({ title: e.message || '加载失败', icon: 'none' })
  }
}

/** 处理 collectOptionPayload 逻辑。 */
function collectOptionPayload() {
  const groups = (product.value && product.value.optionGroups) || []
  const ids = groups.map((g) => selectedByGroup.value[g.id])
  if (groups.length && ids.some((id) => id == null)) {
    return null
  }
  return { groups, ids }
}

/** 添加购物车。 */
async function addCart() {
  if (addCartLock || adding.value) return
  if (soldOut.value) {
    uni.showToast({ title: '该商品已售罄', icon: 'none' })
    return
  }
  const ok = collectOptionPayload()
  if (!ok) {
    uni.showToast({ title: '请选择全部规格', icon: 'none' })
    return
  }
  const { groups, ids } = ok
  addCartLock = true
  adding.value = true
  try {
    await addCartItem({
      productId: pid,
      quantity: quantity.value,
      selectedOptionValueIds: groups.length ? ids : [],
    })
    uni.showToast({ title: '已加入购物车', icon: 'success' })
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    uni.showToast({ title: e.message || '加入购物车失败', icon: 'none' })
  } finally {
    addCartLock = false
    adding.value = false
  }
}

/** 处理 buy 逻辑。 */
async function buy() {
  if (buySubmitLock || buying.value) return
  if (soldOut.value) {
    uni.showToast({ title: '该商品已售罄', icon: 'none' })
    return
  }
  const ok = collectOptionPayload()
  if (!ok) {
    uni.showToast({ title: '请选择全部规格', icon: 'none' })
    return
  }
  const { groups, ids } = ok

  buySubmitLock = true
  buying.value = true
  try {
    const payload = {
      branchId: Number(getBranchId()),
      lines: [
        {
          productId: pid,
          quantity: quantity.value,
          selectedOptionValueIds: groups.length ? ids : []
        }
      ]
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
.stock-banner {
  font-size: 26rpx;
  display: block;
  margin-bottom: 16rpx;
}
.stock-banner.warn {
  color: #c97a3c;
}
.stock-banner.soldout {
  color: #999;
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
.actions {
  display: flex;
  gap: 24rpx;
  align-items: stretch;
}
.cart-btn {
  flex: 1;
  margin: 0;
  border-radius: 999rpx;
  background: #fff;
  color: #c97a3c;
  border: 2rpx solid #c97a3c;
  font-size: 28rpx;
}
.buy {
  flex: 1;
  margin: 0;
  border-radius: 999rpx;
}
</style>
