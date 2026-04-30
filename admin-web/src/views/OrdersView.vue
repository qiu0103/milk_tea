<template>
  <div>
    <el-table :data="rows" v-loading="loading" border stripe @row-click="onRowClick">
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="adminStatusTagType(row.status)">
            {{ adminStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="totalAmount" label="金额" width="100" />
      <el-table-column prop="createdAt" label="创建时间" min-width="180" />
    </el-table>
    <el-pagination
      class="pager"
      background
      layout="prev, pager, next, total"
      :total="total"
      :page-size="size"
      v-model:current-page="page"
      @current-change="load"
    />

    <el-drawer v-model="drawer" title="订单详情" size="400px">
      <template v-if="detail">
        <p><b>订单号</b> {{ detail.orderNo }}</p>
        <p><b>状态</b> {{ adminStatusLabel(detail.status) }}</p>
        <p><b>应付</b> {{ detail.totalAmount }}</p>
        <p><b>创建</b> {{ detail.createdAt }}</p>
        <p v-if="detail.paidAt"><b>支付时间</b> {{ detail.paidAt }}</p>
        <el-divider />
        <div v-for="it in detail.items" :key="it.id" class="line">
          <div>{{ it.productNameSnapshot }} × {{ it.quantity }} ＝ ¥{{ it.lineTotal }}</div>
          <div v-if="optionLine(it.optionsSnapshot)" class="line-sub">{{ optionLine(it.optionsSnapshot) }}</div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/client'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/orders', {
      params: { page: page.value - 1, size: size.value }
    })
    rows.value = data.content
    total.value = data.totalElements
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

function adminStatusLabel(status) {
  if (status === 'PAID') return '已支付'
  if (status === 'CANCELLED') return '已取消'
  return '待支付'
}

function adminStatusTagType(status) {
  if (status === 'PAID') return 'success'
  if (status === 'CANCELLED') return 'info'
  return 'warning'
}

/** 解析订单行 optionsSnapshot JSON，格式化为「栏名：选项 · …」展示文案。 */
function optionLine(snapshot) {
  if (!snapshot) return ''
  try {
    const arr = typeof snapshot === 'string' ? JSON.parse(snapshot) : snapshot
    if (!Array.isArray(arr) || !arr.length) return ''
    return arr.map((x) => `${x.groupName || ''}：${x.valueLabel || ''}`).join(' · ')
  } catch {
    return ''
  }
}

async function onRowClick(row) {
  try {
    const { data } = await api.get(`/admin/orders/${row.id}`)
    detail.value = data
    drawer.value = true
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
.line {
  margin-bottom: 8px;
}
.line-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
</style>
