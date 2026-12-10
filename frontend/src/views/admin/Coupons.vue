<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>优惠券管理</h1>
        <p>发券活动在这里配置；停发后不再出现在领券中心，已领的券仍可正常使用</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新建优惠券
      </el-button>
    </div>

    <div class="adm-toolbar">
      <el-input v-model="keyword" placeholder="搜索券名" clearable style="width: 220px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ filtered.length }} 张券</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="filtered" stripe v-loading="loading">
        <el-table-column label="券名" min-width="150">
          <template #default="{ row }">
            <div class="cp-name">{{ row.name }}</div>
            <div v-if="row.remark" class="cp-remark">{{ row.remark }}</div>
          </template>
        </el-table-column>
        <el-table-column label="优惠" min-width="168">
          <template #default="{ row }">
            <span class="cp-desc">{{ row.desc }}</span>
          </template>
        </el-table-column>
        <el-table-column label="范围" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.scope === 1" size="small" effect="plain" type="warning">{{ row.scopeName || '指定景点' }}</el-tag>
            <span v-else class="cp-plain">全场</span>
          </template>
        </el-table-column>
        <el-table-column label="领取/发行" width="90">
          <template #default="{ row }">
            <span class="cp-num">{{ row.taken }}</span>
            <span class="cp-plain"> / {{ row.total > 0 ? row.total : '不限' }}</span>
            <div class="cp-plain" style="font-size: 11px">已用 {{ row.used }}</div>
          </template>
        </el-table-column>
        <el-table-column label="有效期" width="132">
          <template #default="{ row }">
            <div class="cp-date">{{ day(row.startTime) }} 起</div>
            <div class="cp-date">至 {{ day(row.endTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '可领' : '停发' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="148" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="toggle(row)">
              {{ row.status === 1 ? '停发' : '启用' }}
            </el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑优惠券' : '新建优惠券'" width="600px">
      <el-form label-width="96px">
        <el-form-item label="券名">
          <el-input v-model="form.name" maxlength="60" show-word-limit placeholder="如 春日踏青券" />
        </el-form-item>
        <el-form-item label="优惠类型">
          <el-radio-group v-model="form.type">
            <el-radio-button :value="1">满减</el-radio-button>
            <el-radio-button :value="2">折扣</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="使用门槛">
              <el-input-number v-model="form.threshold" :min="0" :precision="2" :step="10" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="form.type === 2 ? '折扣率' : '减免金额'">
              <el-input-number
                v-model="form.discountValue"
                :min="0.01"
                :max="form.type === 2 ? 0.99 : 99999"
                :precision="2"
                :step="form.type === 2 ? 0.05 : 5"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item v-if="form.type === 2" label="最高减免">
          <el-input-number v-model="form.maxDiscount" :min="0" :precision="2" :step="10" style="width:100%" />
          <div class="form-tip">折扣券封顶，留 0 表示不封顶</div>
        </el-form-item>
        <el-form-item label="适用范围">
          <el-radio-group v-model="form.scope">
            <el-radio :value="0">全场通用</el-radio>
            <el-radio :value="1">指定景点</el-radio>
          </el-radio-group>
          <el-select v-if="form.scope === 1" v-model="form.scopeId" placeholder="选择景点" style="width: 200px; margin-left: 12px">
            <el-option v-for="s in spots" :key="s.id" :label="s.name" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="发行量">
              <el-input-number v-model="form.total" :min="0" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="每人限领" label-width="80px">
              <el-input-number v-model="form.perUser" :min="1" :max="10" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <div class="form-tip" style="margin: -10px 0 14px 96px">发行量填 0 表示不限量</div>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="开始时间">
              <el-date-picker
                v-model="form.startTime"
                type="datetime"
                value-format="YYYY-MM-DD[T]HH:mm:ss"
                placeholder="选择时间"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" label-width="80px">
              <el-date-picker
                v-model="form.endTime"
                type="datetime"
                value-format="YYYY-MM-DD[T]HH:mm:ss"
                placeholder="选择时间"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="使用说明">
          <el-input v-model="form.remark" maxlength="200" show-word-limit type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="可领取" />
        </el-form-item>

        <div class="preview">
          <span class="preview-label">效果预览</span>
          <b>{{ preview }}</b>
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
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { couponApi, resourceApi } from '../../api'

const rows = ref([])
const spots = ref([])
const keyword = ref('')
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})

const filtered = computed(() => {
  const k = keyword.value.trim()
  return rows.value.filter(r => !k || (r.name || '').includes(k))
})

const day = v => (v ? String(v).slice(0, 10) : '—')
const money = v => Number(v || 0).toFixed(2).replace(/\.00$/, '')

const preview = computed(() => {
  const f = form.value
  if (!f.name && !f.discountValue) return '填写后这里会显示券面文案'
  const cond = Number(f.threshold || 0) > 0 ? `满 ${money(f.threshold)} 元` : '无门槛'
  if (f.type === 2) {
    const zhe = Number(Number(f.discountValue || 0) * 10).toFixed(1).replace(/\.0$/, '')
    const cap = Number(f.maxDiscount || 0) > 0 ? `，最高减 ${money(f.maxDiscount)} 元` : ''
    return `${cond}享 ${zhe} 折${cap}`
  }
  return `${cond}减 ${money(f.discountValue)} 元`
})

async function load() {
  loading.value = true
  try {
    rows.value = await couponApi.adminList()
    spots.value = await resourceApi.adminSpots()
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    form.value = { ...row }
  } else {
    const now = new Date()
    const end = new Date(now.getTime() + 30 * 86400000)
    const iso = d => {
      const p = n => String(n).padStart(2, '0')
      return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}T${p(d.getHours())}:${p(d.getMinutes())}:00`
    }
    form.value = {
      name: '', type: 1, threshold: 100, discountValue: 20, maxDiscount: 0,
      scope: 0, scopeId: null, total: 200, perUser: 1,
      startTime: iso(now), endTime: iso(end), status: 1, remark: '',
    }
  }
  dialog.value = true
}

async function save() {
  if (!form.value.name) return ElMessage.warning('请填写券名')
  if (form.value.scope === 1 && !form.value.scopeId) return ElMessage.warning('请选择适用景点')
  saving.value = true
  try {
    await couponApi.save(form.value)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await couponApi.setStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success(row.status === 1 ? '已停发' : '已启用')
  load()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(`确定删除「${row.name}」？已被领取的券不能删除，可改为停发。`, '删除优惠券', { type: 'warning' })
  } catch { return }
  await couponApi.del(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.cp-name { font-weight: 600; color: var(--ink-900); }
.cp-remark { font-size: 11.5px; color: var(--ink-400); margin-top: 2px; }
.cp-desc { font-weight: 600; color: var(--accent-600); font-family: var(--font-num); }
.cp-plain { color: var(--ink-400); font-size: 12px; }
.cp-num { font-family: var(--font-num); font-weight: 700; color: var(--ink-800); }
.cp-date { font-size: 11.5px; color: var(--ink-500); font-family: var(--font-num); line-height: 1.6; }
.form-tip { font-size: 11.5px; color: var(--ink-400); line-height: 1.5; }
.preview {
  display: flex; align-items: center; gap: 12px;
  margin: 4px 0 0 96px; padding: 12px 16px;
  background: var(--surface-2); border: 1px dashed var(--line);
  border-radius: var(--r-md); font-size: var(--fs-sm);
}
.preview-label { font-size: 11.5px; color: var(--ink-400); flex-shrink: 0; }
.preview b { color: var(--accent-600); font-family: var(--font-num); }
</style>
