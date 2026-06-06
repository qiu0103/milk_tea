<template>
  <div>
    <div class="toolbar" v-if="isHq">
      <el-button type="primary" @click="importDialog = true">导入订单</el-button>
      <el-button @click="downloadTemplate">下载 CSV 模板</el-button>
      <el-select
        v-model="branchFilter"
        placeholder="筛选网点"
        clearable
        filterable
        style="width: 200px; margin-left: 12px"
        @change="reloadPageOne"
      >
        <el-option v-for="b in branches" :key="b.id" :label="b.name" :value="b.id" />
      </el-select>
    </div>

    <el-table :data="rows" v-loading="loading" border stripe @row-click="onRowClick">
      <el-table-column prop="orderNo" label="订单号" min-width="180" />
      <el-table-column v-if="isHq" prop="branchName" label="网点" width="140" />
      <el-table-column prop="userId" label="用户ID" width="100" />
      <el-table-column prop="status" label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="adminStatusTagType(row.status)">
            {{ adminStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="实付" width="100">
        <template #default="{ row }">¥{{ orderPayable(row) }}</template>
      </el-table-column>
      <el-table-column label="创建时间" min-width="160">
        <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
      </el-table-column>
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
        <p v-if="detail.branchName"><b>网点</b> {{ detail.branchName }}</p>
        <p><b>创建</b> {{ formatDateTime(detail.createdAt) }}</p>
        <p><b>商品金额</b> ¥{{ formatMoney(detail.subtotalAmount ?? detail.totalAmount) }}</p>
        <p v-if="couponUsed(detail)">
          <b>优惠券</b> {{ detail.selectedCouponTitle || '已使用' }}（-¥{{ formatMoney(detail.couponDiscount) }}）
        </p>
        <p><b>实付金额</b> ¥{{ formatMoney(detail.payableAmount ?? detail.totalAmount) }}</p>
        <p v-if="detail.paidAt"><b>支付时间</b> {{ formatDateTime(detail.paidAt) }}</p>
        <p v-if="detail.estimatedPickupAt"><b>预估取餐</b> {{ formatDateTime(detail.estimatedPickupAt) }}</p>
        <p v-if="detail.pickedUpAt"><b>取餐时间</b> {{ formatDateTime(detail.pickedUpAt) }}</p>
        <el-button
          v-if="isPreparing(detail.status)"
          type="primary"
          :loading="pickUpLoading"
          @click="confirmPickUp"
        >
          确认已取餐
        </el-button>
        <el-divider />
        <div v-for="it in detail.items" :key="it.id" class="line">
          <div>{{ it.productNameSnapshot }} × {{ it.quantity }} ＝ ¥{{ it.lineTotal }}</div>
          <div v-if="optionLine(it.optionsSnapshot)" class="line-sub">{{ optionLine(it.optionsSnapshot) }}</div>
        </div>
      </template>
    </el-drawer>

    <el-dialog
      v-model="importDialog"
      title="导入订单（Excel）"
      width="520px"
      destroy-on-close
      append-to-body
      :lock-scroll="false"
      :close-on-click-modal="!importSubmitting"
      :close-on-press-escape="!importSubmitting"
      :show-close="!importSubmitting"
      :before-close="onImportDialogBeforeClose"
      @closed="resetImport"
    >
      <div
        class="import-dialog-body"
        v-loading="importSubmitting"
        :element-loading-text="importProgressText"
      >
      <p class="import-hint">
        请使用「下载模板」获取 .xlsx，按首行表头填写；也支持 UTF-8 CSV。必填列：<code>username</code>、<code>status</code>、<code>product_id</code>、<code>quantity</code>；可选
        <code>order_group</code>（同值合并为一单）、<code>option_value_ids</code>（逗号分隔）、<code>paid_at</code>、<code>cancelled_at</code>。
      </p>
      <el-upload
        ref="uploadRef"
        :auto-upload="false"
        :limit="1"
        :disabled="importSubmitting"
        accept=".xlsx,.csv,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,text/csv"
        :on-change="onImportFileChange"
      >
        <el-button type="primary" :disabled="importSubmitting">选择文件</el-button>
      </el-upload>
      <div v-if="importResult" class="import-result">
        <p>成功 {{ importResult.successCount }} 笔，失败 {{ importResult.failCount }} 笔。</p>
        <p v-if="importResult.completedAt" class="import-completed-at">完成时间：{{ formatDateTime(importResult.completedAt) }}</p>
        <el-table v-if="importResult.errors.length" :data="importResult.errors" border size="small" max-height="240">
          <el-table-column prop="row" label="首行号" width="90" />
          <el-table-column prop="message" label="原因" />
        </el-table>
      </div>
      </div>
      <template #footer>
        <el-button :disabled="importSubmitting" @click="importDialog = false">关闭</el-button>
        <el-button type="primary" :loading="importSubmitting" @click="submitImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import api, { reportApiError } from '../api/client'
import { formatDateTime } from '../utils/datetime'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isHq = computed(() => auth.isHeadquarters)

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)
const pickUpLoading = ref(false)

const importDialog = ref(false)
const importSubmitting = ref(false)
const importFile = ref(null)
const uploadRef = ref(null)
const importResult = ref(null)

const importProgressText = ref('正在导入订单数据，请勿关闭窗口或重复提交')

const POLL_INTERVAL_MS = 1000
const POLL_DEADLINE_MS = 30 * 60 * 1000

const branches = ref([])
const branchFilter = ref()

async function loadBranches() {
  if (!isHq.value) return
  try {
    const { data } = await api.get('/admin/branches')
    branches.value = data || []
  } catch {
    branches.value = []
  }
}

function reloadPageOne() {
  page.value = 1
  load()
}

function onImportFileChange(file) {
  importFile.value = file.raw || null
}

function onImportDialogBeforeClose(done) {
  if (importSubmitting.value) {
    ElMessage.warning('订单正在导入，请稍候')
    return
  }
  done()
}

function resetImport() {
  importProgressText.value = '正在导入订单数据，请勿关闭窗口或重复提交'

}

async function downloadTemplate() {
  try {
    const { data } = await api.get('/admin/orders/import/template', { responseType: 'blob' })
    const url = URL.createObjectURL(data)
    const a = document.createElement('a')
    a.href = url
    a.download = 'order-import-template.xlsx'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e) {
    reportApiError(e)
  }
}

async function submitImport() {
  if (!importFile.value) {
    ElMessage.warning('请先选择 Excel 或 CSV 文件')
    return
  }
  importSubmitting.value = true
  importResult.value = null
  importProgressText.value = '正在提交导入任务…'
  try {
    const form = new FormData()
    form.append('file', importFile.value)
    const { data: accepted } = await api.post('/admin/orders/import', form, {
      timeout: 120000,
      transformRequest: [(body, headers) => {
        delete headers['Content-Type']
        return body
      }]
    })
    const jobId = accepted.jobId
    if (!jobId) {
      throw new Error('服务器未返回任务编号')
    }
    const deadline = Date.now() + POLL_DEADLINE_MS
    let lastStatus = null
    while (Date.now() < deadline) {
      const { data } = await api.get(`/admin/orders/import/jobs/${jobId}`, { timeout: 30000 })
      lastStatus = data
      if (data.totalOrderGroups > 0) {
        importProgressText.value = `正在导入 ${data.processedOrderGroups} / ${data.totalOrderGroups} 单…`
      } else {
        importProgressText.value = '正在解析并导入，请稍候…'
      }
      if (data.status === 'COMPLETED' && data.result) {
        importResult.value = data.result
        if (data.result.failCount === 0) {
          ElMessage.success(`导入完成，成功 ${data.result.successCount} 笔`)
        } else {
          ElMessage.warning(`部分失败：成功 ${data.result.successCount}，失败 ${data.result.failCount}`)
        }
        await load()
        return
      }
      if (data.status === 'FAILED') {
        ElMessage.error(data.errorMessage || '导入失败')
        return
      }
      await new Promise((r) => setTimeout(r, POLL_INTERVAL_MS))
    }
    if (lastStatus?.status === 'RUNNING') {
      ElMessage.error('等待结果超时，若数据量大请稍后刷新订单列表确认是否已入库')
    }
  } catch (e) {
    if (e.status === 409) {
      ElMessage.warning(e.message || '已有导入任务进行中')
    } else {
      reportApiError(e)
    }
  } finally {
    importSubmitting.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value - 1, size: size.value }
    let url = '/admin/orders'
    if (isHq.value) {
      if (branchFilter.value) params.branchId = branchFilter.value
    } else {
      url = '/admin/my-branch/orders'
    }
    const { data } = await api.get(url, { params })
    rows.value = data.content
    total.value = data.totalElements
  } catch (e) {
    reportApiError(e)
  } finally {
    loading.value = false
  }
}

