<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增网点</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="名称" min-width="120" />
      <el-table-column prop="code" label="编码" width="110" />
      <el-table-column prop="phone" label="电话" width="120" />
      <el-table-column prop="status" label="营业" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'OPEN' ? 'success' : 'info'">
            {{ row.status === 'OPEN' ? '营业' : '停业' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="openAccount(row)">登录账号</el-button>
          <el-button link type="danger" @click="softDel(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="creating ? '新增网点' : '编辑网点'" width="520px">
      <el-form :model="form" label-width="88px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="编码">
          <el-input v-model="form.code" placeholder="可空，唯一" />
        </el-form-item>
        <el-form-item label="地址">
          <el-input v-model="form.address" />
        </el-form-item>
        <el-form-item label="电话">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="营业" value="OPEN" />
            <el-option label="停业" value="CLOSED" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="acctDialog" title="网点账号" width="460px">
      <p class="muted">同一网点仅能绑定一个后台账号。</p>
      <el-form label-width="96px">
        <el-form-item label="用户名">
          <el-input v-model="acctUser" placeholder="新账号用户名" />
        </el-form-item>
        <el-form-item label="初始密码">
          <el-input v-model="acctPass" type="password" placeholder="不少于 6 位" />
        </el-form-item>
      </el-form>
      <el-divider />
      <el-form label-width="96px">
        <el-form-item label="重置密码">
          <el-input v-model="resetPass" type="password" />
        </el-form-item>
        <el-form-item label="">
          <el-button type="warning" plain @click="doResetPwd">为该网点重置密码</el-button>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="acctDialog = false">关闭</el-button>
        <el-button type="primary" @click="doCreateAcct">创建账号</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/client'

const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const creating = ref(false)
const saving = ref(false)
const form = ref({
  name: '',
  code: '',
  address: '',
  phone: '',
  status: 'OPEN',
  sortOrder: 0
})
let editId = null

const acctDialog = ref(false)
let acctBranchId = null
const acctUser = ref('')
const acctPass = ref('')
const resetPass = ref('')

/** 加载相关数据。 */
async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/branches')
    rows.value = data
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    loading.value = false
  }
}

/** 打开新建弹窗。 */
function openCreate() {
  creating.value = true
  editId = null
  form.value = { name: '', code: '', address: '', phone: '', status: 'OPEN', sortOrder: 0 }
  dialog.value = true
}

/** 打开编辑弹窗。 */
function openEdit(row) {
  creating.value = false
  editId = row.id
  form.value = {
    name: row.name,
    code: row.code || '',
    address: row.address || '',
    phone: row.phone || '',
    status: row.status,
    sortOrder: row.sortOrder ?? 0
  }
  dialog.value = true
}

/** 保存相关数据。 */
async function save() {
  saving.value = true
  try {
    const body = { ...form.value }
    if (creating.value) {
      await api.post('/admin/branches', body)
      ElMessage.success('已创建')
    } else {
      await api.patch(`/admin/branches/${editId}`, body)
      ElMessage.success('已更新')
    }
    dialog.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

/** 软删除del。 */
async function softDel(row) {
  try {
    await ElMessageBox.confirm(`确定逻辑删除网点「${row.name}」？`, '确认')
    await api.delete(`/admin/branches/${row.id}`)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
  }
}

/** 打开账号。 */
function openAccount(row) {
  acctBranchId = row.id
  acctUser.value = ''
  acctPass.value = ''
  resetPass.value = ''
  acctDialog.value = true
}

/** 处理 doCreateAcct 逻辑。 */
async function doCreateAcct() {
  try {
    await api.post(`/admin/branches/${acctBranchId}/accounts`, {
      username: acctUser.value.trim(),
      password: acctPass.value
    })
    ElMessage.success('已创建网点账号')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

/** 处理 doResetPwd 逻辑。 */
async function doResetPwd() {
  try {
    await api.post(`/admin/branches/${acctBranchId}/accounts/reset-password`, {
      password: resetPass.value
    })
    ElMessage.success('密码已重置')
  } catch (e) {
    ElMessage.error(e.message)
  }
}

onMounted(load)
</script>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}
.muted {
  font-size: 13px;
  color: #888;
}
</style>
