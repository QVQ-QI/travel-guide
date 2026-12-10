<template>
  <div class="container notify-page">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">消息中心</h1>
        <p class="page-sub">点赞、评论、关注与审核结果都会汇总到这里</p>
      </div>
      <el-button v-if="unread > 0" plain @click="readAll" :loading="allLoading">
        <el-icon><Select /></el-icon>全部标为已读
      </el-button>
    </div>

    <section class="card notify-card enter-anim d1">
      <el-tabs v-model="tab" @tab-change="onTab">
        <el-tab-pane name="all">
          <template #label>
            全部消息
            <span v-if="total" class="tab-count">{{ total }}</span>
          </template>
        </el-tab-pane>
        <el-tab-pane name="unread">
          <template #label>
            未读
            <span v-if="unread" class="tab-count hot">{{ unread }}</span>
          </template>
        </el-tab-pane>
      </el-tabs>

      <div v-loading="loading" class="nt-list">
        <article
          v-for="n in list"
          :key="n.id"
          class="nt-item"
          :class="{ unread: n.isRead === 0 }"
          @click="open(n)"
        >
          <div class="nt-icon" :class="meta(n.type).cls">
            <el-icon><component :is="meta(n.type).icon" /></el-icon>
          </div>

          <div class="nt-body">
            <div class="nt-title">
              <span v-if="n.isRead === 0" class="dot-unread" aria-label="未读"></span>
              {{ n.title }}
            </div>
            <p v-if="n.content" class="nt-content">{{ n.content }}</p>
            <div class="nt-meta">
              <!-- 关注类消息的标题里已经有对方昵称，meta 不再重复一次 -->
              <span v-if="n.actorName && n.type !== 'FOLLOW'" class="nt-actor">{{ n.actorName }}</span>
              <span v-else-if="!n.actorName && meta(n.type).system" class="nt-actor system">平台消息</span>
              <!-- 关注类消息的对象就是对方昵称，标题里已经说过了，不再重复 -->
              <span v-if="n.targetType === 'GUIDE' && n.targetTitle" class="nt-target">《{{ n.targetTitle }}》</span>
              <span v-else-if="n.targetType === 'SPOT' && n.targetTitle" class="nt-target">{{ n.targetTitle }}</span>
              <time>{{ timeAgo(n.createTime) }}</time>
            </div>
          </div>

          <div class="nt-ops">
            <el-button v-if="canJump(n)" text size="small" class="go-btn">查看</el-button>
            <el-button text size="small" class="del-btn" @click.stop="remove(n)" aria-label="删除">
              <el-icon><Delete /></el-icon>
            </el-button>
          </div>
        </article>

        <el-empty v-if="!loading && !list.length"
                  :description="tab === 'unread' ? '没有未读消息，很清静' : '还没有收到任何消息'" :image-size="96" />
      </div>

      <div v-if="list.length < total" class="nt-more">
        <el-button text :loading="loading" @click="load(true)">加载更多（{{ list.length }}/{{ total }}）</el-button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Star, ChatDotRound, ChatLineRound, UserFilled, DocumentChecked, Message, Select, Delete,
  Flag, RefreshLeft, WarningFilled
} from '@element-plus/icons-vue'
import { notifyApi } from '../api'

const router = useRouter()
const tab = ref('all')
const list = ref([])
const total = ref(0)
const unread = ref(0)
const loading = ref(false)
const allLoading = ref(false)
const current = ref(1)

/** 消息类型各自的图标与色调，靠左边一条色带区分 */
const TYPE_META = {
  LIKE: { icon: Star, cls: 'like', system: false },
  COMMENT: { icon: ChatDotRound, cls: 'comment', system: false },
  REPLY: { icon: ChatLineRound, cls: 'reply', system: false },
  FOLLOW: { icon: UserFilled, cls: 'follow', system: false },
  AUDIT: { icon: DocumentChecked, cls: 'audit', system: true },
  REVIEW: { icon: Message, cls: 'review', system: true },
  REPORT: { icon: Flag, cls: 'report', system: true },
  APPEAL: { icon: RefreshLeft, cls: 'appeal', system: true },
  VIOLATION: { icon: WarningFilled, cls: 'violation', system: true },
}
function meta(type) {
  return TYPE_META[type] || { icon: Message, cls: 'comment', system: false }
}

async function load(append = false) {
  loading.value = true
  try {
    const params = { current: current.value, size: 15 }
    if (tab.value === 'unread') params.isRead = 0
    const data = await notifyApi.list(params)
    const rows = data.records || []
    list.value = append ? [...list.value, ...rows] : rows
    total.value = data.total
    current.value += 1
    await refreshUnread()
  } finally {
    loading.value = false
  }
}

async function refreshUnread() {
  const data = await notifyApi.unread()
  unread.value = data.count
}

function onTab() {
  list.value = []
  current.value = 1
  load(false)
}

function canJump(n) {
  return ['GUIDE', 'USER', 'SPOT'].includes(n.targetType) && n.targetId
}

async function open(n) {
  if (n.isRead === 0) {
    n.isRead = 1
    unread.value = Math.max(0, unread.value - 1)
    try { await notifyApi.read(n.id) } catch (e) { /* 标记失败不影响跳转 */ }
  }
  if (!canJump(n)) return
  const path = n.targetType === 'GUIDE' ? `/guide/${n.targetId}`
    : n.targetType === 'USER' ? `/user/${n.targetId}`
      : `/spot/${n.targetId}`
  router.push(path)
}

