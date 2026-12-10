<template>
  <div class="container">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">我的攻略</h1>
        <p class="page-sub">管理你发布的所有攻略</p>
      </div>
      <el-button type="primary" @click="$router.push('/guide/edit/0')">
        <el-icon><Plus /></el-icon>写攻略
      </el-button>
    </div>

    <div class="tab-bar enter-anim">
      <button
        v-for="t in tabs" :key="t.value"
        class="tab-btn" :class="{ on: tab === t.value }"
        @click="switchTab(t.value)"
      >{{ t.label }}</button>
    </div>

    <div class="guide-list">
      <div v-for="g in guides" :key="g.id" class="card guide-row enter-anim" @click="openGuide(g)">
        <img :src="g.coverImage || '/art/cover-default.svg'" @error="$event.target.src = '/art/cover-default.svg'" :alt="g.title" class="row-cover" />
        <div class="row-main">
          <div class="row-title">
            <span :class="['badge', 'status-' + g.status]">{{ statusText(g.status) }}</span>
            {{ g.title }}
          </div>
          <div class="row-meta">
            <template v-if="g.status !== 0">
              <span><el-icon><View /></el-icon>{{ g.viewCount }}</span>
              <span><el-icon><Star /></el-icon>{{ g.likeCount }}</span>
              <span><el-icon><ChatDotRound /></el-icon>{{ g.commentCount }}</span>
            </template>
            <span><el-icon><Clock /></el-icon>{{ g.status === 0 ? '创建于 ' : '' }}{{ new Date(g.createTime).toLocaleDateString() }}</span>
            <span v-if="g.status === 0" class="draft-hint">仅自己可见</span>
          </div>
          <!-- 被处置的攻略要说清原因，并给一条申诉通道 -->
          <div v-if="g.status === 3 || g.status === 4" class="row-audit">
            <el-icon><Warning /></el-icon>
            <span class="audit-why">{{ g.auditRemark || '内容未通过平台审核' }}</span>
            <em v-if="g.appealStatus === 2" class="audit-appealed">上次申诉未通过</em>
          </div>
        </div>
        <div class="row-actions" @click.stop>
          <template v-if="g.status === 0">
            <el-button size="small" type="primary" plain @click="$router.push('/guide/edit/' + g.id)">继续编辑</el-button>
            <el-button size="small" type="primary" :loading="submitting === g.id" @click="submitDraft(g)">提交审核</el-button>
            <el-button size="small" type="danger" plain @click="remove(g)">删除</el-button>
          </template>
          <template v-else>
            <el-tag v-if="g.appealStatus === 0" size="small" type="warning" effect="plain" class="appeal-tag">申诉复核中</el-tag>
            <el-button
              v-else-if="g.status === 3 || g.status === 4"
              size="small" type="warning" plain @click="openAppeal(g)"
            >申诉</el-button>
            <el-button size="small" @click="$router.push('/guide/' + g.id)">查看</el-button>
            <el-button size="small" type="danger" plain @click="remove(g)">删除</el-button>
          </template>
        </div>
      </div>
    </div>

    <el-empty v-if="!guides.length" :description="emptyText">
      <el-button type="primary" @click="$router.push('/guide/edit/0')">{{ tab === 0 ? '写第一篇草稿' : '写攻略' }}</el-button>
    </el-empty>

    <ReportDialog
      v-model="appealVisible"
      mode="appeal"
      target-type="GUIDE"
      :target-id="appealTarget.id"
      :target-title="appealTarget.title"
      @done="load"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { guideApi } from '../api'
import ReportDialog from '../components/ReportDialog.vue'

const router = useRouter()
const guides = ref([])
const appealVisible = ref(false)
const appealTarget = ref({ id: null, title: '' })
const submitting = ref(null)
// status=-1 是后端约定的「未通过」（驳回 3 + 下架 4），省得为两个状态各开一个 Tab
const tabs = [
  { label: '全部', value: 'all' },
  { label: '已公开', value: 2 },
  { label: '待审核', value: 1 },
  { label: '草稿', value: 0 },
  { label: '未通过', value: -1 },
]
const tab = ref('all')
const statusText = (s) => ['草稿', '待审核', '已公开', '已驳回', '已下架'][s] || '未知'
const emptyText = computed(() => ({
  all: '还没有发布攻略，写下你的第一篇吧',
  2: '还没有公开的攻略',
  1: '没有待审核的攻略',
  0: '草稿箱是空的，写到一半可以先存起来',
  '-1': '没有被驳回或下架的攻略',
}[tab.value]))

