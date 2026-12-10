<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>退款审核</h1>
        <p>同意后订单转为「已退款」，库存与销量自动回滚，优惠券返还给用户</p>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-radio-group v-model="status" @change="load">
        <el-radio-button :value="0">待审核</el-radio-button>
        <el-radio-button :value="1">已退款</el-radio-button>
        <el-radio-button :value="2">已驳回</el-radio-button>
        <el-radio-button :value="null">全部</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="keyword"
        placeholder="退款单号 / 订单号 / 联系人"
        clearable
        style="width: 240px"
        @keyup.enter="load"
        @clear="load"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button @click="load">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ total }} 条</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading">
        <el-table-column label="订单 / 退款单" min-width="190">
          <template #default="{ row }">
            <div class="mono">{{ row.orderNo }}</div>
            <div class="sub">{{ row.refundNo }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="userName" label="用户" width="80" />
        <el-table-column label="退款金额" width="92">
          <template #default="{ row }">
            <b class="amount">¥{{ money(row.amount) }}</b>
            <div class="sub">实付 {{ money(row.payAmount) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申请原因" min-width="150">
          <template #default="{ row }">
            <div class="reason">{{ row.reason }}</div>
            <div v-if="row.rejectReason" class="reject">驳回：{{ row.rejectReason }}</div>
          </template>
        </el-table-column>
        <el-table-column label="申请时间" width="104">
          <template #default="{ row }">
            <div class="sub">{{ day(row.applyTime) }}</div>
            <div class="sub">{{ time(row.applyTime) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="84">
          <template #default="{ row }">
            <el-tag :type="TAG[row.status]" effect="light" size="small">{{ TEXT[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 0">
              <el-button size="small" type="primary" @click="pass(row)">同意</el-button>
              <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
            </template>
            <span v-else class="sub">{{ row.auditTime ? day(row.auditTime) : '—' }}</span>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && !rows.length" description="暂无退款申请" :image-size="90" />
    </div>

    <el-pagination
      v-if="total > size"
      v-model:current-page="current"
      :page-size="size"
      :total="total"
      layout="prev, pager, next"
      style="margin-top: 16px; justify-content: flex-end"
      @current-change="load"
    />

    <el-dialog v-model="rejectVisible" title="驳回退款申请" width="440px">
      <p class="dialog-tip">驳回理由会通过站内消息发给用户，请写清楚原因。</p>
      <el-input
        v-model="rejectReason"
        type="textarea"
        :rows="3"
        maxlength="200"
        show-word-limit
        placeholder="如：门票已核销使用，不符合退款条件"
      />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="acting" @click="doReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, inject } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { refundApi } from '../../api'

const TAG = { 0: 'warning', 1: 'success', 2: 'danger' }
const TEXT = { 0: '待审核', 1: '已退款', 2: '已驳回' }

const rows = ref([])
const total = ref(0)
const status = ref(0)
const keyword = ref('')
const current = ref(1)
const size = ref(10)
const loading = ref(false)
const acting = ref(false)
const rejectVisible = ref(false)
const rejectReason = ref('')
const rejectTarget = ref(null)

const reloadPending = inject('adminReloadPending', () => {})

const money = v => Number(v || 0).toFixed(2)
const day = v => (v ? String(v).slice(0, 10) : '—')
const time = v => (v ? String(v).slice(11, 16) : '')

async function load() {
  loading.value = true
  try {
    const data = await refundApi.adminList({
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

async function pass(row) {
  try {
    await ElMessageBox.confirm(
      `确认向「${row.userName || '该用户'}」退款 ¥${money(row.amount)}？订单将转为已退款，库存与销量会回滚。`,
      '同意退款',
      { type: 'warning', confirmButtonText: '确认退款' }
    )
  } catch { return }
  acting.value = true
  try {
    await refundApi.audit(row.id, true)
    ElMessage.success('已退款')
    load()
    reloadPending()
  } finally {
    acting.value = false
  }
}

function openReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function doReject() {
  const r = rejectReason.value.trim()
  if (!r) return ElMessage.warning('请填写驳回理由')
  acting.value = true
  try {
    await refundApi.audit(rejectTarget.value.id, false, r)
    ElMessage.success('已驳回')
    rejectVisible.value = false
    load()
    reloadPending()
  } finally {
    acting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.mono { font-family: var(--font-num); font-size: 12.5px; color: var(--ink-700); }
.sub { font-size: 11.5px; color: var(--ink-400); margin-top: 2px; }
.amount { font-family: var(--font-num); color: var(--accent-600); }
.reason { font-size: 13px; color: var(--ink-700); line-height: 1.5; }
.reject { font-size: 11.5px; color: var(--danger); margin-top: 3px; }
.dialog-tip { margin: 0 0 12px; font-size: var(--fs-sm); color: var(--ink-500); line-height: 1.6; }
</style>
