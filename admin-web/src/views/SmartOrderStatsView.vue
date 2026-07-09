<template>
  <div>
    <div class="toolbar">
      <el-date-picker
        v-model="selectedDate"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="选择日期"
        :disabled-date="disableFuture"
        @change="load"
      />
      <span v-if="totalCalls >= 0" class="summary">
        全公司合计调用：<strong>{{ totalCalls }}</strong> 次
      </span>
      <span v-if="totalCalls === 0 && !loading" class="hint">该日暂无智能点单调用</span>
    </div>

    <el-table v-if="items.length > 0" :data="items" v-loading="loading" border stripe>
      <el-table-column prop="rank" label="名次" width="80" align="center" />
      <el-table-column prop="branchName" label="网点名称" min-width="160" />
      <el-table-column prop="callCount" label="调用次数" width="120" align="right" />
    </el-table>

    <el-empty v-else-if="!loading" description="暂无网点数据" />

    <div v-if="loading && items.length === 0" v-loading="true" class="loading-placeholder" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api, { reportApiError } from '../api/client'

function todayShanghai() {
  return new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' })
}

function parseDate(str) {
  const [y, m, d] = str.split('-').map(Number)
  return new Date(y, m - 1, d)
}

function disableFuture(date) {
  const today = parseDate(todayShanghai())
  return date.getTime() > today.getTime()
}

const selectedDate = ref(todayShanghai())
const items = ref([])
const totalCalls = ref(-1)
const loading = ref(false)

async function load() {
  if (!selectedDate.value) return
  loading.value = true
  items.value = []
  totalCalls.value = -1
  try {
    const { data } = await api.get('/admin/smart-order/stats/daily-by-branch', {
      params: { date: selectedDate.value }
    })
    items.value = data.items || []
    totalCalls.value = data.totalCalls ?? 0
  } catch (e) {
    reportApiError(e)
    items.value = []
    totalCalls.value = 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  margin-bottom: 16px;
}
.summary {
  font-size: 14px;
  color: #606266;
}
.hint {
  font-size: 14px;
  color: #909399;
}
.loading-placeholder {
  min-height: 200px;
}
</style>
