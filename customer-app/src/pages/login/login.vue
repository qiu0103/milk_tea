<template>
  <view class="page">
    <view class="card">
      <text class="title">顾客登录</text>
      <view class="tabs">
        <text :class="['tab', mode === 'sms' ? 'active' : '']" @click="mode = 'sms'">验证码登录</text>
        <text :class="['tab', mode === 'pwd' ? 'active' : '']" @click="mode = 'pwd'">密码登录</text>
      </view>

      <template v-if="mode === 'sms'">
        <input class="input" v-model="phone" type="number" maxlength="11" placeholder="手机号" />
        <view class="code-row">
          <input class="input code-input" v-model="smsCode" type="number" maxlength="6" placeholder="验证码" />
          <button class="btn code-btn" :disabled="countdown > 0" @click="onSendCode">
            {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
          </button>
        </view>
        <text v-if="devMode" class="dev-hint">开发模式：不会发送真实短信，验证码固定为 123456</text>
        <button class="btn primary" type="primary" @click="onSmsLogin">登录</button>
      </template>

      <template v-else>
        <input class="input" v-model="username" placeholder="用户名" />
        <input class="input" v-model="password" password placeholder="密码" />
        <button class="btn primary" type="primary" @click="onLogin">登录</button>
        <navigator class="link" url="/pages/register/register" open-type="navigate">还没有账号？去注册</navigator>
      </template>
    </view>
  </view>
</template>

<script setup>
import { ref, onUnmounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request'

const mode = ref('sms')
const phone = ref('')
const smsCode = ref('')
const username = ref('')
const password = ref('')
const countdown = ref(0)
const devMode = ref(true)
let countdownTimer = null

const PHONE_RE = /^1[3-9]\d{9}$/

onLoad(() => {
  if (uni.getStorageSync('mt_token')) {
    uni.switchTab({ url: '/pages/index/index' })
    return
  }
  request({ url: '/auth/sms/meta', method: 'GET', auth: false })
    .then((data) => { devMode.value = !!data.devMode })
    .catch(() => {})
})

onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
    countdownTimer = null
  }
})

function startCountdown() {
  countdown.value = 60
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
  countdownTimer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

function validatePhone() {
  const p = String(phone.value ?? '').trim()
  if (!PHONE_RE.test(p)) {
    uni.showToast({ title: '请输入正确的手机号', icon: 'none' })
    return null
  }
  return p
}

async function onSendCode() {
  const p = validatePhone()
  if (!p) return
  try {
    await request({
      url: '/auth/sms/send',
      method: 'POST',
      data: { phone: p },
      auth: false
    })
    uni.showToast({
      title: devMode.value ? '开发模式未发短信，请用 123456' : '验证码已发送',
      icon: 'none'
    })
    startCountdown()
  } catch (e) {
    uni.showToast({ title: e.message || '发送失败', icon: 'none' })
  }
}

async function onSmsLogin() {
  const p = validatePhone()
  if (!p) return
  if (!/^\d{6}$/.test(String(smsCode.value ?? '').trim())) {
    uni.showToast({ title: '请输入6位验证码', icon: 'none' })
    return
  }
  try {
    const data = await request({
      url: '/auth/sms/login',
      method: 'POST',
      data: { phone: p, code: smsCode.value.trim() },
      auth: false
    })
    if (data.user.role !== 'CUSTOMER') {
      uni.showToast({ title: '请使用顾客账号登录', icon: 'none' })
      return
    }
    uni.setStorageSync('mt_token', data.token)
    uni.setStorageSync('mt_user', JSON.stringify(data.user))
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    uni.showToast({ title: e.message || '登录失败', icon: 'none' })
  }
}

async function onLogin() {
  try {
    const data = await request({
      url: '/auth/login',
      method: 'POST',
      data: { username: username.value, password: password.value },
      auth: false
    })
    if (data.user.role !== 'CUSTOMER') {
      uni.showToast({ title: '请使用顾客账号登录', icon: 'none' })
      return
    }
    uni.setStorageSync('mt_token', data.token)
    uni.setStorageSync('mt_user', JSON.stringify(data.user))
    uni.switchTab({ url: '/pages/index/index' })
  } catch (e) {
    uni.showToast({ title: e.message || '登录失败', icon: 'none' })
  }
}
</script>

<style scoped>
.page {
  min-height: 100vh;
  padding: 48rpx;
  background: linear-gradient(180deg, #fff0e6 0%, #f5f5f5 40%);
}
.card {
  background: #fff;
  border-radius: 24rpx;
  padding: 48rpx;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.06);
}
.title {
  display: block;
  font-size: 40rpx;
  font-weight: 600;
  margin-bottom: 32rpx;
}
.tabs {
  display: flex;
  margin-bottom: 32rpx;
  border-bottom: 1rpx solid #f0f0f0;
}
.tab {
  flex: 1;
  text-align: center;
  padding: 20rpx 0;
  font-size: 28rpx;
  color: #999;
}
.tab.active {
  color: #c97a3c;
  font-weight: 600;
  border-bottom: 4rpx solid #c97a3c;
  margin-bottom: -1rpx;
}
.input {
  border: 1rpx solid #e8e8e8;
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  font-size: 28rpx;
}
.code-row {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-bottom: 24rpx;
}
.code-input {
  flex: 1;
  margin-bottom: 0;
}
.code-btn {
  flex-shrink: 0;
  font-size: 24rpx;
  padding: 0 24rpx;
  height: 80rpx;
  line-height: 80rpx;
  white-space: nowrap;
}
.btn {
  margin-top: 16rpx;
}
.link {
  display: block;
  margin-top: 32rpx;
  color: #c97a3c;
  font-size: 26rpx;
  text-align: center;
}
.dev-hint {
  display: block;
  margin: -8rpx 0 16rpx;
  color: #999;
  font-size: 24rpx;
  line-height: 1.5;
}
</style>
