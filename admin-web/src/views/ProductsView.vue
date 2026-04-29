<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增商品</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="price" label="价格" width="100" />
      <el-table-column prop="shelfStatus" label="上架" width="100">
        <template #default="{ row }">
          <el-tag :type="row.shelfStatus === 'ON_SHELF' ? 'success' : 'info'">
            {{ row.shelfStatus === 'ON_SHELF' ? '上架' : '下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deleted" label="已删" width="80">
        <template #default="{ row }">
          <el-tag v-if="row.deleted" type="danger">是</el-tag>
          <span v-else>否</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)" :disabled="row.deleted">编辑</el-button>
          <el-button link type="danger" @click="remove(row)" :disabled="row.deleted">删除</el-button>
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

    <el-dialog v-model="dialog" :title="editing ? '编辑商品' : '新增商品'" width="560px" @closed="resetForm">
      <el-form :model="form" label-width="88px">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="价格" required>
          <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="0.5" />
        </el-form-item>
        <el-form-item label="商品图片">
          <div class="img-actions">
            <el-button type="primary" link :loading="uploadingImages" @click="triggerFilePick">
              选择图片
            </el-button>
          </div>
          <input
            ref="multiFileRef"
            type="file"
            accept="image/jpeg,image/png,image/gif,image/webp,.jpg,.jpeg,.png,.gif,.webp"
            multiple
            class="hidden-file"
            @change="onMultiFile"
          />
          <div v-if="form.imageUrl" class="preview-wrap">
            <el-image :src="form.imageUrl" fit="cover" class="preview-img" />
          </div>
          <el-input
            v-model="form.imageUrl"
            placeholder="上传后自动填入相对路径，或直接粘贴完整图片 URL"
          />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" rows="3" />
        </el-form-item>
        <el-form-item label="上架状态">
          <el-select v-model="form.shelfStatus">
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
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api/client'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const dialog = ref(false)
const editing = ref(false)
const saving = ref(false)
const uploadingImages = ref(false)
const multiFileRef = ref(null)
const form = ref({
  name: '',
  price: 15,
  imageUrl: '',
  description: '',
  shelfStatus: 'ON_SHELF'
})
let editId = null

function triggerFilePick() {
  multiFileRef.value?.click()
}

function filterImageFiles(fileList) {
  const allowedType = new Set(['image/jpeg', 'image/png', 'image/gif', 'image/webp'])
  return Array.from(fileList || []).filter(
    (f) => allowedType.has(f.type) || /\.(jpe?g|png|gif|webp)$/i.test(f.name)
  )
}

async function onMultiFile(ev) {
  const files = filterImageFiles(ev.target.files)
  ev.target.value = ''
  if (!files.length) {
    ElMessage.warning('请选择图片文件（JPEG / PNG / GIF / WebP）')
    return
  }
  await uploadImageFiles(files)
}

async function uploadImageFiles(files) {
  uploadingImages.value = true
  try {
    const fd = new FormData()
    for (const f of files) {
      fd.append('files', f)
    }
    const { data } = await api.post('/admin/uploads/images', fd, {
      transformRequest: [
        (body, headers) => {
          delete headers['Content-Type']
          return body
        }
      ]
    })
    const urls = data.urls || []
    if (!urls.length) {
      ElMessage.error('上传未返回地址')
      return
    }
    form.value.imageUrl = urls[0]
    ElMessage.success(
      urls.length > 1 ? `已上传 ${urls.length} 张，已用第一张作为主图` : '上传成功'
    )
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    uploadingImages.value = false
  }
}

async function load() {
  loading.value = true
  try {
    const { data } = await api.get('/admin/products', {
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

function openCreate() {
  editing.value = false
  editId = null
  resetForm()
  dialog.value = true
}

function openEdit(row) {
  editing.value = true
  editId = row.id
  form.value = {
    name: row.name,
    price: Number(row.price),
    imageUrl: row.imageUrl || '',
    description: row.description || '',
    shelfStatus: row.shelfStatus
  }
  dialog.value = true
}

function resetForm() {
  form.value = {
    name: '',
    price: 15,
    imageUrl: '',
    description: '',
    shelfStatus: 'ON_SHELF'
  }
}

async function save() {
  saving.value = true
  try {
    const body = {
      name: form.value.name,
      price: form.value.price,
      imageUrl: form.value.imageUrl || '',
      description: form.value.description || '',
      shelfStatus: form.value.shelfStatus
    }
    if (editing.value && editId) {
      await api.put(`/admin/products/${editId}`, body)
      ElMessage.success('已更新')
    } else {
      await api.post('/admin/products', body)
      ElMessage.success('已创建')
    }
    dialog.value = false
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定软删除「${row.name}」？`, '确认')
    await api.delete(`/admin/products/${row.id}`)
    ElMessage.success('已删除')
    await load()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e.message)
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
.img-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  margin-bottom: 8px;
}
.hidden-file {
  display: none;
}
.preview-wrap {
  margin: 0 0 10px;
}
.preview-img {
  width: 120px;
  height: 120px;
  border-radius: 8px;
}
</style>
