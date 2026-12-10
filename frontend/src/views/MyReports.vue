<template>
  <div class="container my-report-page">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">举报与申诉</h1>
        <p class="page-sub">你提交的举报、对处置结果的申诉都汇总在这里，处理结果也会发到消息中心</p>
      </div>
      <el-button plain @click="$router.push('/notifications')">
        <el-icon><Bell /></el-icon>消息中心
      </el-button>
    </div>

    <section class="card mr-card enter-anim d1">
      <el-tabs v-model="tab" @tab-change="switchTab">
        <el-tab-pane name="report">
          <template #label>我的举报<span v-if="counts.report" class="tab-count">{{ counts.report }}</span></template>
        </el-tab-pane>
        <el-tab-pane name="appeal">
          <template #label>我的申诉<span v-if="counts.appeal" class="tab-count">{{ counts.appeal }}</span></template>
        </el-tab-pane>
      </el-tabs>

      <div v-loading="loading" class="mr-list">
        <article v-for="r in list" :key="r.id" class="mr-item">
          <div class="mr-icon" :class="kind === 2 ? 'appeal' : 'report'">
            <el-icon><component :is="kind === 2 ? RefreshLeft : Flag" /></el-icon>
          </div>

          <div class="mr-body">
            <div class="mr-head">
              <span class="mr-type">{{ TYPE_TEXT[r.targetType] || '内容' }}</span>
              <span class="mr-title" @click="goTarget(r)">{{ r.targetTitle || r.snapshot || '内容已删除' }}</span>
              <span class="mr-status" :class="'s' + r.status">{{ statusText(r) }}</span>
            </div>
            <div class="mr-reason">
              <span class="reason-chip">{{ r.reasonType }}</span>
              <span v-if="r.reason" class="reason-text">{{ r.reason }}</span>
            </div>
            <div v-if="r.handleRemark" class="mr-result" :class="{ ok: r.status === 1 }">
              <b>平台回复</b>
              <span>{{ r.handleRemark }}</span>
            </div>
            <div class="mr-meta">
              <span>提交于 {{ fmt(r.createTime) }}</span>
              <span v-if="r.handleTime">· 处理于 {{ fmt(r.handleTime) }}</span>
              <span v-if="r.handlerName">· 处理人 {{ r.handlerName }}</span>
            </div>
          </div>
        </article>

        <el-empty v-if="!loading && !list.length"
                  :description="kind === 2 ? '还没有发起过申诉' : '还没有提交过举报'"
                  :image-size="92" />
      </div>

      <div v-if="list.length < total" class="mr-more">
        <el-button text :loading="loading" @click="load(true)">加载更多（{{ list.length }}/{{ total }}）</el-button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Flag, RefreshLeft, Bell } from '@element-plus/icons-vue'
import { reportApi } from '../api'

const router = useRouter()
const tab = ref('report')
const kind = computed(() => (tab.value === 'appeal' ? 2 : 1))
const TYPE_TEXT = { GUIDE: '攻略', COMMENT: '评论', USER: '用户' }
const STATUS_TEXT = {
  1: { 0: '待处理', 1: '举报成立', 2: '未通过' },
  2: { 0: '复核中', 1: '申诉通过', 2: '未通过' },
}

const list = ref([])
const total = ref(0)
const current = ref(1)
const loading = ref(false)
const counts = ref({ report: 0, appeal: 0 })

function statusText(r) {
  return STATUS_TEXT[r.kind]?.[r.status] || '—'
}

async function load(append = false) {
  loading.value = true
  try {
    const data = await reportApi.mine({ kind: kind.value, current: current.value, size: 10 })
    list.value = append ? [...list.value, ...data.records] : data.records
    total.value = data.total
    counts.value[kind.value === 2 ? 'appeal' : 'report'] = data.total
    current.value += 1
  } finally {
    loading.value = false
  }
}

function switchTab() {
  list.value = []
  current.value = 1
  load(false)
}

function goTarget(r) {
  if (r.targetType === 'GUIDE' || r.targetType === 'COMMENT') {
    const id = r.targetGuideId || (r.targetType === 'GUIDE' ? r.targetId : null)
    if (id) router.push('/guide/' + id)
  } else if (r.targetType === 'USER') {
    router.push('/user/' + r.targetId)
  }
}

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : ''
}

