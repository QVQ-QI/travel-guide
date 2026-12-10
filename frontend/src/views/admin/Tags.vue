<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>标签管理</h1>
        <p>标签是攻略的横向聚合维度 · 停用后不再出现在前台筛选，已有攻略的关联保留</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新增标签
      </el-button>
    </div>

    <!-- ============ 概览 ============ -->
    <div class="adm-stat-grid">
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#149A82"><el-icon><PriceTag /></el-icon></div>
        <div class="label">标签总数</div>
        <div class="num">{{ rows.length }}</div>
        <div class="foot">含停用标签</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#0F7A68"><el-icon><CircleCheck /></el-icon></div>
        <div class="label">启用中</div>
        <div class="num">{{ enabledCount }}</div>
        <div class="foot">前台可见</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#E3F7F0;color:#0E9A85"><el-icon><Link /></el-icon></div>
        <div class="label">关联攻略</div>
        <div class="num">{{ totalLinks }}</div>
        <div class="foot">标签引用次数合计</div>
      </div>
    </div>

    <!-- ============ 工具栏 ============ -->
    <div class="adm-toolbar" style="margin-top:16px">
      <el-input
        v-model="keyword"
        placeholder="搜索标签名"
        clearable
        style="width:220px"
        @keyup.enter="load"
        @clear="load"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button @click="load">查询</el-button>
      <div class="spacer"></div>
      <span class="tip">被攻略引用的标签删除前会二次确认，删除后关联自动解除</span>
    </div>

    <!-- ============ 列表 ============ -->
    <div class="adm-card adm-table-card" v-loading="loading">
      <el-table :data="rows" row-key="id" style="width:100%">
        <el-table-column prop="id" label="ID" width="72" />
        <el-table-column label="标签名" min-width="200">
          <template #default="{ row }">
            <span class="tag-chip"><em>#</em>{{ row.tagName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="关联攻略" width="120" align="center">
          <template #default="{ row }">
            <span :class="['link-num', { zero: !row.guideCount }]">{{ row.guideCount }}</span>
            <span class="unit">篇</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="120" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="v => toggle(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty :description="keyword ? '没有匹配的标签' : '还没有标签，先新增一个'" :image-size="72" />
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑标签' : '新增标签'" width="440px">
      <el-form label-width="72px" @submit.prevent>
        <el-form-item label="标签名">
          <el-input v-model="form.tagName" maxlength="20" show-word-limit placeholder="如 周末游" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div class="dialog-tip">
        标签名的唯一性由服务端校验；停用不会解除已有攻略的标签，只是前台不再展示。
      </div>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api'

const rows = ref([])
const keyword = ref('')
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})

const enabledCount = computed(() => rows.value.filter(r => r.status === 1).length)
const totalLinks = computed(() => rows.value.reduce((s, r) => s + (r.guideCount || 0), 0))

async function load() {
  loading.value = true
  try {
    rows.value = await adminApi.tags({ keyword: keyword.value || undefined })
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  form.value = row ? { id: row.id, tagName: row.tagName, status: row.status } : { tagName: '', status: 1 }
  dialog.value = true
}

async function save() {
  const name = (form.value.tagName || '').trim()
  if (!name) return ElMessage.warning('请填写标签名')
  saving.value = true
  try {
    if (form.value.id) await adminApi.updateTag(form.value.id, { tagName: name, status: form.value.status })
    else await adminApi.createTag({ tagName: name, status: form.value.status })
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } catch {
    // 重名/超长等业务错误由请求拦截器统一提示，这里只负责别让异常冒出去
  } finally {
    saving.value = false
  }
}

// 开关即时生效，失败时回滚本地状态，避免界面和后端不一致
async function toggle(row, v) {
  try {
    await adminApi.updateTag(row.id, { tagName: row.tagName, status: v })
    ElMessage.success(v === 1 ? '已启用' : '已停用')
  } catch {
    row.status = v === 1 ? 0 : 1
  }
}

async function remove(row) {
  const used = row.guideCount > 0
  try {
    await ElMessageBox.confirm(
      used
        ? `「${row.tagName}」已被 ${row.guideCount} 篇攻略使用，删除后会同时从这些攻略上移除该标签，确定删除？`
        : `确定删除标签「${row.tagName}」吗？`,
      '删除标签',
      { type: used ? 'warning' : 'info', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
  } catch { return }
  try {
    await adminApi.delTag(row.id, used)
    ElMessage.success('已删除')
    load()
  } catch { /* 失败原因由拦截器提示 */ }
}

function onRefresh() { load() }
onMounted(() => {
  load()
  window.addEventListener('admin:refresh', onRefresh)
})
onUnmounted(() => window.removeEventListener('admin:refresh', onRefresh))
</script>

<style scoped>
.tag-chip {
  display: inline-flex; align-items: center; gap: 4px;
  padding: 3px 10px; border-radius: 999px;
  background: var(--brand-50); color: var(--brand-700);
  font-size: 13px; font-weight: 600;
}
.tag-chip em { font-style: normal; opacity: .5; font-weight: 400; }
.link-num { font-weight: 700; font-variant-numeric: tabular-nums; color: var(--ink-800); }
.link-num.zero { color: var(--ink-300); font-weight: 500; }
.unit { font-size: 12px; color: var(--ink-400); margin-left: 2px; }
.tip { font-size: 12px; color: var(--ink-400); }
.dialog-tip {
  font-size: 12px; line-height: 1.7; color: var(--ink-400);
  background: var(--surface-2); border-radius: 8px; padding: 10px 12px;
}
</style>
