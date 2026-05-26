<template>
  <view class="page">
    <view class="card">
      <text class="title">顾客登录</text>
      <input class="input" v-model="username" placeholder="用户名" />
      <input class="input" v-model="password" password placeholder="密码" />
      <button class="btn primary" type="primary" @click="onLogin">登录</button>
      <navigator class="link" url="/pages/register/register" open-type="navigate">还没有账号？去注册</navigator>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { request } from '../../utils/request'

const username = ref('')
const password = ref('')

onLoad(() => {
  if (uni.getStorageSync('mt_token')) {
    uni.switchTab({ url: '/pages/index/index' })
  }
})

/** 处理登录。 */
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
