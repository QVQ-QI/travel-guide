<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>目的地管理</h1>
        <p>目的地是首页金刚区与景点挂靠的上级，封面会直接用在首页卡片上</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新增目的地
      </el-button>
    </div>

    <div v-loading="loading">
      <div v-if="rows.length" class="dest-grid">
        <div v-for="d in rows" :key="d.id" class="dest-card adm-card">
          <div class="dest-cover">
            <img v-if="d.coverImage" :src="d.coverImage" alt="" />
            <div v-else class="dest-cover-empty"><el-icon><MapLocation /></el-icon></div>
            <span class="dest-hot">热度 {{ d.hotLevel ?? 0 }}</span>
          </div>
          <div class="dest-body">
            <div class="dest-name">{{ d.name }}</div>
            <div class="dest-loc">{{ [d.province, d.city].filter(Boolean).join(' · ') || '未填写地区' }}</div>
            <div class="dest-desc">{{ d.description || '暂无简介' }}</div>
            <div class="dest-actions">
              <el-button size="small" @click="openDialog(d)">编辑</el-button>
              <el-button size="small" type="danger" plain @click="remove(d)">删除</el-button>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else description="还没有目的地，先新增一个" />
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑目的地' : '新增目的地'" width="540px">
      <el-form label-width="80px">
        <el-form-item label="名称"><el-input v-model="form.name" placeholder="如 杭州" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="省份"><el-input v-model="form.province" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="城市" label-width="60px"><el-input v-model="form.city" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="介绍">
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
        </el-form-item>
        <el-form-item label="热度">
          <el-slider v-model="form.hotLevel" :min="0" :max="10" show-stops style="width: 100%" />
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
import { ElMessage, ElMessageBox } from 'element-plus'
import { resourceApi } from '../../api'
import { useUserStore } from '../../stores/user'

const store = useUserStore()
const rows = ref([])
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})

const uploadUrl = '/api/upload/image'
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + store.token }))

function beforeUpload(file) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}

function onCover(res) {
  const url = res && res.data ? res.data.url : null
  if (!url) return ElMessage.error('封面上传失败')
  form.value.coverImage = url
  ElMessage.success('封面上传成功')
}

async function load() {
  loading.value = true
  try {
    rows.value = await resourceApi.adminDestinations()
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  form.value = row ? { ...row } : { hotLevel: 5 }
  dialog.value = true
}

async function save() {
  if (!form.value.name) return ElMessage.warning('请填写目的地名称')
  saving.value = true
  try {
    await resourceApi.saveDestination(form.value)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`删除「${row.name}」后，其下景点将失去归属，确定？`, '删除目的地', { type: 'warning' })
  } catch { return }
  await resourceApi.delDestination(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.dest-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(258px, 1fr)); gap: 14px; }
.dest-card { overflow: hidden; transition: box-shadow var(--dur), transform var(--dur); }
.dest-card:hover { box-shadow: var(--sh-2); transform: translateY(-2px); }
.dest-cover { position: relative; height: 132px; background: var(--surface-2); }
.dest-cover img { width: 100%; height: 100%; object-fit: cover; }
.dest-cover-empty { height: 100%; display: grid; place-items: center; color: var(--ink-400); font-size: 26px; }
.dest-hot {
  position: absolute; right: 10px; top: 10px;
  background: rgba(11, 79, 69, .78); color: #fff;
  font-size: 11px; padding: 2px 9px; border-radius: 999px;
  backdrop-filter: blur(4px);
}
.dest-body { padding: 13px 16px 15px; }
.dest-name { font-weight: 700; font-size: 15px; }
.dest-loc { font-size: 11.5px; color: var(--ink-400); margin-top: 2px; }
.dest-desc {
  font-size: 12.5px; color: var(--ink-500); line-height: 1.6; margin-top: 8px; height: 40px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.dest-actions { display: flex; gap: 8px; margin-top: 12px; }

.cover-uploader :deep(.el-upload) { display: block; }
.cover-thumb { width: 180px; height: 112px; object-fit: cover; border-radius: 9px; border: 1px solid var(--line); cursor: pointer; display: block; }
.upload-empty {
  width: 180px; height: 112px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px;
  border: 1px dashed var(--line); border-radius: 9px; color: var(--ink-400); font-size: 12px; cursor: pointer;
}
.upload-empty:hover { border-color: var(--brand-500); color: var(--brand-600); }
.upload-empty .el-icon { font-size: 20px; }
</style>