async function load() {
  const data = await guideApi.my({
    current: 1, size: 50,
    status: tab.value === 'all' ? undefined : tab.value,
  })
  guides.value = data.records
}
function switchTab(v) {
  tab.value = v
  load()
}
/** 草稿点进去是继续写，其它状态才看详情 */
function openGuide(g) {
  router.push((g.status === 0 ? '/guide/edit/' : '/guide/') + g.id)
}
async function submitDraft(g) {
  await ElMessageBox.confirm('提交后将进入审核队列，审核期间不能修改，确认提交？', '提交审核', { type: 'info' })
  submitting.value = g.id
  try {
    // 列表只带摘要，提交审核要完整正文，先取一次详情再整体提交
    const d = await guideApi.detail(g.id)
    await guideApi.update({
      id: g.id, title: d.title, summary: d.summary, content: d.content,
      coverImage: d.coverImage, categoryId: d.categoryId, destinationId: d.destinationId,
      tagIds: d.tagIds || [], images: d.images || [], status: 1,
    })
    ElMessage.success('已提交，等待管理员审核')
    load()
  } finally {
    submitting.value = null
  }
}
function openAppeal(g) {
  appealTarget.value = { id: g.id, title: g.title }
  appealVisible.value = true
}
async function remove(g) {
  await ElMessageBox.confirm('确定删除这篇攻略吗？', '提示', { type: 'warning' })
  await guideApi.remove(g.id)
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>

<style scoped>
.page-head { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.tab-bar { display: flex; gap: 8px; margin-bottom: 20px; flex-wrap: wrap; }
.tab-btn {
  border: 1px solid var(--line);
  background: #fff;
  color: var(--ink-500);
  font-size: var(--fs-sm);
  padding: 7px 18px;
  border-radius: 999px;
  cursor: pointer;
  transition: all var(--dur-fast);
}
.tab-btn:hover { border-color: var(--brand-300); color: var(--brand-600); }
.tab-btn.on { background: var(--brand-600); border-color: var(--brand-600); color: #fff; font-weight: 600; }
.draft-hint { color: var(--ink-400); }

.guide-list { display: flex; flex-direction: column; gap: 14px; }
.guide-row { display: flex; align-items: center; gap: 18px; padding: 16px; cursor: pointer; transition: box-shadow var(--dur), transform var(--dur); }
.guide-row:hover { box-shadow: var(--sh-2); transform: translateX(3px); }
.row-cover { width: 132px; height: 84px; object-fit: cover; border-radius: var(--r-md); flex-shrink: 0; background: var(--brand-100); }
.row-main { flex: 1; min-width: 0; }
.row-title { font-weight: 700; font-size: var(--fs-md); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-bottom: 10px; }
.row-meta { display: flex; gap: 18px; flex-wrap: wrap; color: var(--ink-400); font-size: var(--fs-xs); }
.row-meta span { display: inline-flex; align-items: center; gap: 4px; }
.row-audit {
  display: flex; align-items: center; gap: 6px;
  margin-top: 10px; padding: 6px 10px;
  width: fit-content; max-width: 100%;
  background: #FDF1EF; color: var(--danger);
  border-radius: var(--r-sm);
  font-size: var(--fs-xs);
}
.audit-why { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.audit-appealed { margin-left: 8px; color: var(--ink-400); font-style: normal; flex: none; }
.appeal-tag { margin-right: 2px; }
.row-actions { display: flex; gap: 8px; flex-shrink: 0; align-items: center; }

@media (max-width: 640px) {
  .page-head { flex-direction: column; gap: 14px; }
  .guide-row { flex-wrap: wrap; }
  .row-cover { width: 100px; height: 68px; }
  .row-actions { width: 100%; justify-content: flex-end; }
}
</style>
