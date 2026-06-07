<template>
  <view v-if="visible" class="promo-mask" @click="onClose">
    <view class="promo-card" @click.stop>
      <text class="promo-badge">{{ badgeText }}</text>
      <text class="promo-title">{{ coupon?.title || '优惠券' }}</text>
      <view class="promo-amount-row">
        <text class="promo-currency">¥</text>
        <text class="promo-amount">{{ amountText }}</text>
      </view>
      <text class="promo-valid">有效期至 {{ coupon?.validUntil || '—' }}</text>
      <text class="promo-hint">一键领取，不消耗积分</text>
      <button class="promo-claim-btn" type="primary" :loading="claiming" @click="onClaim">立即领取</button>
      <text class="promo-close" @click="onClose">关闭</text>
    </view>
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { campaignLabel, claimPromo, dismissPromo } from '../utils/promo'

const props = defineProps({
  visible: { type: Boolean, default: false },
  campaign: { type: String, default: '' },
  coupon: { type: Object, default: null }
})

const emit = defineEmits(['close', 'claimed'])

const claiming = ref(false)

const badgeText = computed(() => campaignLabel(props.campaign))

const amountText = computed(() => {
  const n = Number(props.coupon?.deductAmount ?? 0)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
})

async function onClaim() {
  if (!props.campaign || claiming.value) return
  claiming.value = true
  try {
    await claimPromo(props.campaign)
    uni.showToast({ title: '领取成功', icon: 'success' })
    emit('claimed')
    emit('close')
  } catch (e) {
    uni.showToast({ title: e.message || '领取失败', icon: 'none' })
  } finally {
    claiming.value = false
  }
}

async function onClose() {
  if (props.campaign) {
    await dismissPromo(props.campaign)
  }
  emit('close')
}
</script>

<style scoped>
.promo-mask {
  position: fixed;
  left: 0;
  right: 0;
  top: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.45);
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48rpx;
}
.promo-card {
  width: 100%;
  max-width: 600rpx;
  background: #fff;
  border-radius: 24rpx;
  padding: 48rpx 40rpx 40rpx;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.12);
  display: flex;
  flex-direction: column;
  align-items: center;
}
.promo-badge {
  font-size: 24rpx;
  color: #c97a3c;
  background: #fff0e6;
  padding: 8rpx 24rpx;
  border-radius: 999rpx;
  margin-bottom: 24rpx;
}
.promo-title {
  font-size: 34rpx;
  font-weight: 600;
  color: #222;
  text-align: center;
  margin-bottom: 24rpx;
}
.promo-amount-row {
  display: flex;
  align-items: baseline;
  margin-bottom: 16rpx;
}
.promo-currency {
  font-size: 32rpx;
  color: #c97a3c;
  font-weight: 600;
  margin-right: 4rpx;
}
.promo-amount {
  font-size: 72rpx;
  color: #c97a3c;
  font-weight: 700;
  line-height: 1;
}
.promo-valid {
  font-size: 24rpx;
  color: #888;
  margin-bottom: 12rpx;
}
.promo-hint {
  font-size: 22rpx;
  color: #aaa;
  margin-bottom: 32rpx;
}
.promo-claim-btn {
  width: 100%;
  border-radius: 999rpx;
  margin-bottom: 24rpx;
}
.promo-close {
  font-size: 26rpx;
  color: #999;
  padding: 8rpx 16rpx;
}
</style>
