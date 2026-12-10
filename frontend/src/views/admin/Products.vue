<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>票种与库存</h1>
        <p>库存为 0 时前台不可下单；售价变动实时生效，不影响历史订单</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新增票种
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="keyword" placeholder="搜索票种名称" clearable style="width: 220px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="spotFilter" placeholder="全部景点" clearable style="width: 180px">
        <el-option v-for="s in spots" :key="s.id" :label="s.name" :value="s.id" />
      </el-select>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ filtered.length }} 个票种</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="filtered" stripe v-loading="loading">
        <el-table-column prop="name" label="票种名称" min-width="200" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag effect="plain" size="small">{{ TYPE[row.productType] || '其他' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="所属景点" width="150">
          <template #default="{ row }">{{ spotName(row.spotId) }}</template>
        </el-table-column>
        <el-table-column label="售价" width="110">
          <template #default="{ row }">
            <span class="price">¥{{ row.price }}</span>
            <span v-if="row.originalPrice && row.originalPrice > row.price" class="orig">¥{{ row.originalPrice }}</span>
          </template>
        </el-table-column>
        <el-table-column label="库存" width="110">
          <template #default="{ row }">
            <span :style="{ color: row.stock <= 0 ? 'var(--danger)' : (row.stock < 10 ? 'var(--warning)' : 'var(--ink-700)'), fontWeight: 600 }">
              {{ row.stock }}
            </span>
            <span v-if="row.stock <= 0" class="sold-out">售罄</span>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="销量" width="90" />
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

    <el-dialog v-model="dialog" :title="form.id ? '编辑票种' : '新增票种'" width="560px">
      <el-form label-width="90px">
        <el-form-item label="名称"><el-input v-model="form.name" placeholder="如 西湖游船成人票" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.productType" style="width: 100%">
            <el-option :value="1" label="门票" />
            <el-option :value="2" label="联票" />
            <el-option :value="3" label="讲解" />
            <el-option :value="4" label="景区交通" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属景点">
          <el-select v-model="form.spotId" style="width: 100%">
            <el-option v-for="s in spots" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="售价">
              <el-input-number v-model="form.price" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原价" label-width="60px">
              <el-input-number v-model="form.originalPrice" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="库存">
              <el-input-number v-model="form.stock" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" label-width="60px">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="使用说明">
          <el-input v-model="form.useRule" type="textarea" :rows="2" placeholder="如：凭二维码入园，当日有效" />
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

const TYPE = { 1: '门票', 2: '联票', 3: '讲解', 4: '景区交通' }

const rows = ref([])
const spots = ref([])
const keyword = ref('')
const spotFilter = ref(null)
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})

const filtered = computed(() => {
  const k = keyword.value.trim()
  return rows.value.filter(r => {
    if (spotFilter.value && r.spotId !== spotFilter.value) return false
    if (k && !(r.name || '').includes(k)) return false
    return true
  })
})

const spotName = id => (spots.value.find(s => s.id === id) || {}).name || '—'

async function load() {
  loading.value = true
  try {
    rows.value = await resourceApi.adminProducts()
    spots.value = await resourceApi.adminSpots()
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  form.value = row
    ? { ...row }
    : { productType: 1, price: 0, stock: 100, status: 1, spotId: spots.value[0]?.id }
  dialog.value = true
}

async function save() {
  if (!form.value.name) return ElMessage.warning('请填写票种名称')
  if (!form.value.spotId) return ElMessage.warning('请选择所属景点')
  saving.value = true
  try {
    await resourceApi.saveProduct(form.value)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除票种「${row.name}」？`, '删除票种', { type: 'warning' })
  } catch { return }
  await resourceApi.delProduct(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.orig { font-size: 11.5px; color: var(--ink-400); text-decoration: line-through; margin-left: 5px; }
.sold-out { font-size: 11px; color: var(--danger); margin-left: 4px; }
</style>
