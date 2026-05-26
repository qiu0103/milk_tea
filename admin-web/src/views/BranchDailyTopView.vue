<template>
  <div>
    <div class="toolbar">
      <el-radio-group v-model="period" @change="onPeriodChange">
        <el-radio-button value="DAY">日</el-radio-button>
        <el-radio-button value="WEEK">周</el-radio-button>
        <el-radio-button value="MONTH">月</el-radio-button>
      </el-radio-group>

      <el-date-picker
        v-model="selectedValue"
        :type="pickerType"
        value-format="YYYY-MM-DD"
        placeholder="选择时间"
        :disabled-date="disableFuture"
        @change="load"
      />

      <span v-if="periodLabel" class="period-label">{{ periodLabel }}</span>
    </div>

    <el-table v-if="items.length > 0" :data="items" v-loading="loading" border stripe>
      <el-table-column prop="rank" label="名次" width="80" align="center" />
      <el-table-column prop="branchName" label="网点名称" min-width="160" />
      <el-table-column prop="orderCount" label="订单数" width="120" align="right" />
      <el-table-column label="成交总额" width="140" align="right">
        <template #default="{ row }">
          ¥{{ formatAmount(row.salesAmount) }}
        </template>
      </el-table-column>
    </el-table>

    <el-empty v-else-if="!loading" :description="emptyDescription" />

    <div v-if="loading && items.length === 0" v-loading="true" class="loading-placeholder" />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/client'

/** 处理 todayShanghai 逻辑。 */
function todayShanghai() {
  return new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' })
}

/** 解析date。 */
function parseDate(str) {
  const [y, m, d] = str.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/** 格式化date。 */
function formatDate(date) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

/** 处理 mondayOf 逻辑。 */
function mondayOf(dateStr) {
  const date = parseDate(dateStr)
  const day = date.getDay()
  const diff = day === 0 ? -6 : 1 - day
  date.setDate(date.getDate() + diff)
  return formatDate(date)
}

/** 处理 firstDayOfMonth 逻辑。 */
function firstDayOfMonth(dateStr) {
  const date = parseDate(dateStr)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-01`
}

/** 禁用future。 */
function disableFuture(date) {
  const todayStr = todayShanghai()
  const today = parseDate(todayStr)

  if (period.value === 'DAY') {
    return date.getTime() > today.getTime()
  }
  if (period.value === 'WEEK') {
    const monday = parseDate(mondayOf(formatDate(date)))
    return monday.getTime() > today.getTime()
  }
  const monthStart = parseDate(firstDayOfMonth(formatDate(date)))
  const currentMonthStart = parseDate(firstDayOfMonth(todayStr))
  return monthStart.getTime() > currentMonthStart.getTime()
}

/** 格式化amount。 */
function formatAmount(val) {
  const n = Number(val)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

/** 处理 defaultSelectedValue 逻辑。 */
function defaultSelectedValue() {
  const today = todayShanghai()
  if (period.value === 'WEEK') return mondayOf(today)
  if (period.value === 'MONTH') return firstDayOfMonth(today)
  return today
}

const period = ref('DAY')
const selectedValue = ref(defaultSelectedValue())
const items = ref([])
const loading = ref(false)
const periodLabel = ref('')

const pickerType = computed(() => {
  if (period.value === 'WEEK') return 'week'
  if (period.value === 'MONTH') return 'month'
  return 'date'
})

const emptyDescription = computed(() => {
  if (period.value === 'WEEK') return '该周暂无成交订单'
  if (period.value === 'MONTH') return '该月暂无成交订单'
  return '该日暂无成交订单'
})

/** 处理周期变更。 */
function onPeriodChange() {
  selectedValue.value = defaultSelectedValue()
  periodLabel.value = ''
  load()
}

/** 加载相关数据。 */
async function load() {
  if (!selectedValue.value) return
  loading.value = true
  items.value = []
  try {
    const { data } = await api.get('/admin/reports/daily-branch-top', {
      params: {
        period: period.value,
        date: selectedValue.value,
        limit: 3
      }
    })
    items.value = data.items || []
    if (data.periodStart && data.periodEnd) {
      periodLabel.value = `统计周期：${data.periodStart} ~ ${data.periodEnd}`
    } else {
      periodLabel.value = ''
    }
  } catch (e) {
    ElMessage.error(e.message)
    items.value = []
    periodLabel.value = ''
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
.period-label {
  font-size: 14px;
  color: #909399;
}
.loading-placeholder {
  min-height: 200px;
}
</style>
