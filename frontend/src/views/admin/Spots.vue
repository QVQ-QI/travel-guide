<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>景点管理</h1>
        <p>封面与图集会直接展示在前台景点详情页的轮播中，建议 3:2 横图</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新增景点
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="keyword" placeholder="搜索景点名称或地址" clearable style="width: 260px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ filtered.length }} 个景点</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="filtered" stripe v-loading="loading">
        <el-table-column label="景点" min-width="260">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:12px">
              <img v-if="row.coverImage" :src="row.coverImage" class="sp-cover" alt="" />
              <div v-else class="sp-cover sp-empty"><el-icon><Picture /></el-icon></div>
              <div style="min-width:0">
                <div style="font-weight:600">{{ row.name }}</div>
                <div style="font-size:11.5px;color:var(--ink-400)">{{ row.address || '未填写地址' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="openTime" label="开放时间" width="140" />
        <el-table-column label="参考价" width="100">
          <template #default="{ row }"><span class="price">¥{{ row.ticketPrice ?? '—' }}</span></template>
        </el-table-column>
        <el-table-column label="评分" width="90">
          <template #default="{ row }">
            <span style="color:var(--accent-600);font-weight:700">{{ row.rating ?? '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="dialog" :title="form.id ? '编辑景点' : '新增景点'" width="660px" top="6vh">
      <el-form label-width="86px">
        <el-row :gutter="14">
          <el-col :span="12">
            <el-form-item label="名称"><el-input v-model="form.name" placeholder="如 西湖" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目的地">
              <el-select v-model="form.destinationId" style="width: 100%">
                <el-option v-for="d in dests" :key="d.id" :label="d.name" :value="d.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="地址"><el-input v-model="form.address" /></el-form-item>
        <el-form-item label="简介">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>

        <el-form-item label="封面">
          <el-upload
            :action="uploadUrl"
            :headers="uploadHeaders"
            :show-file-list="false"
            :on-success="onCover"
            :before-upload="beforeUpload"
            class="cover-uploader"
          >
            <img v-if="form.coverImage" :src="form.coverImage" class="cover-thumb" alt="封面" />
            <div v-else class="upload-empty"><el-icon><Plus /></el-icon><span>上传封面</span></div>
          </el-upload>
          <div class="adm-form-tip" style="margin-left: 14px">建议 1200×800，5MB 以内</div>
        </el-form-item>

        <el-form-item label="图集">
          <div class="gallery-uploader">
            <div v-for="(img, i) in form.images" :key="i" class="g-item">
              <img :src="img" alt="" />
              <span class="g-del" @click="form.images.splice(i, 1)">×</span>
            </div>
            <el-upload
              :action="uploadUrl"
              :headers="uploadHeaders"
              :show-file-list="false"
              :on-success="onGallery"
              :before-upload="beforeUpload"
              multiple
            >
              <div class="upload-empty small"><el-icon><Plus /></el-icon></div>
            </el-upload>
          </div>
        </el-form-item>

        <el-row :gutter="14">
          <el-col :span="8">
            <el-form-item label="参考价">
              <el-input-number v-model="form.ticketPrice" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="评分" label-width="60px">
              <el-input-number v-model="form.rating" :min="0" :max="5" :precision="1" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态" label-width="60px">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="开放时间"><el-input v-model="form.openTime" placeholder="如 07:30-18:00" /></el-form-item>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { resourceApi } from '../../api'
import { useUserStore } from '../../stores/user'

const store = useUserStore()
const rows = ref([])
const dests = ref([])
const keyword = ref('')
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})

const filtered = computed(() => {
  const k = keyword.value.trim()
  if (!k) return rows.value
  return rows.value.filter(r => (r.name || '').includes(k) || (r.address || '').includes(k))
})

const uploadUrl = '/api/upload/image'
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + store.token }))
const pickUrl = res => (res && res.data ? res.data.url : null)

function beforeUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

function onCover(res) {
  const url = pickUrl(res)
  if (!url) return ElMessage.error('封面上传失败')
  form.value.coverImage = url
  ElMessage.success('封面上传成功')
}

function onGallery(res) {
  const url = pickUrl(res)
  if (!url) return ElMessage.error('图片上传失败')
  if (!form.value.images) form.value.images = []
  form.value.images.push(url)
}

async function load() {
  loading.value = true
  try {
    rows.value = await resourceApi.adminSpots()
    dests.value = await resourceApi.adminDestinations()
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    form.value = { ...row, images: [] }
    dialog.value = true
    // 列表不返回图集，单独取一次详情
    resourceApi.spotDetail(row.id).then(d => {
      form.value.images = d.images || []
    }).catch(() => {})
  } else {
    form.value = { status: 1, rating: 5, images: [], ticketPrice: 0 }
    dialog.value = true
  }
}

async function save() {
  if (!form.value.name) return ElMessage.warning('请填写景点名称')
  if (!form.value.destinationId) return ElMessage.warning('请选择所属目的地')
  saving.value = true
  try {
    await resourceApi.saveSpot(form.value)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」会同时删除其票种，确定？`, '删除景点', { type: 'warning' })
  } catch { return }
  await resourceApi.delSpot(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.sp-cover { width: 66px; height: 44px; border-radius: 7px; object-fit: cover; flex-shrink: 0; border: 1px solid var(--line-soft); }
.sp-empty { display: grid; place-items: center; background: var(--surface-2); color: var(--ink-400); }

.cover-uploader :deep(.el-upload) { display: block; }
.cover-thumb { width: 180px; height: 120px; object-fit: cover; border-radius: 9px; border: 1px solid var(--line); cursor: pointer; display: block; }
.upload-empty {
  width: 180px; height: 120px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px;
  border: 1px dashed var(--line); border-radius: 9px; color: var(--ink-400); font-size: 12px; cursor: pointer;
  transition: border-color .2s, color .2s;
}
.upload-empty:hover { border-color: var(--brand-500); color: var(--brand-600); }
.upload-empty .el-icon { font-size: 20px; }
.upload-empty.small { width: 78px; height: 78px; }

.gallery-uploader { display: flex; flex-wrap: wrap; gap: 8px; }
.g-item { position: relative; width: 78px; height: 78px; border-radius: 8px; overflow: hidden; }
.g-item img { width: 100%; height: 100%; object-fit: cover; display: block; }
.g-del {
  position: absolute; right: 2px; top: 2px; width: 18px; height: 18px; line-height: 16px; text-align: center;
  background: rgba(0, 0, 0, .58); color: #fff; border-radius: 50%; font-size: 14px; cursor: pointer;
}
.g-del:hover { background: var(--danger); }
</style>
