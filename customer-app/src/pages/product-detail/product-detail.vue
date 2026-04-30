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

async function load() {
  try {
    product.value = await request({ url: '/products/' + pid })
    selectedByGroup.value = {}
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
      quantity: 1,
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
.buy {
  border-radius: 999rpx;
}
</style>
