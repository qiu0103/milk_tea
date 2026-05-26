<template>
  <div class="login-wrap">
    <el-card class="box">
      <h2>奶茶 MVP 管理端</h2>
      <el-form @submit.prevent="onSubmit" label-position="top">
        <el-form-item label="用户名">
          <el-input v-model="username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" type="password" show-password autocomplete="current-password" />
        </el-form-item>
        <el-button type="primary" native-type="submit" :loading="loading" style="width: 100%">登录</el-button>
      </el-form>
      <p class="hint">管理员需在 MySQL 中手工创建（见 docs/人工配置说明.md）</p>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const route = useRoute()
const auth = useAuthStore()
const username = ref('')
const password = ref('')
const loading = ref(false)

/** 处理submit。 */
async function onSubmit() {
  const u = username.value.trim()
  const p = password.value.trim()
  if (!u || !p) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    await auth.login(u, p)
    ElMessage.success('登录成功')
    const redirect =
      route.query.redirect || (auth.isBranchStaff ? '/branch-products' : '/products')
    router.replace(redirect)
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 50%, #0f3460 100%);
}
.box {
  width: 360px;
}
h2 {
  margin: 0 0 16px;
  text-align: center;
}
.hint {
  margin-top: 12px;
  font-size: 12px;
  color: #888;
}
</style>
