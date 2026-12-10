<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>举报处理</h1>
        <p>用户举报与作者申诉都在这里处理 · 举报成立会自动处置内容，申诉通过会自动恢复</p>
      </div>
    </div>

    <!-- ============ 概览 ============ -->
    <div class="adm-stat-grid">
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#E3F7F0;color:#12B79C"><el-icon><Flag /></el-icon></div>
        <div class="label">待处理举报</div>
        <div class="num" :style="{ color: stats.pendingReport ? 'var(--accent-600)' : 'var(--ink-900)' }">{{ stats.pendingReport ?? 0 }}</div>
        <div class="foot">需尽快核实</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#0F7A68"><el-icon><RefreshLeft /></el-icon></div>
        <div class="label">待复核申诉</div>
        <div class="num" :style="{ color: stats.pendingAppeal ? 'var(--accent-600)' : 'var(--ink-900)' }">{{ stats.pendingAppeal ?? 0 }}</div>
        <div class="foot">作者对处置结果有异议</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#EFFAF6;color:#149A82"><el-icon><Calendar /></el-icon></div>
        <div class="label">今日新增</div>
        <div class="num">{{ stats.today ?? 0 }}</div>
        <div class="foot">含举报与申诉</div>
      </div>
      <div class="adm-card adm-stat">
        <div class="ic" style="background:#F1EFEF;color:#6B5B5B"><el-icon><CircleCheck /></el-icon></div>
        <div class="label">累计已处理</div>
        <div class="num">{{ stats.handled ?? 0 }}</div>
        <div class="foot">成立与驳回都计入</div>
      </div>
    </div>

    <!-- ============ 工具栏 ============ -->
    <div class="adm-toolbar" style="margin-top:16px">
      <el-radio-group v-model="status" @change="reload">
        <el-radio-button :value="0">待处理</el-radio-button>
        <el-radio-button :value="1">已成立</el-radio-button>
        <el-radio-button :value="2">已驳回</el-radio-button>
        <el-radio-button :value="null">全部</el-radio-button>
      </el-radio-group>
      <el-select v-model="kind" style="width:110px" @change="reload">
        <el-option label="全部类型" :value="null" />
        <el-option label="仅举报" :value="1" />
        <el-option label="仅申诉" :value="2" />
      </el-select>
      <el-input
        v-model="keyword"
        placeholder="对象标题 / 理由 / 举报人"
        clearable
        style="width:220px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button @click="reload">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size:12px;color:var(--ink-400)">共 {{ total }} 条</span>
    </div>

    <!-- ============ 表格 ============ -->
    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading" @row-click="openDetail">
        <el-table-column label="单据" width="86">
          <template #default="{ row }">
            <span class="kind-chip" :class="row.kind === 2 ? 'appeal' : 'report'">
              {{ row.kind === 2 ? '申诉' : '举报' }}
            </span>
            <div class="sub">#{{ row.id }}</div>
          </template>
        </el-table-column>

        <el-table-column label="对象" min-width="230">
          <template #default="{ row }">
            <div class="obj-line">
              <span class="type-chip">{{ TYPE[row.targetType] || row.targetType }}</span>
              <span class="obj-title">{{ row.targetTitle || row.snapshot || '内容已删除' }}</span>
            </div>
            <div class="sub">
              {{ stateText(row.targetType, row.targetState) }}
              <template v-if="row.targetDeleted"> · 已删除</template>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="提交人" width="100">
          <template #default="{ row }">
            <div class="reporter">{{ row.reporterName || '—' }}</div>
          </template>
        </el-table-column>

        <el-table-column label="原因" min-width="180">
          <template #default="{ row }">
            <span class="reason-chip">{{ row.reasonType }}</span>
            <div v-if="row.reason" class="reason-text">{{ row.reason }}</div>
          </template>
        </el-table-column>

        <el-table-column label="提交时间" width="100">
          <template #default="{ row }">
            <div class="sub">{{ day(row.createTime) }}</div>
            <div class="sub">{{ time(row.createTime) }}</div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag :type="TAG[row.status]" effect="light" size="small">{{ STATUS[row.status] }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="96" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" size="small" type="primary" @click.stop="openDetail(row)">处理</el-button>
            <el-button v-else size="small" text @click.stop="openDetail(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && !rows.length" description="没有符合条件的记录" :image-size="90" />
    </div>

    <el-pagination
      v-if="total > size"
      v-model:current-page="current"
      :page-size="size"
      :total="total"
      layout="prev, pager, next"
      class="adm-pager"
      @current-change="load"
    />

    <!-- ============ 处理抽屉 ============ -->
    <el-drawer v-model="drawer" :title="detail?.kind === 2 ? '复核申诉' : '处理举报'" size="660px" destroy-on-close>
      <div v-if="!detail" v-loading="true" style="height:220px"></div>
      <div v-else class="rp-detail">
        <div class="rp-top">
          <span class="kind-chip" :class="detail.kind === 2 ? 'appeal' : 'report'">
            {{ detail.kind === 2 ? '申诉' : '举报' }}
          </span>
          <span class="rp-reason">{{ detail.reasonType }}</span>
          <el-tag :type="TAG[detail.status]" size="small" effect="light">{{ STATUS[detail.status] }}</el-tag>
          <span class="rp-no">#{{ detail.id }}</span>
        </div>

        <!-- 对象 -->
        <section class="rp-sec">
          <h4>对象实况</h4>
          <div class="rp-objcard">
            <div class="rp-objhead">
              <span class="type-chip">{{ TYPE[detail.targetType] }}</span>
              <span class="rp-objtitle">{{ detail.targetTitle || '内容已删除' }}</span>
              <el-tag size="small" effect="plain">{{ stateText(detail.targetType, detail.targetStatus) }}</el-tag>
            </div>
            <p v-if="detail.targetSummary" class="rp-summary">{{ detail.targetSummary }}</p>
            <div v-if="detail.targetContent" class="rp-content">{{ plain(detail.targetContent) }}</div>
            <p v-else-if="detail.targetDeleted" class="rp-missing">该内容已被作者删除，只能依据快照判断。</p>
            <div class="rp-objfoot">
              <el-button v-if="detail.targetType === 'GUIDE' && detail.targetId" text size="small" @click="viewTarget">
                去前台看看<el-icon><TopRight /></el-icon>
              </el-button>
              <span v-if="detail.targetAuditRemark" class="sub">上次处置：{{ detail.targetAuditRemark }}</span>
            </div>
          </div>
        </section>

        <!-- 提交信息 -->
        <section class="rp-sec">
          <h4>{{ detail.kind === 2 ? '申诉说明' : '举报说明' }}</h4>
          <dl class="rp-kv">
            <dt>{{ detail.kind === 2 ? '申诉人' : '举报人' }}</dt>
            <dd>{{ detail.reporterName || '—' }}<span v-if="detail.reporterId" class="sub"> · ID {{ detail.reporterId }}</span></dd>
            <dt>提交时间</dt>
            <dd>{{ full(detail.createTime) }}</dd>
            <dt>补充说明</dt>
            <dd :class="{ 'rp-empty': !detail.reason }">{{ detail.reason || '未填写' }}</dd>
            <dt>内容快照</dt>
            <dd class="rp-snapshot">{{ detail.snapshot || '—' }}</dd>
          </dl>
        </section>

        <!-- 处理区 -->
        <section v-if="detail.status === 0" class="rp-sec rp-action">
          <h4>处理</h4>

          <template v-if="detail.kind === 1">
            <div class="rp-field">
              <label>处置方式</label>
              <el-radio-group v-model="action">
                <el-radio value="PUNISH">{{ PUNISH_TEXT[detail.targetType] }}</el-radio>
                <el-radio value="NONE">仅警告，不处置</el-radio>
              </el-radio-group>
            </div>
            <p class="rp-tip">
              成立并处置后，{{ TYPE[detail.targetType] }}会{{ PUNISH_TIP[detail.targetType] }}，
              对方会收到通知并可以在前台发起申诉。
            </p>
          </template>
          <template v-else>
            <p class="rp-tip">
              通过后会自动恢复内容：攻略回到公开列表、评论重新显示。驳回必须写清理由。
            </p>
          </template>

          <div class="rp-field">
            <label>{{ detail.kind === 2 ? '复核意见' : '处理备注' }}<em v-if="!pass"> *</em></label>
            <el-input
              v-model="remark"
              type="textarea"
              :rows="4"
              maxlength="300"
              show-word-limit
              resize="none"
              :placeholder="detail.kind === 2
                ? '写清复核结论，会通过站内消息发给申诉人'
                : '写清核实结果，会通过站内消息发给举报人（处置时也会告知作者）'"
            />
          </div>

          <div class="rp-btns">
            <el-button v-if="detail.kind === 1" type="danger" plain :loading="acting" @click="submit(false)">举报不成立</el-button>
            <el-button v-else type="danger" plain :loading="acting" @click="submit(false)">驳回申诉</el-button>
            <el-button type="primary" :loading="acting" @click="submit(true)">
              {{ detail.kind === 2 ? '通过申诉并恢复' : '成立并处置' }}
            </el-button>
          </div>
        </section>

        <!-- 处理结果 -->
        <section v-else class="rp-sec">
          <h4>处理结果</h4>
          <dl class="rp-kv">
            <dt>结论</dt>
            <dd>{{ resultText }}</dd>
            <dt v-if="detail.action">处置</dt>
            <dd v-if="detail.action">{{ detail.actionText }}</dd>
            <dt>处理人</dt>
            <dd>{{ detail.handlerName || '—' }}</dd>
            <dt>处理时间</dt>
            <dd>{{ full(detail.handleTime) }}</dd>
            <dt>备注</dt>
            <dd :class="{ 'rp-empty': !detail.handleRemark }">{{ detail.handleRemark || '未填写' }}</dd>
          </dl>
        </section>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, inject, onUnmounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { reportApi } from '../../api'

const TYPE = { GUIDE: '攻略', COMMENT: '评论', USER: '用户' }
const STATUS = { 0: '待处理', 1: '已成立', 2: '已驳回' }
const TAG = { 0: 'warning', 1: 'success', 2: 'info' }
const PUNISH_TEXT = { GUIDE: '下架该攻略', COMMENT: '屏蔽该评论', USER: '封禁该账号' }
const PUNISH_TIP = { GUIDE: '从攻略列表移除', COMMENT: '在评论区隐藏', USER: '立即无法登录' }
const GUIDE_STATE = { 0: '草稿', 1: '待审核', 2: '已公开', 3: '已驳回', 4: '已下架' }

const rows = ref([])
const total = ref(0)
const status = ref(0)
const kind = ref(null)
const keyword = ref('')
const current = ref(1)
const size = ref(10)
const loading = ref(false)

const stats = ref({})
const drawer = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const action = ref('PUNISH')
const remark = ref('')
const acting = ref(false)

const reloadPending = inject('adminReloadPending', () => {})

const resultText = computed(() => {
  if (!detail.value) return ''
  if (detail.value.status === 1) return detail.value.kind === 2 ? '申诉通过' : '举报成立'
  return detail.value.kind === 2 ? '申诉驳回' : '举报不成立'
})

const day = v => (v ? String(v).replace('T', ' ').slice(5, 10) : '—')
const time = v => (v ? String(v).replace('T', ' ').slice(11, 16) : '')

function full(v) {
  return v ? String(v).replace('T', ' ').slice(0, 16) : '—'
}

function plain(html) {
  if (!html) return ''
  const div = document.createElement('div')
  div.innerHTML = html
  return (div.textContent || '').replace(/\s+/g, ' ').trim()
}

function stateText(type, s) {
  if (s === null || s === undefined) return '状态未知'
  if (type === 'GUIDE') return GUIDE_STATE[s] || '未知'
  if (type === 'COMMENT') return s === 1 ? '已屏蔽' : '正常显示'
  if (type === 'USER') return s === 0 ? '已封禁' : '正常'
  return '—'
}

async function load() {
  loading.value = true
  try {
    const data = await reportApi.adminList({
      kind: kind.value,
      status: status.value,
      keyword: keyword.value.trim() || undefined,
      current: current.value,
      size: size.value,
    })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function reload() {
  current.value = 1
  load()
}

async function loadStats() {
  try { stats.value = await reportApi.stats() } catch (e) { /* 统计失败不影响列表 */ }
}

async function openDetail(row) {
  drawer.value = true
  detail.value = null
  action.value = 'PUNISH'
  remark.value = ''
  detailLoading.value = true
  try {
    detail.value = await reportApi.detail(row.id)
  } finally {
    detailLoading.value = false
  }
}

function viewTarget() {
  window.open('/guide/' + detail.value.targetId, '_blank')
}

async function submit(pass) {
  const r = remark.value.trim()
  if (!pass && !r) return ElMessage.warning('请填写驳回理由，让用户知道为什么')
  if (!pass) {
    try {
      await ElMessageBox.confirm(
        detail.value.kind === 2
          ? '驳回后申诉人会收到你的理由，内容保持原状。确定驳回？'
          : '举报不成立会直接结案，内容不受影响。确定提交？',
        '确认驳回',
        { type: 'warning', confirmButtonText: '确认' }
      )
    } catch { return }
  }
  acting.value = true
  try {
    const act = detail.value.kind === 2
      ? null
      : (action.value === 'NONE' ? 'NONE' : null)
    await reportApi.handle(detail.value.id, pass, act, r)
    ElMessage.success(pass ? (detail.value.kind === 2 ? '申诉已通过，内容已恢复' : '已处置') : '已驳回')
    drawer.value = false
    load()
    loadStats()
    reloadPending()
  } finally {
    acting.value = false
  }
}

// 顶栏刷新按钮会广播事件，这里跟着重拉
function onRefresh() { load(); loadStats() }
onMounted(() => {
  load()
  loadStats()
  window.addEventListener('admin:refresh', onRefresh)
})
onUnmounted(() => window.removeEventListener('admin:refresh', onRefresh))
</script>

<style scoped>
.kind-chip {
  display: inline-block;
  font-size: 11px; font-weight: 700;
  padding: 1px 8px; border-radius: var(--r-pill);
}
.kind-chip.report { background: #E3F7F0; color: #0E9A85; }
.kind-chip.appeal { background: #EFFAF6; color: #12B79C; }
.sub { font-size: 11.5px; color: var(--ink-400); margin-top: 3px; }

.type-chip {
  flex: none;
  font-size: 11px; font-weight: 700;
  color: var(--ink-500); background: var(--surface-2);
  padding: 1px 7px; border-radius: var(--r-pill);
}
.obj-line { display: flex; align-items: center; gap: 7px; min-width: 0; }
.obj-title {
  font-size: 13px; font-weight: 600; color: var(--ink-900);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.reporter { font-size: 13px; color: var(--ink-700); }
.reason-chip {
  display: inline-block;
  font-size: 11.5px; font-weight: 600;
  color: var(--accent-600); background: #FDF4EE;
  padding: 1px 7px; border-radius: var(--r-sm);
}
.reason-text {
  font-size: 12px; color: var(--ink-400); margin-top: 4px; line-height: 1.5;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}

/* 抽屉 */
.rp-detail { padding: 0 4px 20px; }
.rp-top { display: flex; align-items: center; gap: 9px; margin-bottom: 18px; }
.rp-reason { font-size: 13px; font-weight: 700; color: var(--ink-800); }
.rp-no { margin-left: auto; font-size: 12px; color: var(--ink-400); font-family: var(--font-num); }

.rp-sec { margin-bottom: 22px; }
.rp-sec h4 {
  font-size: 13px; font-weight: 700; color: var(--ink-900);
  padding-left: 9px; border-left: 3px solid var(--brand-500);
  margin-bottom: 12px; line-height: 1.2;
}
.rp-objcard { border: 1px solid var(--line-soft); border-radius: var(--r-md); padding: 14px 16px; background: var(--surface-2); }
.rp-objhead { display: flex; align-items: center; gap: 8px; }
.rp-objtitle { font-weight: 700; font-size: 14px; color: var(--ink-900); flex: 1; min-width: 0; }
.rp-summary { margin: 10px 0 0; font-size: 12.5px; color: var(--ink-500); line-height: 1.6; }
.rp-content {
  margin-top: 10px; max-height: 190px; overflow-y: auto;
  background: #fff; border: 1px solid var(--line-soft); border-radius: var(--r-sm);
  padding: 10px 12px;
  font-size: 12.5px; line-height: 1.8; color: var(--ink-600);
  word-break: break-word;
}
.rp-missing { margin: 10px 0 0; font-size: 12.5px; color: var(--danger); }
.rp-objfoot { display: flex; align-items: center; gap: 12px; margin-top: 8px; }

.rp-kv { display: grid; grid-template-columns: 74px 1fr; gap: 8px 14px; margin: 0; font-size: 13px; }
.rp-kv dt { color: var(--ink-400); font-size: 12.5px; }
.rp-kv dd { margin: 0; color: var(--ink-800); line-height: 1.65; word-break: break-word; }
.rp-kv dd.rp-empty { color: var(--ink-300); }
.rp-kv dd.rp-snapshot { color: var(--ink-500); font-size: 12.5px; }

.rp-action {
  border-top: 1px dashed var(--line);
  padding-top: 18px;
}
.rp-field { margin-bottom: 14px; }
.rp-field label { display: block; font-size: 12.5px; font-weight: 700; color: var(--ink-700); margin-bottom: 8px; }
.rp-field label em { color: var(--danger); font-style: normal; }
.rp-tip {
  font-size: 12px; color: var(--ink-400); line-height: 1.7;
  background: var(--brand-50); color: var(--brand-700);
  padding: 8px 12px; border-radius: var(--r-sm); margin: 0 0 14px;
}
.rp-btns { display: flex; justify-content: flex-end; gap: 10px; margin-top: 18px; }
</style>