onMounted(async () => {
  await load(false)
  // 另一个 Tab 的数量也顺手拿一下，标签上才有关注点
  try {
    const other = await reportApi.mine({ kind: kind.value === 2 ? 1 : 2, current: 1, size: 1 })
    counts.value[kind.value === 2 ? 'report' : 'appeal'] = other.total
  } catch (e) { /* 数量拿不到不影响列表 */ }
})
</script>

<style scoped>
.my-report-page { padding-bottom: var(--sp-12); }
.page-head { display: flex; align-items: flex-end; justify-content: space-between; gap: var(--sp-4); flex-wrap: wrap; margin-bottom: 20px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.mr-card { padding: var(--sp-5) var(--sp-6) var(--sp-6); }
.mr-card :deep(.el-tabs__header) { margin-bottom: var(--sp-2); }
.tab-count {
  display: inline-block; margin-left: 6px; padding: 0 7px;
  font-size: var(--fs-xs); line-height: 18px; border-radius: var(--r-pill);
  background: var(--brand-50); color: var(--brand-700); font-weight: 600;
}

.mr-list { min-height: 240px; }
.mr-item {
  display: flex; gap: var(--sp-4);
  padding: var(--sp-4) var(--sp-2);
  border-bottom: 1px solid var(--line-soft);
}
.mr-item:last-child { border-bottom: none; }
.mr-icon {
  flex: none; width: 38px; height: 38px; border-radius: 11px;
  display: grid; place-items: center; font-size: 17px; margin-top: 2px;
}
.mr-icon.report { background: #E3F7F0; color: var(--accent-500); }
.mr-icon.appeal { background: #EFFAF6; color: #12B79C; }

.mr-body { flex: 1; min-width: 0; }
.mr-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.mr-type {
  flex: none; font-size: 11px; font-weight: 700;
  color: var(--ink-500); background: var(--surface-2);
  padding: 1px 7px; border-radius: var(--r-pill);
}
.mr-title {
  font-size: var(--fs-base); font-weight: 700; color: var(--ink-900);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  max-width: 460px; cursor: pointer;
}
.mr-title:hover { color: var(--brand-600); }
.mr-status {
  margin-left: auto; flex: none;
  font-size: var(--fs-xs); font-weight: 600;
  padding: 2px 10px; border-radius: var(--r-pill);
}
.mr-status.s0 { background: #E3F7F0; color: #9A6A18; }
.mr-status.s1 { background: #E7F2EC; color: var(--brand-700); }
.mr-status.s2 { background: var(--surface-2); color: var(--ink-400); }

.mr-reason { display: flex; align-items: baseline; gap: 8px; margin-top: 8px; flex-wrap: wrap; }
.reason-chip {
  flex: none; font-size: var(--fs-xs); font-weight: 600;
  color: var(--accent-600); background: #FDF4EE;
  padding: 1px 8px; border-radius: var(--r-sm);
}
.reason-text { font-size: var(--fs-sm); color: var(--ink-500); line-height: 1.65; }

.mr-result {
  margin-top: 10px; padding: 9px 12px;
  background: var(--surface-2); border-radius: var(--r-sm);
  font-size: var(--fs-sm); color: var(--ink-600); line-height: 1.65;
  display: flex; gap: 8px;
}
.mr-result.ok { background: #F1F7F4; color: var(--brand-700); }
.mr-result b { flex: none; font-weight: 700; }

.mr-meta { margin-top: 9px; font-size: var(--fs-xs); color: var(--ink-400); display: flex; gap: 4px; flex-wrap: wrap; }
.mr-more { text-align: center; padding-top: var(--sp-3); }

@media (max-width: 640px) {
  .mr-card { padding: var(--sp-4) var(--sp-3) var(--sp-5); }
  .mr-title { max-width: 100%; white-space: normal; }
  .mr-status { margin-left: 0; }
  .mr-icon { width: 32px; height: 32px; font-size: 15px; }
}
</style>
