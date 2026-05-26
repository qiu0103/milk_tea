<template>
  <div class="live-screen">
    <header class="screen-header">
      <h1 class="title">网点销量实时榜</h1>
      <div class="controls">
        <el-radio-group v-model="period" size="large" @change="load">
          <el-radio-button value="DAY">今日</el-radio-button>
          <el-radio-button value="WEEK">本周</el-radio-button>
          <el-radio-button value="MONTH">本月</el-radio-button>
        </el-radio-group>
        <span v-if="periodLabel" class="period-label">{{ periodLabel }}</span>
        <span class="refresh-hint">每 5 秒刷新</span>
      </div>
    </header>

    <main class="screen-body" v-loading="loading && items.length === 0">
      <div v-if="items.length > 0" class="rank-list">
        <div
          v-for="row in items"
          :key="row.branchId"
          class="rank-card"
          :class="'rank-' + row.rank"
        >
          <div class="rank-no">{{ row.rank }}</div>
          <div class="rank-info">
            <div class="branch-name">{{ row.branchName }}</div>
            <div class="stats">
              <span class="stat">
                <em>{{ row.orderCount }}</em> 单
              </span>
              <span class="stat amount">
                ¥<em>{{ formatAmount(row.salesAmount) }}</em>
              </span>
            </div>
          </div>
        </div>
      </div>
      <div v-else-if="!loading" class="empty">当前周期暂无成交</div>
    </main>

    <footer class="screen-footer">
      <span v-if="source" class="source">数据源：{{ sourceLabel }}</span>
      <span class="updated">更新于 {{ lastUpdated }}</span>
    </footer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/client'

const REFRESH_MS = 5000

const period = ref('DAY')
const items = ref([])
const loading = ref(false)
const periodLabel = ref('')
const source = ref('')
const lastUpdated = ref('')
let timer = null

const sourceLabel = computed(() => {
  if (source.value === 'MYSQL_FALLBACK') return 'MySQL 回退'
  if (source.value === 'REDIS') return 'Redis 实时'
  return source.value
})

/** 格式化amount。 */
function formatAmount(val) {
  const n = Number(val)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}

/** 格式化time。 */
function formatTime(date) {
  return date.toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
    timeZone: 'Asia/Shanghai'
  })
}

/** 加载相关数据。 */
async function load() {
  if (loading.value && items.value.length > 0) {
    // 轮询刷新时不整页 loading，避免闪烁
  } else {
    loading.value = true
  }
  try {
    const { data } = await api.get('/admin/reports/daily-branch-top/live', {
      params: { period: period.value, limit: 3 }
    })
    items.value = data.items || []
    source.value = data.source || ''
    if (data.periodStart && data.periodEnd) {
      periodLabel.value = `${data.periodStart} ~ ${data.periodEnd}`
    } else {
      periodLabel.value = ''
    }
    lastUpdated.value = formatTime(new Date())
  } catch (e) {
    if (items.value.length === 0) {
      ElMessage.error(e.message || '加载失败')
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  timer = setInterval(load, REFRESH_MS)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.live-screen {
  min-height: 100vh;
  min-height: 100dvh;
  padding: 32px 48px;
  box-sizing: border-box;
  background: linear-gradient(160deg, #0f172a 0%, #1e293b 45%, #0f172a 100%);
  color: #f8fafc;
  display: flex;
  flex-direction: column;
}

.screen-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
  margin-bottom: 48px;
}

.title {
  margin: 0;
  font-size: 36px;
  font-weight: 700;
  letter-spacing: 2px;
}

.controls {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 20px;
}

.period-label,
.refresh-hint {
  font-size: 16px;
  color: #94a3b8;
}

.screen-body {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 420px;
}

.rank-list {
  width: 100%;
  max-width: 960px;
  display: flex;
  flex-direction: column;
  gap: 28px;
}

.rank-card {
  display: flex;
  align-items: center;
  gap: 32px;
  padding: 28px 36px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(8px);
}

.rank-card.rank-1 {
  border-color: rgba(250, 204, 21, 0.5);
  background: rgba(250, 204, 21, 0.08);
}

.rank-card.rank-2 {
  border-color: rgba(203, 213, 225, 0.4);
}

.rank-card.rank-3 {
  border-color: rgba(180, 83, 9, 0.4);
}

.rank-no {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
  font-weight: 800;
  background: rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}

.rank-1 .rank-no {
  background: linear-gradient(135deg, #facc15, #eab308);
  color: #1e293b;
}

.branch-name {
  font-size: 32px;
  font-weight: 600;
  margin-bottom: 12px;
}

.stats {
  display: flex;
  gap: 32px;
  font-size: 22px;
  color: #cbd5e1;
}

.stats em {
  font-style: normal;
  font-size: 36px;
  font-weight: 700;
  color: #f8fafc;
  margin-right: 4px;
}

.stats .amount em {
  color: #4ade80;
}

.empty {
  font-size: 28px;
  color: #64748b;
}

.screen-footer {
  margin-top: 40px;
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  color: #64748b;
}
</style>
