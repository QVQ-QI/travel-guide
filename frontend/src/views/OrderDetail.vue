<template>
  <div class="container detail-page" v-loading="loading">
    <div class="breadcrumb">
      <router-link to="/orders">我的订单</router-link>
      <span>/</span>
      <span>订单详情</span>
    </div>

    <template v-if="order">
      <!-- 状态头 -->
      <div :class="['status-card', meta.tone]">
        <div class="status-left">
          <div class="status-icon"><el-icon><component :is="meta.icon" /></el-icon></div>
          <div>
            <h2 class="status-title">{{ meta.text }}</h2>
            <p class="status-sub">{{ meta.sub }}</p>
          </div>
        </div>
        <div class="status-actions">
          <template v-if="order.status === 0">
            <el-button @click="cancelOrder">取消订单</el-button>
            <el-button type="primary" @click="payVisible = true">立即支付</el-button>
          </template>
          <template v-else>
            <el-button @click="$router.push('/orders')">返回订单列表</el-button>
            <el-button v-if="order.canRefund" type="danger" plain @click="refundVisible = true">申请退款</el-button>
          </template>
        </div>
      </div>

      <!-- 倒计时 -->
      <div v-if="order.status === 0" class="countdown-bar">
        <el-icon><Clock /></el-icon>
        <span>请在 <b>{{ remainText }}</b> 内完成支付，超时订单将自动关闭并释放库存</span>
      </div>

      <!-- 进度 -->
      <div class="card steps-card">
        <el-steps :active="stepActive" :process-status="order.status === 2 || order.status === 4 ? 'error' : 'process'" finish-status="success" align-center>
          <el-step title="提交订单" :description="fmt(order.createTime)" />
          <el-step title="完成支付" :description="order.payTime ? fmt(order.payTime) : '等待支付'" />
          <el-step title="出行使用" :description="order.status === 3 ? '已核销' : order.status === 4 ? '未出行，已退款' : '凭订单入园'" />
        </el-steps>
      </div>

      <div class="detail-grid">
        <div class="main-col">
          <!-- 票种明细 -->
          <div class="card sec">
            <div class="sec-head"><h3>门票明细</h3><span class="muted">{{ order.items.length }} 项</span></div>
            <div v-for="it in order.items" :key="it.id" class="item-row">
              <div class="item-thumb">
                <img v-if="it.productImage" :src="it.productImage" :alt="it.productName" @error="it.productImage = null" />
                <el-icon v-else><Ticket /></el-icon>
              </div>
              <div class="item-main">
                <div class="item-name">{{ it.productName }}</div>
                <div class="muted">¥{{ money(it.price) }} × {{ it.quantity }}</div>
              </div>
              <div class="item-sub">¥{{ money(it.subtotal) }}</div>
              <div class="item-act">
                <span v-if="it.reviewId" class="rated">
                  <el-icon><Star /></el-icon>{{ it.reviewRating }} 星
                </span>
                <el-button
                  v-else-if="order.canReview && it.spotId"
                  size="small"
                  type="primary"
                  plain
                  @click="openReview(it)"
                >评价</el-button>
              </div>
            </div>
          </div>

          <!-- 订单信息 -->
          <div class="card sec">
            <div class="sec-head"><h3>订单信息</h3></div>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">订单编号</span>
                <span class="info-value">
                  {{ order.orderNo }}
                  <el-icon class="copy" @click="copy(order.orderNo)"><CopyDocument /></el-icon>
                </span>
              </div>
              <div class="info-item">
                <span class="info-label">下单时间</span>
                <span class="info-value">{{ fmt(order.createTime) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">出行日期</span>
                <span class="info-value">{{ order.travelDate || '未指定' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">联系人</span>
                <span class="info-value">{{ order.receiverName || '—' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">联系电话</span>
                <span class="info-value">{{ order.receiverPhone || '—' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">买家</span>
                <span class="info-value">{{ order.userName }}</span>
              </div>
              <div class="info-item full" v-if="order.remark">
                <span class="info-label">备注</span>
                <span class="info-value">{{ order.remark }}</span>
              </div>
            </div>
          </div>
          <!-- 退款进度 -->
          <div v-if="order.refund" class="card sec">
            <div class="sec-head">
              <h3>退款进度</h3>
              <el-tag :type="refundMeta.tone" effect="light" round>{{ refundMeta.text }}</el-tag>
            </div>
            <div class="info-grid">
              <div class="info-item">
                <span class="info-label">退款单号</span>
                <span class="info-value mono">{{ order.refund.refundNo }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">退款金额</span>
                <span class="info-value refund-amount">¥{{ money(order.refund.amount) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">申请时间</span>
                <span class="info-value">{{ fmt(order.refund.applyTime) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">处理时间</span>
                <span class="info-value">{{ order.refund.auditTime ? fmt(order.refund.auditTime) : '待处理' }}</span>
              </div>
              <div class="info-item full">
                <span class="info-label">申请原因</span>
                <span class="info-value">{{ order.refund.reason }}</span>
              </div>
              <div class="info-item full" v-if="order.refund.rejectReason">
                <span class="info-label">驳回理由</span>
                <span class="info-value reject">{{ order.refund.rejectReason }}</span>
              </div>
            </div>
            <p v-if="order.refund.status === 0" class="refund-note">
              平台会在 24 小时内处理，结果将通过站内消息通知你。
            </p>
          </div>

        </div>

        <aside class="side-col">
          <!-- 金额 -->
          <div class="card sec">
            <div class="sec-head"><h3>金额结算</h3></div>
            <div class="amount-line"><span>商品总额</span><span>¥{{ money(order.totalAmount) }}</span></div>
            <div class="amount-line" v-if="Number(order.discountAmount) > 0">
              <span>{{ order.coupon ? order.coupon.name : '优惠券' }}</span>
              <span class="minus">-¥{{ money(order.discountAmount) }}</span>
            </div>
            <div class="amount-total"><span>实付金额</span><span class="price">¥{{ money(order.payAmount) }}</span></div>
            <div class="amount-line" v-if="order.status === 4">
              <span>已退款</span><span class="minus">-¥{{ money(order.payAmount) }}</span>
            </div>
            <p v-if="order.coupon" class="coupon-desc">{{ order.coupon.desc }}</p>
          </div>

          <!-- 支付信息 -->
          <div class="card sec">
            <div class="sec-head"><h3>支付信息</h3></div>
            <template v-if="order.payment">
              <div class="info-item">
                <span class="info-label">支付方式</span>
                <span class="info-value">{{ order.payment.payType === 2 ? '微信支付' : '支付宝' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">支付时间</span>
                <span class="info-value">{{ fmt(order.payment.payTime) }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">交易流水号</span>
                <span class="info-value mono">{{ order.payment.payNo }}</span>
              </div>
            </template>
            <p v-else class="muted empty-pay">
              {{ order.status === 2 ? closeText : '订单尚未支付' }}
            </p>
          </div>
        </aside>
      </div>

      <PayDialog v-model:visible="payVisible" :order="order" @paid="load" />
      <ReviewDialog v-model:visible="reviewVisible" :item="reviewItem" :order="order" @submitted="load" />

      <el-dialog v-model="refundVisible" title="申请退款" width="480px">
        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="提交后由平台审核，通过后按原支付方式全额退回，使用的优惠券会一并返还。"
        />
        <div class="refund-amount">
          退款金额 <b>¥{{ money(order?.payAmount) }}</b>
        </div>
        <el-form label-position="top">
          <el-form-item label="退款原因">
            <el-input
              v-model="refundReason"
              type="textarea"
              :rows="3"
              maxlength="200"
              show-word-limit
              placeholder="请简单说明原因，便于平台更快处理"
            />
          </el-form-item>
        </el-form>
        <div class="quick-reasons">
          <span v-for="r in reasons" :key="r" class="qr" @click="refundReason = r">{{ r }}</span>
        </div>
        <template #footer>
          <el-button @click="refundVisible = false">再想想</el-button>
          <el-button type="danger" :loading="refunding" @click="submitRefund">提交申请</el-button>
        </template>
      </el-dialog>
    </template>

    <el-result
      v-else-if="loadError"
      icon="warning"
      :title="loadError"
      sub-title="请确认订单号是否正确，或返回列表查看自己的订单"
    >
      <template #extra>
        <el-button type="primary" @click="$router.push('/orders')">返回我的订单</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, markRaw } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Wallet, CircleCheckFilled, CircleCloseFilled, Tickets, Ticket,
  Clock, CopyDocument
} from '@element-plus/icons-vue'
import { orderApi, refundApi } from '../api'
import PayDialog from '../components/PayDialog.vue'
import ReviewDialog from '../components/ReviewDialog.vue'

const route = useRoute()
const order = ref(null)
const loading = ref(true)
const loadError = ref('')
const payVisible = ref(false)
const reviewVisible = ref(false)
const reviewItem = ref(null)
const refundVisible = ref(false)
const refundReason = ref('')
const refunding = ref(false)
const reasons = ['行程有变，去不了了', '买错票种 / 数量', '天气原因', '重复下单']
const now = ref(Date.now())
let timer = null
let reloading = false

const STATUS = {
  0: { text: '等待支付', sub: '完成支付后即可凭订单信息入园', icon: markRaw(Wallet), tone: 'warn' },
  1: { text: '支付成功', sub: '请按出行日期前往景区，凭订单号与手机号入园', icon: markRaw(CircleCheckFilled), tone: 'ok' },
  2: { text: '订单已关闭', sub: '库存已释放，可重新下单', icon: markRaw(CircleCloseFilled), tone: 'mute' },
  3: { text: '已使用', sub: '本次旅程已完成，期待你的攻略', icon: markRaw(Tickets), tone: 'done' },
  4: { text: '已退款', sub: '款项已原路退回，优惠券已返还到账户', icon: markRaw(CircleCloseFilled), tone: 'back' }
}
const meta = computed(() => {
  // 已支付但退款在审：顶部状态要说明「正在退款」，否则用户会以为还好好的
  if (order.value?.status === 1 && order.value?.refund?.status === 0) {
    return { text: '退款审核中', sub: '退款申请已提交，平台会在 24 小时内处理', icon: markRaw(Clock), tone: 'warn' }
  }
  return STATUS[order.value?.status] || STATUS[0]
})
const refundMeta = computed(() => {
  const s = order.value?.refund?.status
  if (s === 0) return { text: '审核中', tone: 'warning' }
  if (s === 1) return { text: '已退款', tone: 'success' }
  if (s === 2) return { text: '已驳回', tone: 'danger' }
  return { text: '—', tone: 'info' }
})
const closeText = computed(() => ({
  TIMEOUT: '订单超时未支付，系统已自动关闭并释放库存',
  ADMIN: '订单已被管理员关闭',
  USER: '订单已由你主动取消'
}[order.value?.closeReason] || '订单已取消'))

const stepActive = computed(() => {
  const s = order.value?.status
  if (s === 0) return 1
  if (s === 1) return 2
  // 已退款：停在第二步，第三步由 process-status=error 标红，避免"已出行"的错觉
  if (s === 4) return 2
  return 3
})

const remainText = computed(() => {
  if (!order.value?.expireAt) return '--:--'
  const ms = new Date(order.value.expireAt).getTime() - now.value
  if (ms <= 0) return '00:00'
  const m = Math.floor(ms / 60000)
  const s = Math.floor((ms % 60000) / 1000)
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

function money(v) { return Number(v || 0).toFixed(2) }
function fmt(v) {
  if (!v) return '—'
  const d = new Date(v)
  if (Number.isNaN(d.getTime())) return v
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

async function copy(text) {
  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success('订单号已复制')
  } catch {
    ElMessage.warning('浏览器不允许自动复制，请手动选中')
  }
}

function openReview(item) {
  reviewItem.value = { ...item, payTime: order.value?.payTime }
  reviewVisible.value = true
}

async function load() {
  loadError.value = ''
  try {
    order.value = await orderApi.detail(route.params.id)
  } catch (e) {
    // 订单不存在或不是本人订单：接口层已弹提示，这里给出可返回的兜底页面
    loadError.value = (e && e.message) || '订单不存在或无权查看'
  } finally {
    loading.value = false
  }
}

async function cancelOrder() {
  await ElMessageBox.confirm('确定取消该订单吗？库存将自动回滚', '提示', { type: 'warning' })
  await orderApi.cancel(order.value.id)
  ElMessage.success('已取消')
  load()
}

async function submitRefund() {
  const r = refundReason.value.trim()
  if (r.length < 4) return ElMessage.warning('请简单说明退款原因（至少 4 个字）')
  refunding.value = true
  try {
    await refundApi.apply(order.value.id, r)
    ElMessage.success('退款申请已提交，请等待审核')
    refundVisible.value = false
    refundReason.value = ''
    load()
  } finally {
    refunding.value = false
  }
}

onMounted(async () => {
  await load()
  timer = setInterval(() => {
    now.value = Date.now()
    // 倒计时归零说明后端定时任务很快会关单，这里主动刷新一次拿最新状态
    if (order.value?.status === 0 && order.value.expireAt &&
        new Date(order.value.expireAt).getTime() <= now.value && !reloading) {
      reloading = true
      setTimeout(() => { load().finally(() => { reloading = false }) }, 1500)
    }
  }, 1000)
})
onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
.detail-page { max-width: 1080px; }
.breadcrumb { display: flex; gap: 8px; font-size: var(--fs-sm); color: var(--ink-400); margin-bottom: 20px; }
.breadcrumb a:hover { color: var(--brand-600); }
.breadcrumb span:last-child { color: var(--ink-500); }

.status-card {
  display: flex; justify-content: space-between; align-items: center; gap: 20px;
  padding: 26px 30px;
  border-radius: var(--r-lg);
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.status-card.warn { background: linear-gradient(135deg, #FFF7E6, #FFEFD5); }
.status-card.ok { background: linear-gradient(135deg, var(--brand-50), #E4F5EC); }
.status-card.mute { background: linear-gradient(135deg, #F6F7F8, #ECEEF0); }
.status-card.done { background: linear-gradient(135deg, #EEF4FF, #E3EDFF); }
.status-card.back { background: linear-gradient(135deg, #FFF1EF, #FFE3DE); }
.status-left { display: flex; align-items: center; gap: 18px; }
.status-icon {
  width: 54px; height: 54px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  background: rgba(255, 255, 255, .8); font-size: 26px;
}
.status-card.warn .status-icon { color: #C77A00; }
.status-card.ok .status-icon { color: var(--brand-600); }
.status-card.mute .status-icon { color: var(--ink-400); }
.status-card.done .status-icon { color: #2F6BE0; }
.status-card.back .status-icon { color: var(--danger); }
.status-title { font-size: var(--fs-xl); margin: 0 0 4px; color: var(--ink-900); }
.status-sub { margin: 0; color: var(--ink-500); font-size: var(--fs-sm); }

.countdown-bar {
  display: flex; align-items: center; gap: 8px;
  padding: 11px 18px; margin-bottom: 14px;
  background: #FFF4E5; border: 1px dashed #F0C27A;
  border-radius: var(--r-md); color: #8A5A00; font-size: var(--fs-sm);
}
.countdown-bar b { font-family: var(--font-num); font-size: var(--fs-md); letter-spacing: .5px; }

.steps-card { padding: 26px 18px 10px; margin-bottom: 14px; }
:deep(.el-step__description) { font-size: var(--fs-xs); }

.detail-grid { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 14px; align-items: start; }
.main-col, .side-col { display: flex; flex-direction: column; gap: 14px; min-width: 0; }
.card.sec { padding: 20px 24px; }
.sec-head { display: flex; justify-content: space-between; align-items: baseline; margin-bottom: 14px; }
.sec-head h3 { font-size: var(--fs-md); margin: 0; color: var(--ink-900); }

.item-row { display: flex; align-items: center; gap: 14px; padding: 12px 0; border-top: 1px solid var(--line-soft); }
.item-row:first-of-type { border-top: 0; padding-top: 0; }
.item-thumb {
  width: 64px; height: 50px; flex-shrink: 0; border-radius: var(--r-md); overflow: hidden;
  display: flex; align-items: center; justify-content: center;
  background: var(--brand-50); color: var(--brand-500); font-size: 20px;
}
.item-thumb img { width: 100%; height: 100%; object-fit: cover; }
.item-main { flex: 1; min-width: 0; }
.item-name { font-weight: 600; color: var(--ink-800); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.item-sub { font-family: var(--font-num); font-weight: 700; }
.item-act { flex-shrink: 0; min-width: 52px; text-align: right; }
.rated {
  display: inline-flex; align-items: center; gap: 3px;
  color: var(--accent-600); font-size: var(--fs-xs);
  font-weight: 700; font-family: var(--font-num); white-space: nowrap;
}
.rated .el-icon { font-size: 13px; }

.info-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 14px 20px; }
.info-item { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
/* 右栏是单列堆叠，需要自己补间距；左栏交给 grid gap */
.side-col .info-item + .info-item { margin-top: 12px; }
.info-item.full { grid-column: 1 / -1; }
.info-label { color: var(--ink-400); font-size: var(--fs-xs); }
.info-value { color: var(--ink-800); font-size: var(--fs-sm); word-break: break-all; display: flex; align-items: center; gap: 6px; }
.info-value.mono { font-family: var(--font-num); letter-spacing: .3px; }
.copy { cursor: pointer; color: var(--ink-400); }
.copy:hover { color: var(--brand-600); }

.amount-line { display: flex; justify-content: space-between; padding: 7px 0; color: var(--ink-500); font-size: var(--fs-sm); }
.amount-line span:last-child { font-family: var(--font-num); color: var(--ink-700); }
.amount-line .minus { color: var(--accent-600); }
.coupon-desc {
  margin: 8px 0 0; font-size: var(--fs-xs); color: var(--ink-400); line-height: 1.6;
  padding-top: 8px; border-top: 1px dashed var(--line);
}
.refund-amount {
  display: flex; align-items: baseline; gap: 8px;
  margin: 16px 0 4px; font-size: var(--fs-sm); color: var(--ink-500);
}
.refund-amount b { font-family: var(--font-num); font-size: 24px; color: var(--accent-600); }
.refund-amount + .el-form { margin-top: 10px; }
.quick-reasons { display: flex; flex-wrap: wrap; gap: 8px; margin-top: -6px; }
.qr {
  font-size: var(--fs-xs); color: var(--ink-500);
  padding: 4px 10px; border-radius: 999px;
  background: var(--surface-2); border: 1px solid var(--line);
  cursor: pointer; transition: all .16s ease;
}
.qr:hover { color: var(--accent-600); border-color: var(--accent-400); background: #FFF7F3; }
.refund-note { margin: 12px 0 0; font-size: var(--fs-xs); color: var(--ink-400); line-height: 1.6; }
.info-value.reject { color: var(--danger); }
.amount-total {
  display: flex; justify-content: space-between; align-items: baseline;
  margin-top: 10px; padding-top: 14px; border-top: 1px solid var(--line-soft);
  font-weight: 700; color: var(--ink-900);
}
.amount-total .price { font-size: 26px; }
.empty-pay { font-size: var(--fs-sm); line-height: 1.7; margin: 4px 0 0; }

@media (max-width: 860px) {
  .detail-grid { grid-template-columns: 1fr; }
  .status-card { padding: 22px; }
  .info-grid { grid-template-columns: 1fr; }
}
</style>
