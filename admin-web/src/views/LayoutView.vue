<template>
  <el-container class="layout">
    <el-header class="header">
      <span class="title">奶茶管理台</span>
      <div class="right">
        <span class="user">{{ auth.user?.username }}</span>
        <el-button type="primary" link @click="logout">退出</el-button>
      </div>
    </el-header>
    <el-container>
      <el-aside width="220px" class="aside">
        <el-menu :default-active="active" router>
          <el-sub-menu index="shop">
            <template #title>
              <span>商品管理</span>
            </template>
            <el-menu-item index="/products">商品列表</el-menu-item>
            <el-menu-item index="/coupons">优惠券管理</el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/orders">订单查看</el-menu-item>
        </el-menu>
      </el-aside>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const active = computed(() => route.path)

function logout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.layout {
  min-height: 100vh;
  min-height: 100dvh;
}
.layout > .el-container {
  flex: 1;
  min-height: 0;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #eee;
}
.title {
  font-weight: 600;
}
.right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.aside {
  background: #fff;
  border-right: 1px solid #eee;
}
</style>