function formatMoney(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : (v ?? '0.00')
}

function orderPayable(row) {
  return formatMoney(row.payableAmount != null ? row.payableAmount : row.totalAmount)
}

function couponUsed(detail) {
  return Number(detail.couponDiscount) > 0 || !!detail.selectedUserCouponId
}

function isPreparing(status) {
  return status === 'PREPARING'
}

function isPickedUpLike(status) {
  return status === 'PICKED_UP' || status === 'PAID'
}

function adminStatusLabel(status) {
  if (isPreparing(status)) return '制作中'
  if (isPickedUpLike(status)) return '已取餐'
  if (status === 'CANCELLED') return '已取消'
  if (status === 'USER_CANCELLED_AFTER_PAY') return '已退单'
  return '待支付'
}

function adminStatusTagType(status) {
  if (isPreparing(status)) return 'warning'
  if (isPickedUpLike(status)) return 'success'
  if (status === 'CANCELLED') return 'info'
  if (status === 'USER_CANCELLED_AFTER_PAY') return 'info'
  return 'warning'
}

async function confirmPickUp() {
  if (!detail.value?.id) return
  pickUpLoading.value = true
  try {
    const base = isHq.value ? '/admin/orders' : '/admin/my-branch/orders'
    const { data } = await api.post(`${base}/${detail.value.id}/pick-up`)
    detail.value = data
    ElMessage.success('已确认取餐')
    await load()
  } catch (e) {
    reportApiError(e)
  } finally {
    pickUpLoading.value = false
  }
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
    const base = isHq.value ? '/admin/orders' : '/admin/my-branch/orders'
    const { data } = await api.get(`${base}/${row.id}`)
    detail.value = data
    drawer.value = true
  } catch (e) {
    reportApiError(e)
  }
}

onMounted(async () => {
  await loadBranches()
  await load()
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 16px;
  display: flex;
  gap: 8px;
}
.import-dialog-body {
  min-height: 120px;
}
.import-hint {
  font-size: 13px;
  color: #606266;
  line-height: 1.5;
  margin: 0 0 12px;
}
.import-result {
  margin-top: 16px;
}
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
