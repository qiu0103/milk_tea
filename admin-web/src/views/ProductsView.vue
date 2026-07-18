<template>
  <div>
    <div class="toolbar">
      <el-button type="primary" @click="openCreate">新增商品</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" min-width="140" />
      <el-table-column prop="price" label="价格" width="100" />
      <el-table-column prop="inventory" label="可售库存" width="100" />
      <el-table-column prop="dailyInventory" label="每日配额" width="100" />
      <el-table-column prop="prepSeconds" label="制作时长" width="110">
        <template #default="{ row }">
          {{ row.prepSeconds }} 秒
        </template>
      </el-table-column>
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

    <el-dialog v-model="dialog" :title="editing ? '编辑商品' : '新增商品'" width="640px" @closed="resetForm">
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
        <el-form-item label="可售库存">
          <el-input-number v-model="form.inventory" :min="0" :step="1" :precision="0" />
        </el-form-item>
        <el-form-item label="每日配额">
          <el-input-number v-model="form.dailyInventory" :min="0" :step="1" :precision="0" />
        </el-form-item>
        <el-form-item label="制作时长" required>
          <el-input-number v-model="form.prepSeconds" :min="1" :max="3600" :step="30" :precision="0" />
          <span class="prep-hint">秒（1～3600）</span>
        </el-form-item>
        <el-divider content-position="left">智能点单标签</el-divider>
        <p class="tag-hint">勾选后用于智能点单推荐匹配，可按需多选；每行仅对应一个分类。</p>
        <el-form-item v-for="grp in tagGroups" :key="grp.category" :label="grp.label">
          <el-checkbox-group
            class="tag-checkbox-group"
            :model-value="tagIdsInCategory(grp.category)"
            @update:model-value="(ids) => setTagIdsInCategory(grp.category, ids)"
          >
            <el-checkbox v-for="t in grp.tags" :key="t.id" :label="t.id">
              {{ t.name }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-divider content-position="left">规格选项（每栏单选，顾客下单必选）</el-divider>
        <div class="option-toolbar">
          <el-button type="primary" link @click="addOptionGroup">添加规格栏</el-button>
        </div>
        <div v-for="(grp, gi) in form.optionGroups" :key="gi" class="option-group">
          <div class="option-group-head">
            <el-input v-model="grp.name" placeholder="栏名称，如 甜度" style="flex: 1; margin-right: 8px" />
            <el-input-number v-model="grp.sortOrder" :min="0" placeholder="排序" style="width: 110px" />
            <el-button type="danger" link @click="removeOptionGroup(gi)">删除栏</el-button>
          </div>
          <div v-for="(val, vi) in grp.values" :key="vi" class="option-value-row">
            <el-input v-model="val.label" placeholder="选项，如 七分糖" style="flex: 1" />
            <el-input-number v-model="val.sortOrder" :min="0" style="width: 100px" />
            <el-button v-if="grp.values.length > 1" type="danger" link @click="removeOptionValue(gi, vi)">
              删
            </el-button>
          </div>
          <el-button type="primary" link size="small" @click="addOptionValue(gi)">添加选项</el-button>
        </div>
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
import api, { reportApiError } from '../api/client'
import { fetchProductTags } from '../api/productTags'

const TAG_CATEGORY_LABELS = {
  category: '品类',
  temperature: '温度',
  price_tier: '价位',
  flavor: '风味',
  feature: '特色'
}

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
  shelfStatus: 'ON_SHELF',
  inventory: 0,
  dailyInventory: 0,
  prepSeconds: 180,
  optionGroups: [],
  tagIds: []
})
const tagGroups = ref([])
let editId = null

/** 将标签字典按 category 分组，供表单单选区展示。 */
function buildTagGroups(tags) {
  const byCat = {}
  for (const t of tags || []) {
    if (!byCat[t.category]) byCat[t.category] = []
    byCat[t.category].push(t)
  }
  return Object.keys(byCat)
    .sort()
    .map((category) => ({
      category,
      label: TAG_CATEGORY_LABELS[category] || category,
      tags: byCat[category]
    }))
}

async function loadTags() {
  try {
    const tags = await fetchProductTags()
    tagGroups.value = buildTagGroups(tags)
  } catch (e) {
    reportApiError(e, '加载标签失败')
  }
}

/** 当前分类下已选中的标签 ID。 */
function tagIdsInCategory(category) {
  const allowed = new Set(categoryTagIdList(category))
  return form.value.tagIds.filter((id) => allowed.has(id))
}

