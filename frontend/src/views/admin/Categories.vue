<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>分类管理</h1>
        <p>分类决定攻略发布时「属于哪一类」 · 支持两级，排序值越小越靠前，停用后前台发布页不再可选</p>
      </div>
      <el-button type="primary" @click="openDialog()">
        <el-icon><Plus /></el-icon>新增分类
      </el-button>
    </div>

    <!-- ============ 概览 ============ -->
    <div class="adm-stat-grid">
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#149A82"><el-icon><Grid /></el-icon></div>
        <div class="label">分类总数</div>
        <div class="num">{{ flat.length }}</div>
        <div class="foot">含子分类</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#0F7A68"><el-icon><Files /></el-icon></div>
        <div class="label">一级分类</div>
        <div class="num">{{ roots.length }}</div>
        <div class="foot">子分类 {{ flat.length - roots.length }} 个</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#E3F7F0;color:#0E9A85"><el-icon><Reading /></el-icon></div>
        <div class="label">已归类攻略</div>
        <div class="num">{{ totalGuides }}</div>
        <div class="foot">挂在具体分类下的攻略数</div>
      </div>
    </div>

    <div class="adm-toolbar" style="margin-top:16px">
      <span class="tip">删除限制：分类下还有攻略或子分类时不允许删除，避免攻略变成「无分类」</span>
      <div class="spacer"></div>
      <el-button text @click="expandAll = !expandAll">
        {{ expandAll ? '收起子分类' : '展开全部' }}
      </el-button>
    </div>

    <!-- ============ 列表（树形） ============ -->
    <div class="adm-card adm-table-card" v-loading="loading">
      <el-table
        :data="roots"
        row-key="id"
        default-expand-all
        :key="expandAll ? 'open' : 'close'"
        :tree-props="{ children: 'children' }"
        style="width:100%"
      >
        <el-table-column label="分类名" min-width="240">
          <template #default="{ row }">
            <span :class="['cat-name', { root: row.parentId === 0 }]">
              <el-icon v-if="row.parentId === 0" class="cat-ic"><FolderOpened /></el-icon>
              <el-icon v-else class="cat-ic sub"><Folder /></el-icon>
              {{ row.categoryName }}
            </span>
            <el-tag v-if="row.status === 0" size="small" type="info" effect="plain" class="off-tag">已停用</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="关联攻略" width="120" align="center">
          <template #default="{ row }">
            <span :class="['link-num', { zero: !row.guideCount }]">{{ row.guideCount }}</span>
            <span class="unit">篇</span>
          </template>
        </el-table-column>
        <el-table-column label="排序" width="90" align="center">
          <template #default="{ row }">
            <span class="sort-num">{{ row.sortOrder }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="v => toggle(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" align="right">
          <template #default="{ row }">
            <el-button v-if="row.parentId === 0" size="small" text type="primary" @click="openDialog(null, row)">
              加子分类
            </el-button>
            <el-button size="small" @click="openDialog(row)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有分类，先新增一个" :image-size="72" />
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="form.id ? '编辑分类' : '新增分类'" width="480px">
      <el-form label-width="76px" @submit.prevent>
        <el-form-item label="分类名">
          <el-input v-model="form.categoryName" maxlength="20" show-word-limit placeholder="如 自然风光" />
        </el-form-item>
        <el-form-item label="上级分类">
          <el-select v-model="form.parentId" style="width:100%" :disabled="hasChildren">
            <el-option label="一级分类（无上级）" :value="0" />
            <el-option
              v-for="r in roots.filter(x => x.id !== form.id)"
              :key="r.id"
              :label="r.categoryName"
              :value="r.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" controls-position="right" style="width:140px" />
          <span class="form-hint">越小越靠前</span>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div class="dialog-tip">
        <template v-if="hasChildren">该分类下已有 {{ childCount }} 个子分类，不能再挂到其他分类下面。</template>
        <template v-else>分类最多两级；停用只影响前台发布页的可选项，已归属该分类的攻略不受影响。</template>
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

const roots = ref([])
const loading = ref(false)
const dialog = ref(false)
const saving = ref(false)
const form = ref({})
const expandAll = ref(true)

// 列表是两级树，统计和下拉都要用到拍平后的一维数组
const flat = computed(() => roots.value.flatMap(r => [r, ...(r.children || [])]))
const totalGuides = computed(() => flat.value.reduce((s, r) => s + (r.guideCount || 0), 0))
const childCount = computed(() => (roots.value.find(r => r.id === form.value.id)?.children || []).length)
const hasChildren = computed(() => childCount.value > 0)

async function load() {
  loading.value = true
  try {
    const data = await adminApi.categories()
    // children 为空数组时 el-table 仍会画出展开箭头，这里置空省掉误导
    const clean = list => list.map(x => ({
      ...x,
      children: x.children && x.children.length ? clean(x.children) : undefined,
    }))
    roots.value = clean(data || [])
  } finally {
    loading.value = false
  }
}

function openDialog(row, parent) {
  if (row) {
    form.value = {
      id: row.id, categoryName: row.categoryName,
      parentId: row.parentId, sortOrder: row.sortOrder, status: row.status,
    }
  } else {
    form.value = { categoryName: '', parentId: parent ? parent.id : 0, sortOrder: 0, status: 1 }
  }
  dialog.value = true
}

async function save() {
  const name = (form.value.categoryName || '').trim()
  if (!name) return ElMessage.warning('请填写分类名')
  saving.value = true
  try {
    const payload = {
      categoryName: name,
      parentId: form.value.parentId || 0,
      sortOrder: form.value.sortOrder ?? 0,
      status: form.value.status ?? 1,
    }
    if (form.value.id) await adminApi.updateCategory(form.value.id, payload)
    else await adminApi.createCategory(payload)
    ElMessage.success('保存成功')
    dialog.value = false
    load()
  } catch {
    // 重名/层级不合法等错误由拦截器统一提示
  } finally {
    saving.value = false
  }
}

async function toggle(row, v) {
  try {
    const parentId = row.parentId === 0 ? 0 : row.parentId
    await adminApi.updateCategory(row.id, {
      categoryName: row.categoryName, parentId, sortOrder: row.sortOrder, status: v,
    })
    ElMessage.success(v === 1 ? '已启用' : '已停用')
  } catch {
    row.status = v === 1 ? 0 : 1
  }
}

async function remove(row) {
  const kids = (row.children || []).length
  const tip = kids
    ? `「${row.categoryName}」下还有 ${kids} 个子分类，需要先处理子分类。`
    : row.guideCount > 0
      ? `「${row.categoryName}」下还有 ${row.guideCount} 篇攻略，请先把这些攻略调整到其他分类。`
      : `确定删除分类「${row.categoryName}」吗？`
  if (kids || row.guideCount > 0) {
    return ElMessageBox.alert(tip, '暂时不能删除', { type: 'warning', confirmButtonText: '知道了' }).catch(() => {})
  }
  try {
    await ElMessageBox.confirm(tip, '删除分类', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
  } catch { return }
  try {
    await adminApi.delCategory(row.id)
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
.cat-name { display: inline-flex; align-items: center; gap: 7px; font-size: 13.5px; color: var(--ink-700); }
.cat-name.root { font-weight: 700; color: var(--ink-900); font-size: 14px; }
.cat-ic { color: var(--brand-500); font-size: 16px; }
.cat-ic.sub { color: var(--ink-300); }
.off-tag { margin-left: 10px; }
.link-num { font-weight: 700; font-variant-numeric: tabular-nums; color: var(--ink-800); }
.link-num.zero { color: var(--ink-300); font-weight: 500; }
.unit { font-size: 12px; color: var(--ink-400); margin-left: 2px; }
.sort-num { font-size: 12.5px; color: var(--ink-500); font-variant-numeric: tabular-nums; }
.tip { font-size: 12px; color: var(--ink-400); }
.form-hint { font-size: 12px; color: var(--ink-400); margin-left: 10px; }
.dialog-tip {
  font-size: 12px; line-height: 1.7; color: var(--ink-400);
  background: var(--surface-2); border-radius: 8px; padding: 10px 12px;
}
</style>
