<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">我的订单</h1>
      <p class="page-sub">查看订单状态，随时继续你的旅程</p>
    </div>

    <div class="status-tabs enter-anim">
      <el-radio-group v-model="status" @change="load">
        <el-radio-button :value="null">全部</el-radio-button>
        <el-radio-button :value="0">待支付</el-radio-button>
        <el-radio-button :value="1">已支付</el-radio-button>
        <el-radio-button :value="2">已取消</el-radio-button>
        <el-radio-button :value="3">已使用</el-radio-button>
        <el-radio-button :value="4">已退款</el-radio-button>
      </el-radio-group>
    </div>

    <div v-for="o in orders" :key="o.id" class="card order-card enter-anim">
      <div class="order-head" @click="openDetail(o)">
        <div class="order-id">
          <el-icon><Document /></el-icon>
          <span>{{ o.orderNo }}</span>
          <span class="order-time">{{ fmt(o.createTime) }}</span>
        </div>
        <div class="order-head-right">
          <span v-if="o.status === 0" :class="['countdown', { urgent: urgent(o) }]">
            <el-icon><Clock /></el-icon>剩余 {{ remain(o) }}
          </span>
          <span v-else-if="o.pendingReview > 0" class="review-hint">
            <el-icon><Star /></el-icon>{{ o.pendingReview }} 项待评价
          </span>
          <span v-else-if="o.refundStatus === 0" class="refund-hint">
            <el-icon><RefreshLeft /></el-icon>退款审核中
          </span>
          <el-tag :type="statusType(o.status)" effect="dark" round>{{ statusText(o) }}</el-tag>
        </div>
      </div>

      <div class="order-items" @click="openDetail(o)">
        <div v-for="it in o.items" :key="it.id" class="order-item">
          <div class="ticket-thumb">
            <img v-if="it.productImage" :src="it.productImage" :alt="it.productName" @error="it.productImage = null" />
            <el-icon v-else><Ticket /></el-icon>
          </div>
          <div class="item-info">
            <div class="item-name">{{ it.productName }}</div>
            <div class="muted">¥{{ it.price }} × {{ it.quantity }}</div>
          </div>
          <div class="item-subtotal">¥{{ it.subtotal }}</div>
        </div>
      </div>

      <div class="order-foot">
        <span v-if="o.travelDate" class="travel-date"><el-icon><Calendar /></el-icon>出行日期 {{ o.travelDate }}</span>
        <span v-else class="travel-date muted">未指定出行日期</span>
        <div class="order-actions">
          <span class="paid-label">实付 <b class="price">¥{{ o.payAmount }}</b></span>
          <el-button size="small" @click="openDetail(o)">查看详情</el-button>
          <el-button v-if="o.pendingReview > 0" type="warning" plain size="small" @click="openDetail(o)">去评价</el-button>
          <el-button v-if="o.status === 0" type="danger" plain size="small" @click="cancel(o)">取消订单</el-button>
          <el-button v-if="o.status === 0" type="primary" size="small" @click="pay(o)">立即支付</el-button>
        </div>
      </div>
    </div>

    <el-empty v-if="!orders.length && !loading" description="暂无订单">
      <el-button type="primary" @click="$router.push('/spots')">去看看景点</el-button>
    </el-empty>

    <PayDialog v-model:visible="payVisible" :order="payOrder" @paid="load" />
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '../api'
import PayDialog from '../components/PayDialog.vue'

const route = useRoute()
const router = useRouter()
const status = ref(null)
const orders = ref([])
const payVisible = ref(false)
const payOrder = ref(null)
const loading = ref(false)
const now = ref(Date.now())
let timer = null
let reloading = false

const statusType = (s) => ({ 0: 'warning', 1: 'success', 2: 'info', 3: 'primary', 4: 'danger' }[s] || 'info')
const statusText = (o) => {
  if (o.status === 2) return o.closeReason === 'TIMEOUT' ? '超时关闭' : '已取消'
  return { 0: '待支付', 1: '已支付', 3: '已使用', 4: '已退款' }[o.status] || '未知'
}
function fmt(v) {
  if (!v) return ''
  const d = new Date(v)
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}
function remain(o) {
  if (!o.expireAt) return '--:--'
  const ms = new Date(o.expireAt).getTime() - now.value
  if (ms <= 0) return '00:00'
  const m = Math.floor(ms / 60000)
  const s = Math.floor((ms % 60000) / 1000)
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
}
const urgent = (o) => {
  const ms = new Date(o.expireAt).getTime() - now.value
  return ms > 0 && ms < 5 * 60 * 1000
}

