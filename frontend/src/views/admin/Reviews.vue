<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>评价管理</h1>
        <p>评价直接决定景点平均分；隐藏后前台不再展示，并会重新计算均分</p>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索评价内容、景点、票种或用户"
        clearable
        style="width: 300px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>

      <el-select v-model="rating" placeholder="全部星级" clearable style="width: 130px" @change="reload">
        <el-option v-for="s in 5" :key="s" :label="`${6 - s} 星`" :value="6 - s" />
      </el-select>

      <el-select v-model="status" placeholder="全部状态" clearable style="width: 130px" @change="reload">
        <el-option label="显示中" :value="1" />
        <el-option label="已隐藏" :value="2" />
      </el-select>

      <el-button type="primary" @click="reload">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ total }} 条</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading">
        <el-table-column label="评价" min-width="300">
          <template #default="{ row }">
            <div class="rv-line">
              <el-rate :model-value="row.rating" disabled size="small" />
              <span class="rv-score">{{ row.rating }}.0</span>
              <span v-if="row.scoreService" class="rv-dim">服务 {{ row.scoreService }}</span>
              <span v-if="row.scoreValue" class="rv-dim">性价比 {{ row.scoreValue }}</span>
            </div>
            <div class="rv-text" :class="{ hidden: row.status === 2 }">
              {{ row.content || '（仅图片，无文字）' }}
            </div>
            <div v-if="row.images?.length" class="rv-thumbs">
              <el-image
                v-for="(img, i) in row.images"
                :key="img + i"
                :src="img"
                fit="cover"
                :preview-src-list="row.images"
                :initial-index="i"
                preview-teleported
                class="rv-thumb"
              />
            </div>
            <div v-if="row.reply" class="rv-reply">官方：{{ row.reply }}</div>
          </template>
        </el-table-column>

        <el-table-column label="景点 / 票种" min-width="140">
          <template #default="{ row }">
            <el-link type="primary" :underline="false" @click="openSpot(row.spotId)">
              {{ row.spotName || '（景点已删除）' }}
            </el-link>
            <div class="rv-product">{{ row.productName }}</div>
          </template>
        </el-table-column>

        <el-table-column label="用户" width="108">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px">
              <el-avatar :size="24" :src="row.avatar">{{ (row.displayName || 'U').charAt(0) }}</el-avatar>
              <span style="font-size:13px">{{ row.displayName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="时间" width="110">
          <template #default="{ row }">
            <div class="time-cell">
              <span>{{ fmtDate(row.createTime) }}</span>
              <em>{{ fmtClock(row.createTime) }}</em>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '显示中' : '已隐藏' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link :type="row.status === 1 ? 'warning' : 'success'" @click="toggle(row)">
              {{ row.status === 1 ? '隐藏' : '显示' }}
            </el-button>
            <el-button size="small" link type="primary" @click="openReply(row)">回复</el-button>
            <el-button size="small" link type="danger" @click="remove(row)">删除</el-button>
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

    <!-- 官方回复 -->
    <el-dialog v-model="replyVisible" title="官方回复" width="480px">
      <div class="reply-quote">
        <el-rate :model-value="current?.rating" disabled size="small" />
        <p>{{ current?.content || '（仅图片，无文字）' }}</p>
        <span>{{ current?.displayName }} · {{ current?.spotName }}</span>
      </div>
      <el-input
        v-model="replyText"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        resize="none"
        placeholder="感谢反馈，或说明改进措施；留空保存可撤销已有回复"
      />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" @click="saveReply">保存回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { reviewApi } from '../../api'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const rating = ref(null)
const status = ref(null)
const loading = ref(false)

const replyVisible = ref(false)
const replyText = ref('')
const current = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await reviewApi.adminList({
      current: page.value,
      size,
      keyword: keyword.value || undefined,
      rating: rating.value || undefined,
      status: status.value || undefined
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

/** 后端返回 ISO 字符串，日期与时间分两行显示，窄列也不会折成两截 */
function fmtDate(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 10)
}
function fmtClock(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').slice(11, 16)
}

async function toggle(row) {
  const to = row.status === 1 ? 2 : 1
  await reviewApi.setStatus(row.id, to)
  ElMessage.success(to === 2 ? '已隐藏，景点均分已重算' : '已恢复显示')
  load()
}

function openReply(row) {
  current.value = row
  replyText.value = row.reply || ''
  replyVisible.value = true
}

async function saveReply() {
  await reviewApi.reply(current.value.id, replyText.value.trim())
  ElMessage.success(replyText.value.trim() ? '回复已保存' : '已撤销回复')
  replyVisible.value = false
  load()
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      '删除后该评价不可恢复，且会重新计算景点平均分，确定继续？',
      '删除评价',
      { type: 'warning' }
    )
  } catch { return }
  await reviewApi.del(row.id)
  ElMessage.success('已删除')
  load()
}

function openSpot(id) {
  if (id) window.open(`/spot/${id}`, '_blank')
}

onMounted(() => {
  load()
  window.addEventListener('admin:refresh', load)
})
onBeforeUnmount(() => window.removeEventListener('admin:refresh', load))
</script>

<style scoped>
.rv-line { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.rv-line :deep(.el-rate__icon) { font-size: 14px; margin-right: 1px; }
.rv-score { font-family: var(--font-num); font-weight: 700; color: var(--ink-800); font-size: 13px; }
.rv-dim { font-size: 11px; color: var(--ink-400); }

.rv-text {
  font-size: 13px; color: var(--ink-700); line-height: 1.65; margin-top: 5px;
  display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical;
  overflow: hidden; word-break: break-word;
}
.rv-text.hidden { color: var(--ink-400); text-decoration: line-through; }

.rv-thumbs { display: flex; gap: 5px; margin-top: 8px; flex-wrap: wrap; }
.rv-thumb { width: 44px; height: 44px; border-radius: 6px; overflow: hidden; cursor: zoom-in; }

.rv-reply {
  margin-top: 8px; font-size: 12px; color: var(--brand-700);
  background: var(--brand-50); border-radius: 6px; padding: 5px 9px;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.rv-product { font-size: 12px; color: var(--ink-400); margin-top: 3px; }

.time-cell { display: flex; flex-direction: column; line-height: 1.55; }
.time-cell span { font-size: 12px; color: var(--ink-700); font-variant-numeric: tabular-nums; }
.time-cell em { font-style: normal; font-size: 11px; color: var(--ink-400); font-variant-numeric: tabular-nums; }

.reply-quote {
  background: var(--brand-50); border-radius: 8px;
  padding: 12px 14px; margin-bottom: 14px;
}
.reply-quote p { margin: 6px 0; font-size: 13px; line-height: 1.7; color: var(--ink-700); }
.reply-quote span { font-size: 11px; color: var(--ink-400); }
</style>
