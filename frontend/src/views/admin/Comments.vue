<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>评论管理</h1>
        <p>屏蔽后的评论前台不可见但保留记录，删除则不可恢复</p>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索评论内容、攻略标题或用户"
        clearable
        style="width: 320px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="reload">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ total }} 条</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading">
        <el-table-column label="评论内容" min-width="320">
          <template #default="{ row }">
            <div class="cm-text" :class="{ blocked: row.status !== 0 }">{{ row.content }}</div>
          </template>
        </el-table-column>
        <el-table-column label="所属攻略" min-width="180">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="openGuide(row.guideId)">
              {{ row.guideTitle || '（攻略已删除）' }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column label="评论人" width="140">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-avatar :size="24" :src="row.avatar">{{ (row.userName || 'U').charAt(0) }}</el-avatar>
              <span style="font-size:13px">{{ row.userName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 0 ? '正常' : '已屏蔽' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :type="row.status === 0 ? 'warning' : 'success'" plain @click="toggle(row)">
              {{ row.status === 0 ? '屏蔽' : '恢复' }}
            </el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="adm-pager">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '../../api'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const data = await adminApi.comments({
      current: page.value,
      size,
      keyword: keyword.value || undefined
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}
function onPage(p) {
  page.value = p
  load()
}

async function toggle(row) {
  const to = row.status === 0 ? 1 : 0
  const tip = to === 1
    ? '屏蔽后这条评论及其回复在前台都不可见，确定继续？'
    : '恢复后这条评论及其回复会重新出现在前台，确定继续？'
  try {
    await ElMessageBox.confirm(tip, to === 1 ? '屏蔽评论' : '恢复评论', { type: 'info' })
  } catch { return }
  await adminApi.setCommentStatus(row.id, to)
  ElMessage.success(to === 1 ? '已屏蔽' : '已恢复')
  load()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm('删除后该评论及其下的回复都会永久移除，确定继续？', '删除评论', { type: 'warning' })
  } catch { return }
  await adminApi.delComment(row.id)
  ElMessage.success('已删除')
  load()
}

function openGuide(id) {
  window.open(`/guide/${id}`, '_blank')
}

onMounted(() => {
  load()
  window.addEventListener('admin:refresh', load)
})
onBeforeUnmount(() => window.removeEventListener('admin:refresh', load))
</script>

<style scoped>
.cm-text {
  font-size: 13px; color: var(--ink-700); line-height: 1.6;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical;
  overflow: hidden; word-break: break-word;
}
.cm-text.blocked { color: var(--ink-400); text-decoration: line-through; }
</style>