async function load() {
  loading.value = true
  try {
    const data = await orderApi.my({ status: status.value })
    orders.value = data.records
  } finally {
    loading.value = false
  }
}
function openDetail(o) { router.push(`/order/${o.id}`) }
function pay(o) {
  payOrder.value = o
  payVisible.value = true
}
async function cancel(o) {
  await ElMessageBox.confirm('确定取消该订单吗？库存将自动回滚', '提示', { type: 'warning' })
  await orderApi.cancel(o.id)
  ElMessage.success('已取消')
  load()
}

onMounted(async () => {
  await load()
  if (route.query.pay) {
    const o = orders.value.find(x => x.id === Number(route.query.pay))
    if (o && o.status === 0) pay(o)
  }
  timer = setInterval(() => {
    now.value = Date.now()
    // 有订单倒计时归零时刷新一次，让后端关单结果及时反映到列表
    const expired = orders.value.some(o => o.status === 0 && o.expireAt &&
      new Date(o.expireAt).getTime() <= now.value)
    if (expired && !reloading) {
      reloading = true
      setTimeout(() => { load().finally(() => { reloading = false }) }, 1500)
    }
  }, 1000)
})
onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }
.status-tabs { margin-bottom: 20px; }

.order-card { margin-bottom: 16px; padding: 0; overflow: hidden; }
.order-head {
  display: flex; justify-content: space-between; align-items: center;
  padding: 16px 22px; cursor: pointer;
  background: var(--surface-2);
  border-bottom: 1px solid var(--line-soft);
}
.order-head-right { display: flex; align-items: center; gap: 12px; }
.order-id { display: flex; align-items: center; gap: 8px; font-size: var(--fs-sm); color: var(--ink-700); font-weight: 600; }
.order-id .el-icon { color: var(--brand-500); }
.order-time { color: var(--ink-400); font-weight: 400; margin-left: 6px; }
.countdown {
  display: inline-flex; align-items: center; gap: 4px;
  font-family: var(--font-num); font-size: var(--fs-sm);
  color: #B26B00; background: #FFF3E0; border-radius: 999px; padding: 3px 10px;
}
.countdown.urgent { color: #C0392B; background: #FDECEA; }
.review-hint {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: var(--fs-xs); font-weight: 600;
  color: var(--accent-600); background: var(--accent-50, #FFF6E8);
  border-radius: 999px; padding: 4px 10px;
}
.review-hint .el-icon { font-size: 13px; }
.refund-hint {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: var(--fs-xs); font-weight: 600;
  color: var(--danger); background: #FDECEA;
  border-radius: 999px; padding: 4px 10px;
}
.refund-hint .el-icon { font-size: 13px; }

.order-items { cursor: pointer; }
.order-item { display: flex; align-items: center; gap: 14px; padding: 16px 22px; }
.ticket-thumb {
  width: 66px; height: 52px; flex-shrink: 0;
  border-radius: var(--r-md); overflow: hidden;
  display: flex; align-items: center; justify-content: center;
  font-size: 22px; color: var(--brand-600);
  background: linear-gradient(135deg, var(--brand-100), var(--brand-50));
}
.ticket-thumb img { width: 100%; height: 100%; object-fit: cover; }
.item-info { flex: 1; min-width: 0; }
.item-name { font-weight: 600; }
.item-subtotal { font-weight: 700; font-family: var(--font-num); }

.order-foot {
  display: flex; justify-content: space-between; align-items: center;
  padding: 14px 22px;
  border-top: 1px solid var(--line-soft);
}
.travel-date { color: var(--ink-400); font-size: var(--fs-sm); display: inline-flex; align-items: center; gap: 5px; }
.order-actions { display: flex; align-items: center; gap: 10px; margin-left: auto; }
.paid-label { color: var(--ink-500); font-size: var(--fs-sm); margin-right: 6px; }
.paid-label .price { font-size: var(--fs-lg); margin-left: 4px; }

@media (max-width: 640px) {
  .order-head { flex-wrap: wrap; gap: 8px; }
  .order-time { width: 100%; margin-left: 0; }
  .order-head-right { width: 100%; justify-content: space-between; }
  .order-foot { flex-wrap: wrap; gap: 12px; }
  .order-actions { flex-wrap: wrap; margin-left: 0; }
}
</style>
