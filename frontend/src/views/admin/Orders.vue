<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>订单管理</h1>
        <p>已支付订单可在游客入园时核销为「已完成」，核销后不再重复计费</p>
      </div>
      <el-radio-group v-model="status" size="small" @change="reload">
        <el-radio-button :value="null">全部</el-radio-button>
        <el-radio-button :value="0">待支付</el-radio-button>
        <el-radio-button :value="1">已支付</el-radio-button>
        <el-radio-button :value="2">已取消</el-radio-button>
        <el-radio-button :value="3">已完成</el-radio-button>
        <el-radio-button :value="4">已退款</el-radio-button>
      </el-radio-group>
    </div>

    <div class="adm-toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索订单号 / 联系人 / 手机号"
        clearable
        style="width: 300px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="reload">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ total }} 笔</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading">
        <el-table-column label="订单号" width="200">
          <template #default="{ row }">
            <div class="ord-no">{{ row.orderNo }}</div>
            <div class="ord-time">{{ (row.createTime || '').replace('T', ' ').slice(5, 16) }}</div>
          </template>
        </el-table-column>

        <el-table-column label="商品" min-width="240">
          <template #default="{ row }">
            <div v-for="it in (row.items || []).slice(0, 2)" :key="it.id" class="ord-item">
              <span class="ord-item-name">{{ it.productName }}</span>
              <span class="ord-item-qty">×{{ it.quantity }}</span>
            </div>
            <div v-if="(row.items || []).length > 2" class="ord-more">等 {{ row.items.length }} 项</div>
          </template>
        </el-table-column>

        <el-table-column label="联系人" width="150">
          <template #default="{ row }">
            <div style="font-size:13px">{{ row.receiverName }}</div>
            <div style="font-size:11.5px;color:var(--ink-400)">{{ row.receiverPhone }}</div>
          </template>
        </el-table-column>

        <el-table-column prop="travelDate" label="出行日期" width="118" />

        <el-table-column label="金额" width="100">
          <template #default="{ row }"><span class="price">¥{{ row.payAmount }}</span></template>
        </el-table-column>

        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <el-tag :type="S_TAG[row.status]" effect="plain" size="small">{{ S_NAME[row.status] }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === 1" size="small" type="success" @click="markUsed(row)">核销</el-button>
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

    <!-- 订单详情 -->
    <el-drawer v-model="drawer" title="订单详情" size="460px">
      <template v-if="cur">
        <div class="dt-head">
          <div>
            <div class="dt-no">{{ cur.orderNo }}</div>
            <div class="dt-time">下单 {{ (cur.createTime || '').replace('T', ' ').slice(0, 16) }}</div>
          </div>
          <el-tag :type="S_TAG[cur.status]" effect="plain">{{ S_NAME[cur.status] }}</el-tag>
        </div>

        <el-descriptions :column="1" border size="small" style="margin-top: 16px">
          <el-descriptions-item label="联系人">{{ cur.receiverName }} · {{ cur.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="出行日期">{{ cur.travelDate || '未填写' }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ (cur.payTime || '').replace('T', ' ').slice(0, 16) || '未支付' }}</el-descriptions-item>
          <el-descriptions-item label="备注">{{ cur.remark || '无' }}</el-descriptions-item>
        </el-descriptions>

        <div class="dt-sec">票种明细</div>
        <el-table :data="cur.items || []" size="small" border>
          <el-table-column prop="productName" label="票种" min-width="140" />
          <el-table-column prop="price" label="单价" width="80" />
          <el-table-column prop="quantity" label="数量" width="64" />
          <el-table-column prop="subtotal" label="小计" width="86" />
        </el-table>

        <div class="dt-total">
          <span>应付金额</span>
          <b>¥{{ cur.payAmount }}</b>
        </div>

        <el-button
          v-if="cur.status === 1"
          type="success"
          style="width: 100%; margin-top: 16px"
          @click="markUsed(cur)"
        >核销此订单</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../../api'

const S_NAME = { 0: '待支付', 1: '已支付', 2: '已取消', 3: '已完成', 4: '已退款' }
const S_TAG = { 0: 'warning', 1: 'success', 2: 'info', 3: 'primary', 4: 'danger' }

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const status = ref(null)
const keyword = ref('')
const loading = ref(false)

const drawer = ref(false)
const cur = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await orderApi.adminList({
      status: status.value,
      keyword: keyword.value || undefined,
      current: page.value,
      size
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

function openDetail(row) {
  cur.value = row
  drawer.value = true
}

async function markUsed(row) {
  try {
    await ElMessageBox.confirm(`确认核销订单 ${row.orderNo}？`, '核销确认', { type: 'warning' })
  } catch { return }
  await orderApi.markUsed(row.id)
  ElMessage.success('已核销')
  drawer.value = false
  load()
}

onMounted(() => {
  load()
  window.addEventListener('admin:refresh', load)
})
onBeforeUnmount(() => window.removeEventListener('admin:refresh', load))
</script>

<style scoped>
.ord-no { font-family: var(--font-num); font-size: 12.5px; color: var(--ink-900); letter-spacing: .2px; }
.ord-time { font-size: 11.5px; color: var(--ink-400); margin-top: 2px; }
.ord-item { display: flex; gap: 8px; font-size: 12.5px; color: var(--ink-700); line-height: 1.7; }
.ord-item-name { max-width: 190px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.ord-item-qty { color: var(--ink-400); }
.ord-more { font-size: 11.5px; color: var(--ink-400); }

.dt-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; }
.dt-no { font-family: var(--font-num); font-weight: 700; font-size: 15px; }
.dt-time { font-size: 12px; color: var(--ink-400); margin-top: 4px; }
.dt-sec { font-weight: 700; font-size: 13px; margin: 18px 0 8px; }
.dt-total {
  display: flex; justify-content: space-between; align-items: baseline;
  margin-top: 14px; padding-top: 12px; border-top: 1px dashed var(--line);
  font-size: 13px; color: var(--ink-500);
}
.dt-total b { font-family: var(--font-num); font-size: 22px; color: var(--accent-600); }
</style>
