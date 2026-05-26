<template>
  <view class="page">
    <view class="card">
      <text class="title">注册顾客</text>
      <input class="input" v-model="username" placeholder="用户名（至少3位）" />
      <input class="input" v-model="password" password placeholder="密码（至少6位）" />
      <button class="btn" type="primary" @click="onReg">注册</button>
      <navigator class="link" url="/pages/login/login" open-type="navigate">已有账号去登录</navigator>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { request } from '../../utils/request'

const username = ref('')
const password = ref('')

/** 处理reg。 */
async function onReg() {
  try {
    await request({
      url: '/auth/register',
      method: 'POST',
      data: { username: username.value, password: password.value },
      auth: false
    })
    uni.showToast({ title: '注册成功，请登录', icon: 'success' })
    setTimeout(() => {
      uni.navigateBack()
    }, 800)
  } catch (e) {
    uni.showToast({ title: e.message || '注册失败', icon: 'none' })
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
  margin-bottom: 48rpx;
}
.input {
  border: 1rpx solid #e8e8e8;
  border-radius: 12rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
  font-size: 28rpx;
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
</style>
