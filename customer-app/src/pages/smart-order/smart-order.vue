<template>
  <view class="page">
    <view class="store-bar">
      <text class="store-label">当前门店</text>
      <text class="store-name" @click="goPickBranch">{{ branchName || '请选择门店' }}</text>
    </view>

    <view v-if="!branchId" class="hint-card">
      <text>请先选择营业中的门店，再使用智能点单</text>
      <button type="primary" size="mini" class="hint-btn" @click="goPickBranch">去选店</button>
    </view>

    <view v-else class="input-card">
      <text class="section-title">描述你想喝什么</text>
      <textarea
        v-model="query"
        class="query-input"
        placeholder="例如：天气太热，想要一杯便宜的少糖冰饮，果茶就行"
        maxlength="500"
        :disabled="loading"
      />
      <view class="chips">
        <text
          v-for="(s, i) in samples"
          :key="i"
          class="chip"
          @click="fillSample(s)"
        >{{ s }}</text>
      </view>
      <button type="primary" class="submit-btn" :loading="loading" @click="onRecommend">
        帮我推荐
      </button>
    </view>

    <view v-if="degraded" class="degraded-tip">
      智能推荐暂不可用，已为您展示规则匹配结果
    </view>

    <view v-if="parsedHint" class="intent-hint">
      <text>已理解：{{ parsedHint }}</text>
    </view>

    <view v-for="rec in recommendations" :key="rec.productId" class="rec-card">
      <image class="cover" :src="resolveMediaUrl(rec.imageUrl, defaultImg)" mode="aspectFill" />
      <view class="rec-body">
        <text class="rec-name">{{ rec.name }}</text>
        <text class="rec-price">¥{{ rec.price }}</text>
        <text class="rec-reason">{{ rec.reason }}</text>
        <text v-if="optionText(rec)" class="rec-options">建议：{{ optionText(rec) }}</text>
        <button
          type="primary"
          size="mini"
          class="add-btn"
          :loading="addingId === rec.productId"
          @click="onAddCart(rec)"
        >
          加入购物车
        </button>
      </view>
    </view>

    <view v-if="emptyMsg && !loading" class="empty">{{ emptyMsg }}</view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { recommend } from '../../api/smartOrder'
import { addCartItem } from '../../utils/cart'
import { getBranchId, getBranchName } from '../../utils/branch'
import { resolveMediaUrl } from '../../utils/media'
import { showApiError } from '../../utils/request'

const branchId = ref(null)
const branchName = ref('')
const query = ref('')
const loading = ref(false)
const degraded = ref(false)
const recommendations = ref([])
const parsedIntent = ref(null)
const emptyMsg = ref('')
const addingId = ref(null)

const defaultImg =
  'https://images.unsplash.com/photo-1544787219-7f560ccb21c3?w=400&h=300&fit=crop'

const samples = [
  '天气热想喝冰的',
  '便宜一点的果茶',
  '少糖奶茶'
]

const parsedHint = computed(() => {
  const p = parsedIntent.value
  if (!p) return ''
  const parts = []
  if (p.categories && p.categories.length) parts.push('品类偏好')
  if (p.temperatures && p.temperatures.length) parts.push('温度偏好')
  if (p.pricePreference && p.pricePreference !== 'any') parts.push('价位' + p.pricePreference)
  if (p.sugarPreference && p.sugarPreference !== 'any') parts.push('甜度' + p.sugarPreference)
  if (p.keywords && p.keywords.length) parts.push(p.keywords.join('、'))
  return parts.length ? parts.join('，') : query.value.slice(0, 24)
})

onShow(() => {
  if (!uni.getStorageSync('mt_token')) {
    uni.reLaunch({ url: '/pages/login/login' })
    return
  }
  branchId.value = getBranchId()
  branchName.value = getBranchName()
})

function goPickBranch() {
  uni.navigateTo({ url: '/pages/branch-pick/branch-pick' })
}

function fillSample(text) {
  query.value = text
}

function optionText(rec) {
  const opts = rec.suggestedOptions || []
  if (!opts.length) return ''
  return opts.map((o) => o.label).join(' / ')
}

async function onRecommend() {
  if (!branchId.value) {
    uni.showToast({ title: '请先选择门店', icon: 'none' })
    return
  }
  const q = (query.value || '').trim()
  if (!q) {
    uni.showToast({ title: '请输入点单需求', icon: 'none' })
    return
  }
  loading.value = true
  emptyMsg.value = ''
  recommendations.value = []
  degraded.value = false
  try {
    const data = await recommend(branchId.value, q)
    parsedIntent.value = data.parsedIntent || null
    degraded.value = !!data.degraded
    recommendations.value = data.recommendations || []
    if (data.message) {
      emptyMsg.value = data.message
    } else if (!recommendations.value.length) {
      emptyMsg.value = '暂无匹配推荐，请换个说法试试'
    }
  } catch (e) {
    showApiError(e, '推荐失败')
  } finally {
    loading.value = false
  }
}

async function onAddCart(rec) {
  if (!branchId.value) return
  const ids = (rec.suggestedOptions || []).map((o) => o.valueId).filter(Boolean)
  addingId.value = rec.productId
  try {
    await addCartItem({
      productId: rec.productId,
      quantity: 1,
      selectedOptionValueIds: ids
    })
    uni.showToast({ title: '已加入购物车', icon: 'success' })
  } catch (e) {
    showApiError(e, '加购失败')
  } finally {
    addingId.value = null
  }
}
</script>

<style scoped>
.page {
  padding: 24rpx;
  padding-bottom: 48rpx;
}
.store-bar {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 20rpx;
}
.store-label {
  font-size: 26rpx;
  color: #666;
}
.store-name {
  font-size: 30rpx;
  font-weight: 600;
  color: #1677ff;
}
.hint-card,
.input-card {
  background: #fff;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 20rpx;
}
.hint-btn {
  margin-top: 16rpx;
}
.section-title {
  font-size: 28rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
  display: block;
}
.query-input {
  width: 100%;
  min-height: 160rpx;
  padding: 16rpx;
  box-sizing: border-box;
  border: 1rpx solid #e8e8e8;
  border-radius: 12rpx;
  font-size: 28rpx;
}
.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 12rpx;
  margin: 16rpx 0;
}
.chip {
  font-size: 24rpx;
  color: #1677ff;
  background: #e8f3ff;
  padding: 8rpx 16rpx;
  border-radius: 24rpx;
}
.submit-btn {
  margin-top: 8rpx;
}
.degraded-tip {
  font-size: 24rpx;
  color: #fa8c16;
  background: #fff7e6;
  padding: 16rpx;
  border-radius: 8rpx;
  margin-bottom: 16rpx;
}
.intent-hint {
  font-size: 24rpx;
  color: #666;
  margin-bottom: 16rpx;
}
.rec-card {
  display: flex;
  background: #fff;
  border-radius: 16rpx;
  overflow: hidden;
  margin-bottom: 20rpx;
}
.cover {
  width: 200rpx;
  height: 200rpx;
  flex-shrink: 0;
}
.rec-body {
  flex: 1;
  padding: 16rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}
.rec-name {
  font-size: 30rpx;
  font-weight: 600;
}
.rec-price {
  font-size: 28rpx;
  color: #e85d04;
}
.rec-reason,
.rec-options {
  font-size: 24rpx;
  color: #666;
  line-height: 1.4;
}
.add-btn {
  align-self: flex-start;
  margin-top: 8rpx;
}
.empty {
  text-align: center;
  color: #999;
  font-size: 26rpx;
  padding: 40rpx;
}
</style>
