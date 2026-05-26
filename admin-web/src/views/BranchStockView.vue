<template>
  <div>
    <el-table :data="rows" v-loading="loading" border stripe>
      <el-table-column prop="productId" label="商品ID" width="90" />
      <el-table-column prop="productName" label="名称" min-width="160" />
      <el-table-column prop="sellableStatus" label="本店上架" width="110">
        <template #default="{ row }">
          <el-tag :type="row.sellableStatus === 'ONLINE' ? 'success' : 'info'">
            {{ row.sellableStatus === 'ONLINE' ? '可售' : '停售' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="inventory" label="库存" width="90" />
      <el-table-column prop="dailyInventory" label="日配额" width="90" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">调整</el-button>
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

    <el-dialog v-model="dialog" title="分店库存与可售" width="420px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="库存">
          <el-input-number v-model="form.inventory" :min="0" />
        </el-form-item>
        <el-form-item label="每日配额">
          <el-input-number v-model="form.dailyInventory" :min="0" />
        </el-form-item>
        <el-form-item label="本店可售">
          <el-select v-model="form.sellableStatus">
            <el-option label="可售 ONLINE" value="ONLINE" />
            <el-option label="停售 OFFLINE" value="OFFLINE" />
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
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api/client'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
let editPid = null
const form = ref({ inventory: 0, dailyInventory: 0, sellableStatus: 'ONLINE' })

/** 加载相关数据。 */
async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/my-branch/products', {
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

/** 打开编辑弹窗。 */
function openEdit(row) {
  editPid = row.productId
  form.value = {
    inventory: row.inventory,
    dailyInventory: row.dailyInventory,
    sellableStatus: row.sellableStatus === 'OFFLINE' ? 'OFFLINE' : 'ONLINE'
  }
  dialog.value = true
}

/** 保存相关数据。 */
async function save() {
  saving.value = true
  try {
    await api.put(`/admin/my-branch/products/${editPid}`, form.value)
    ElMessage.success('已保存')
    dialog.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
</style>
