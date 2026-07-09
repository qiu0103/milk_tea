<template>
  <el-container class="layout" :class="{ 'layout-fullscreen': isFullscreen }">
    <el-header v-if="!isFullscreen" class="header">
      <span class="title">奶茶管理台</span>
      <div class="right">
        <span v-if="auth.isBranchStaff && auth.branchId" class="tag">网点账号</span>
        <span class="user">{{ auth.user?.username }}</span>
        <el-button type="primary" link @click="logout">退出</el-button>
      </div>
    </el-header>
    <el-container>
      <el-aside v-if="!isFullscreen" width="240px" class="aside">
        <el-menu :default-active="active" router>
          <template v-if="auth.isHeadquarters">
            <el-sub-menu index="hq">
              <template #title>总部</template>
              <el-menu-item index="/products">全局商品档案</el-menu-item>
              <el-menu-item index="/branches">网点管理</el-menu-item>
              <el-menu-item index="/coupons">优惠券</el-menu-item>
              <el-menu-item index="/orders">全部订单</el-menu-item>
              <el-menu-item index="/branch-daily-top">网点销量榜</el-menu-item>
              <el-menu-item index="/smart-order-stats">智能点单统计</el-menu-item>
              <el-menu-item index="/branch-sales-live">销量实时大屏</el-menu-item>
            </el-sub-menu>
          </template>
          <template v-else>
            <el-menu-item index="/branch-products">本店库存</el-menu-item>
            <el-menu-item index="/orders">本店订单</el-menu-item>
          </template>
        </el-menu>
      </el-aside>
      <el-main :class="{ 'main-fullscreen': isFullscreen }">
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
const isFullscreen = computed(() => route.meta.fullscreen === true)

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
.tag {
  font-size: 12px;
  color: #1677ff;
  border: 1px solid #91caff;
  padding: 2px 8px;
  border-radius: 4px;
}
.aside {
  background: #fff;
  border-right: 1px solid #eee;
}
.layout-fullscreen {
  min-height: 100vh;
}
.main-fullscreen {
  padding: 0;
  overflow: hidden;
}
</style>
