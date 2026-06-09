<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增优惠券</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="72" />
      <el-table-column prop="title" label="名称" min-width="140" />
      <el-table-column label="发放渠道" width="120">
        <template #default="{ row }">{{ issueChannelLabel(row.issueChannel) }}</template>
      </el-table-column>
      <el-table-column prop="deductAmount" label="减免金额" width="110" />
      <el-table-column prop="pointsRequired" label="所需积分" width="100" />
      <el-table-column label="截止日" width="120">
        <template #default="{ row }">{{ formatDate(row.validUntil) }}</template>
      </el-table-column>
      <el-table-column label="上架时间" min-width="160">
        <template #default="{ row }">{{ formatDateTime(row.listedAt) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ON_SHELF' ? 'success' : 'info'">
            {{ row.status === 'ON_SHELF' ? '上架' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button
            v-if="row.status === 'ON_SHELF'"
            link
            type="warning"
            @click="patchStatus(row, 'OFF_SHELF')"
          >
            下架
          </el-button>
          <el-button v-else link type="success" @click="patchStatus(row, 'ON_SHELF')">上架</el-button>
        </template>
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

    <el-dialog v-model="dialog" :title="editing ? '编辑优惠券' : '新增优惠券'" width="520px" @closed="resetForm">
      <el-form :model="form" label-width="100px">
        <el-form-item label="发放渠道" required>
          <el-select v-model="form.issueChannel" style="width: 100%" @change="onIssueChannelChange">
            <el-option label="积分商城兑换" value="POINTS_MALL" />
            <el-option label="新人赠送" value="NEW_USER_GIFT" />
            <el-option label="回流赠送" value="RETURN_USER_GIFT" />
            <el-option label="生日赠送" value="BIRTHDAY_GIFT" />
          </el-select>
        </el-form-item>
        <el-form-item label="展示名称" required>
          <el-input v-model="form.title" maxlength="128" show-word-limit />
        </el-form-item>
        <el-form-item label="减免金额" required>
          <el-input-number v-model="form.deductAmount" :min="0.01" :precision="2" :step="1" />
        </el-form-item>
        <el-form-item label="所需积分" required>
          <el-input-number
            v-model="form.pointsRequired"
            :min="isGiftChannel ? 0 : 1"
            :max="isGiftChannel ? 0 : undefined"
            :disabled="isGiftChannel"
            :step="1"
            :precision="0"
          />
        </el-form-item>
        <el-form-item label="截止日期" required>
          <el-date-picker v-model="form.validUntil" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="上架时间" required>
          <el-date-picker
            v-model="form.listedAt"
            type="datetime"
            value-format="YYYY-MM-DDTHH:mm:ss"
            placeholder="选择时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="状态" required>
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="上架" value="ON_SHELF" />
            <el-option label="下架" value="OFF_SHELF" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api, { reportApiError } from '../api/client'
import { formatDate, formatDateTime } from '../utils/datetime'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const total = ref(0)
const page = ref(1)
const size = 10
const dialog = ref(false)
const editing = ref(false)
const editId = ref(null)

const form = ref({
  title: '',
  deductAmount: 1,
  pointsRequired: 1,
  validUntil: '',
  listedAt: '',
  status: 'OFF_SHELF',
  issueChannel: 'POINTS_MALL'
})

const isGiftChannel = computed(
  () => form.value.issueChannel === 'NEW_USER_GIFT' || form.value.issueChannel === 'RETURN_USER_GIFT' || form.value.issueChannel === 'BIRTHDAY_GIFT'
)

function issueChannelLabel(ch) {
  if (ch === 'NEW_USER_GIFT') return '新人赠送'
  if (ch === 'RETURN_USER_GIFT') return '回流赠送'
  if (ch === 'BIRTHDAY_GIFT') return '生日赠送'
  return '积分商城'
}

function onIssueChannelChange() {
  if (isGiftChannel.value) {
    form.value.pointsRequired = 0
  } else if (form.value.pointsRequired < 1) {
    form.value.pointsRequired = 1
  }
}

function resetForm() {
  editing.value = false
  editId.value = null
  form.value = {
    title: '',
    deductAmount: 1,
    pointsRequired: 1,
    validUntil: '',
    listedAt: '',
    status: 'OFF_SHELF',
    issueChannel: 'POINTS_MALL'
  }
}

function listedAtToIso(s) {
  if (!s) return new Date().toISOString()
  const d = new Date(s.length === 19 ? s : s.replace(' ', 'T'))
  if (Number.isNaN(d.getTime())) return new Date().toISOString()
  return d.toISOString()
}

async function load() {
  loading.value = true
  try {
    const p = Math.max(0, page.value - 1)
    const { data } = await api.get('/admin/coupons', { params: { page: p, size } })
    rows.value = data.content || []
    total.value = data.totalElements || 0
  } catch (e) {
    reportApiError(e, '加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  resetForm()
  const now = new Date()
  form.value.listedAt = formatDateTime(new Date()).replace(' ', 'T') + ':00'
  form.value.validUntil = now.toISOString().slice(0, 10)
  dialog.value = true
}

function openEdit(row) {
  editing.value = true
  editId.value = row.id
  form.value = {
    title: row.title,
    deductAmount: Number(row.deductAmount),
    pointsRequired: row.pointsRequired,
    validUntil: formatDate(row.validUntil),
    listedAt: formatDateTime(row.listedAt).replace(' ', 'T') + ':00',
    status: row.status,
    issueChannel: row.issueChannel || 'POINTS_MALL'
  }
  dialog.value = true
}

async function save() {
  if (!form.value.title.trim()) {
    ElMessage.warning('请填写名称')
    return
  }
  if (!form.value.validUntil) {
    ElMessage.warning('请选择截止日期')
    return
  }
  if (isGiftChannel.value) {
    form.value.pointsRequired = 0
  }
  saving.value = true
  const body = {
    title: form.value.title.trim(),
    deductAmount: form.value.deductAmount,
    pointsRequired: form.value.pointsRequired,
    validUntil: form.value.validUntil,
    listedAt: listedAtToIso(form.value.listedAt),
    status: form.value.status,
    issueChannel: form.value.issueChannel
  }
  try {
    if (editing.value) {
      await api.put(`/admin/coupons/${editId.value}`, body)
      ElMessage.success('已保存')
    } else {
      await api.post('/admin/coupons', body)
      ElMessage.success('已创建')
    }
    dialog.value = false
    await load()
  } catch (e) {
    reportApiError(e, '保存失败')
  } finally {
    saving.value = false
  }
}

async function patchStatus(row, status) {
  try {
    await api.patch(`/admin/coupons/${row.id}/status`, { status })
    ElMessage.success('已更新状态')
    await load()
  } catch (e) {
    reportApiError(e, '操作失败')
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