async function readAll() {
  allLoading.value = true
  try {
    await notifyApi.readAll()
    list.value.forEach(n => { n.isRead = 1 })
    unread.value = 0
    if (tab.value === 'unread') { list.value = []; total.value = 0; current.value = 1 }
    ElMessage.success('已全部标为已读')
  } finally {
    allLoading.value = false
  }
}

async function remove(n) {
  try {
    await ElMessageBox.confirm('删除后无法恢复，确定删除这条消息吗？', '删除消息', {
      confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning'
    })
  } catch (e) { return }
  await notifyApi.remove(n.id)
  list.value = list.value.filter(x => x.id !== n.id)
  total.value = Math.max(0, total.value - 1)
  if (n.isRead === 0) unread.value = Math.max(0, unread.value - 1)
  ElMessage.success('已删除')
}

/** 相对时间：一周内说"几分钟前"，更早直接给日期 */
function timeAgo(t) {
  if (!t) return ''
  const d = new Date(t)
  const diff = Date.now() - d.getTime()
  const min = Math.floor(diff / 60000)
  if (min < 1) return '刚刚'
  if (min < 60) return `${min} 分钟前`
  const hour = Math.floor(min / 60)
  if (hour < 24) return `${hour} 小时前`
  const day = Math.floor(hour / 24)
  if (day < 7) return `${day} 天前`
  return d.toLocaleDateString()
}

onMounted(() => load(false))
</script>

<style scoped>
.notify-page { padding-bottom: var(--sp-12); }
.page-head {
  display: flex; align-items: flex-end; justify-content: space-between; gap: var(--sp-4);
  flex-wrap: wrap;
}
.notify-card { padding: var(--sp-5) var(--sp-6) var(--sp-6); }
.notify-card :deep(.el-tabs__header) { margin-bottom: var(--sp-2); }
.tab-count {
  display: inline-block; margin-left: 6px; padding: 0 7px;
  font-size: var(--fs-xs); line-height: 18px; border-radius: var(--r-pill);
  background: var(--brand-50); color: var(--brand-700); font-weight: 600;
}
.tab-count.hot { background: var(--accent-100); color: var(--accent-600); }

.nt-list { min-height: 200px; }
.nt-item {
  position: relative;
  display: flex; align-items: flex-start; gap: var(--sp-4);
  padding: var(--sp-4) var(--sp-3);
  border-bottom: 1px solid var(--line-soft);
  cursor: pointer;
  border-radius: var(--r-sm);
  transition: background var(--dur-fast);
}
.nt-item:hover { background: var(--surface-2); }
.nt-item.unread { background: linear-gradient(90deg, var(--brand-50), transparent 62%); }
.nt-item.unread:hover { background: linear-gradient(90deg, var(--brand-100), var(--surface-2) 70%); }

.nt-icon {
  flex: none;
  width: 40px; height: 40px;
  display: grid; place-items: center;
  border-radius: 12px;
  font-size: 18px;
}
.nt-icon.like { background: #E3F7F0; color: var(--accent-500); }
.nt-icon.comment { background: #E7F2EC; color: var(--brand-600); }
.nt-icon.reply { background: #E7F2EC; color: var(--brand-500); }
.nt-icon.follow { background: #E8EEF8; color: #12B79C; }
.nt-icon.audit { background: #F2EDF9; color: #7A5AA8; }
.nt-icon.review { background: #EAF4F2; color: #2F7E76; }
.nt-icon.report { background: #E3F7F0; color: #0E9A85; }
.nt-icon.appeal { background: #EFFAF6; color: #12B79C; }
.nt-icon.violation { background: #FBEAEA; color: #B23B3B; }

.nt-body { flex: 1; min-width: 0; }
.nt-title {
  display: flex; align-items: center; gap: 6px;
  font-size: var(--fs-base); font-weight: 600; color: var(--ink-900);
  line-height: 1.5;
}
.dot-unread {
  width: 7px; height: 7px; border-radius: 50%;
  background: var(--accent-500); flex: none;
  box-shadow: 0 0 0 3px rgba(18, 183, 156, .14);
}
.nt-content {
  margin: 4px 0 6px;
  font-size: var(--fs-sm); color: var(--ink-500); line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  word-break: break-word;
}
.nt-meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; font-size: var(--fs-xs); color: var(--ink-400); }
.nt-actor { color: var(--ink-700); font-weight: 500; }
.nt-actor.system { color: var(--brand-600); }
.nt-target { max-width: 320px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.nt-meta time { margin-left: auto; }

.nt-ops { flex: none; display: flex; align-items: center; gap: 2px; opacity: 0; transition: opacity var(--dur-fast); }
.nt-item:hover .nt-ops { opacity: 1; }
.go-btn { color: var(--brand-600); }
.del-btn { color: var(--ink-400); }
.del-btn:hover { color: var(--danger); }

.nt-more { text-align: center; padding-top: var(--sp-3); }

@media (max-width: 640px) {
  .notify-card { padding: var(--sp-4) var(--sp-3) var(--sp-5); }
  .nt-item { padding: var(--sp-3) 2px; gap: var(--sp-3); }
  .nt-icon { width: 34px; height: 34px; font-size: 16px; border-radius: 10px; }
  .nt-ops { opacity: 1; }
  .go-btn { display: none; }
  .nt-meta time { margin-left: 0; }
}
</style>