/** 更新某一分类的选中项，不影响其他分类。 */
function setTagIdsInCategory(category, selectedInCategory) {
  const allowed = new Set(categoryTagIdList(category))
  const others = form.value.tagIds.filter((id) => !allowed.has(id))
  form.value.tagIds = [...others, ...selectedInCategory]
}

function categoryTagIdList(category) {
  const grp = tagGroups.value.find((g) => g.category === category)
  return grp ? grp.tags.map((t) => t.id) : []
}

/** 将接口返回的 optionGroups 规整为表单可用的结构，并补齐默认 sortOrder；保留 id 以便保存时就地更新。 */
function normalizeOptionGroups(raw) {
  const list = raw && raw.length ? raw : []
  return list.map((g, gi) => ({
    id: g.id ?? null,
    name: g.name || '',
    sortOrder: typeof g.sortOrder === 'number' ? g.sortOrder : gi * 10,
    values: (g.values && g.values.length ? g.values : [{ id: null, label: '', sortOrder: 0 }]).map((v, vi) => ({
      id: v.id ?? null,
      label: v.label || '',
      sortOrder: typeof v.sortOrder === 'number' ? v.sortOrder : vi * 10
    }))
  }))
}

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
    reportApiError(e)
  } finally {
    uploadingImages.value = false
  }
}

/** 新增一行规格栏（含一个空选项），默认排序递增。 */
function addOptionGroup() {
  const n = form.value.optionGroups.length
  form.value.optionGroups.push({
    id: null,
    name: '',
    sortOrder: n * 10,
    values: [{ id: null, label: '', sortOrder: 0 }]
  })
}

/** 按索引删除一整栏规格。 */
function removeOptionGroup(gi) {
  form.value.optionGroups.splice(gi, 1)
}

/** 在某一栏下追加一个空选项。 */
function addOptionValue(gi) {
  const grp = form.value.optionGroups[gi]
  const vn = grp.values.length
  grp.values.push({ id: null, label: '', sortOrder: vn * 10 })
}

/** 删除某一栏下的某个选项。 */
function removeOptionValue(gi, vi) {
  form.value.optionGroups[gi].values.splice(vi, 1)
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
    reportApiError(e)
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
    shelfStatus: row.shelfStatus,
    inventory: Number(row.inventory ?? 0),
    dailyInventory: Number(row.dailyInventory ?? 0),
    prepSeconds: Number(row.prepSeconds ?? 180),
    optionGroups: normalizeOptionGroups(row.optionGroups),
    tagIds: (row.tags || []).map((t) => t.id)
  }
  dialog.value = true
}

function resetForm() {
  form.value = {
    name: '',
    price: 15,
    imageUrl: '',
    description: '',
    shelfStatus: 'ON_SHELF',
    inventory: 0,
    dailyInventory: 0,
    prepSeconds: 180,
    optionGroups: [],
    tagIds: []
  }
}

/** 提交前过滤空栏名与空选项文案，生成与后端 AdminOptionGroupRequest 一致的结构（含 id）。 */
function buildOptionGroupsPayload() {
  return form.value.optionGroups
    .map((g) => {
      const name = (g.name || '').trim()
      const values = (g.values || [])
        .map((v) => ({
          id: v.id ?? null,
          label: (v.label || '').trim(),
          sortOrder: v.sortOrder ?? 0
        }))
        .filter((v) => v.label.length > 0)
      return { id: g.id ?? null, name, sortOrder: g.sortOrder ?? 0, values }
    })
    .filter((g) => g.name.length > 0 && g.values.length > 0)
}

async function save() {
  saving.value = true
  try {
    const body = {
      name: form.value.name,
      price: form.value.price,
      imageUrl: form.value.imageUrl || '',
      description: form.value.description || '',
      shelfStatus: form.value.shelfStatus,
      inventory: form.value.inventory ?? 0,
      dailyInventory: form.value.dailyInventory ?? 0,
      prepSeconds: form.value.prepSeconds ?? 180,
      optionGroups: buildOptionGroupsPayload(),
      tagIds: form.value.tagIds || []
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
    reportApiError(e)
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
    if (e !== 'cancel') reportApiError(e)
  }
}

onMounted(() => {
  loadTags()
  load()
})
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
.option-toolbar {
  margin-bottom: 8px;
}
.option-group {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
}
.option-group-head {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}
.option-value-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.prep-hint {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}
.tag-hint {
  margin: -4px 0 12px;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
.tag-checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 16px;
}
.tag-checkbox-group :deep(.el-checkbox) {
  margin-right: 0;
}
</style>
