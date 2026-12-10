<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">购物车</h1>
      <p class="page-sub">确认票种与数量，结算后即可开启旅程</p>
    </div>

    <div class="card cart-panel enter-anim" v-if="items.length">
      <div class="cart-head">
        <span>票种信息</span>
        <span>单价</span>
        <span>数量</span>
        <span>小计</span>
        <span></span>
      </div>

      <div v-for="it in items" :key="it.id" class="cart-row">
        <div class="cart-product">
          <!-- selected 后端返回 1/0，el-checkbox 只认 true/false，必须显式转换，否则勾选态显示不出来 -->
          <el-checkbox :model-value="it.selected === 1" @update:model-value="v => { it.selected = v ? 1 : 0; update(it) }" />
          <div class="ticket-thumb"><el-icon><Ticket /></el-icon></div>
          <div class="product-info">
            <div class="product-name">{{ it.name }}</div>
            <div class="muted">库存 {{ it.stock }} 张</div>
          </div>
        </div>
        <div class="cell-price">¥{{ it.price }}</div>
        <div class="cell-qty">
          <el-input-number v-model="it.quantity" :min="1" :max="it.stock" size="small" @change="update(it)" />
        </div>
        <div class="cell-subtotal">¥{{ it.subtotal }}</div>
        <div class="cell-remove">
          <el-button text type="danger" @click="remove(it)"><el-icon><Delete /></el-icon></el-button>
        </div>
      </div>

      <!-- 结算栏 -->
      <div class="checkout-bar">
        <span class="selected-count">已选 <b>{{ selectedItems.length }}</b> 种票</span>
        <div class="checkout-total">
          <span>合计</span>
          <span class="price">¥{{ total }}</span>
        </div>
        <el-button type="primary" size="large" :disabled="!selectedItems.length" @click="checkout">
          去结算 <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
    </div>

    <el-empty v-else description="购物车是空的，去景点页挑选门票吧">
      <el-button type="primary" @click="$router.push('/spots')">逛逛景点</el-button>
    </el-empty>

    <!-- 确认订单弹窗 -->
    <el-dialog v-model="checkoutVisible" title="确认订单" width="520px" class="order-dialog">
      <div class="order-summary">
        <div class="summary-line"><span>票种</span><span>{{ selectedItems.map(i => i.name + ' ×' + i.quantity).join('，') }}</span></div>
        <div class="summary-line"><span>商品总额</span><span>¥{{ money(total) }}</span></div>
        <div v-if="discount > 0" class="summary-line"><span>优惠券</span><span class="minus">-¥{{ money(discount) }}</span></div>
        <div class="summary-line total"><span>应付金额</span><span class="price">¥{{ money(payAmount) }}</span></div>
      </div>
      <el-form label-width="90px">
        <el-form-item label="优惠券">
          <CouponPicker v-model="couponId" :amount="total" :cart-ids="cartIdStr" @update:discount="d => discount = d" />
        </el-form-item>
        <el-form-item label="联系人"><el-input v-model="orderForm.receiverName" placeholder="姓名" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="orderForm.receiverPhone" placeholder="手机号" /></el-form-item>
        <el-form-item label="出行日期">
          <el-date-picker v-model="orderForm.travelDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="orderForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitOrder">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { orderApi } from '../api'
import CouponPicker from '../components/CouponPicker.vue'

const router = useRouter()
const items = ref([])
const checkoutVisible = ref(false)
const submitting = ref(false)
const couponId = ref(null)
const discount = ref(0)
const orderForm = ref({ receiverName: '', receiverPhone: '', travelDate: '', remark: '' })
const selectedItems = computed(() => items.value.filter(i => i.selected))
const total = computed(() => selectedItems.value.reduce((s, i) => s + Number(i.subtotal), 0))
const payAmount = computed(() => Math.max(0, total.value - Number(discount.value || 0)))
// 传给后端算「景点限定券」能否使用
const cartIdStr = computed(() => selectedItems.value.map(i => i.id).join(','))
const money = v => Number(v || 0).toFixed(2)

async function load() { items.value = await orderApi.cart() }
async function update(it) {
  await orderApi.updateCart(it.id, it.quantity, it.selected ? 1 : 0)
  it.subtotal = Number((it.price * it.quantity).toFixed(2))
}
async function remove(it) {
  await orderApi.delCart(it.id)
  ElMessage.success('已删除')
  load()
}
function checkout() {
  orderForm.value.receiverName = JSON.parse(localStorage.getItem('user') || '{}').nickname || ''
  couponId.value = null
  discount.value = 0
  checkoutVisible.value = true
}
async function submitOrder() {
  if (!orderForm.value.receiverName || !orderForm.value.receiverPhone)
    return ElMessage.warning('请填写联系人和手机号')
  submitting.value = true
  try {
    const oid = await orderApi.submit({
      cartIds: selectedItems.value.map(i => i.id),
      userCouponId: couponId.value || undefined,
      ...orderForm.value,
    })
    ElMessage.success('下单成功')
    checkoutVisible.value = false
    router.push({ path: '/orders', query: { pay: oid } })
  } finally {
    submitting.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.cart-panel { padding: 8px 24px 24px; }
.cart-head, .cart-row {
  display: grid;
  grid-template-columns: minmax(260px, 1fr) 100px 130px 110px 44px;
  align-items: center;
  gap: 12px;
}
.cart-head {
  padding: 16px 0;
  font-size: var(--fs-sm);
  font-weight: 700;
  color: var(--ink-400);
  border-bottom: 1px solid var(--line);
}
.cart-row { padding: 18px 0; border-bottom: 1px solid var(--line-soft); }
.cart-product { display: flex; align-items: center; gap: 14px; min-width: 0; }
.ticket-thumb {
  width: 68px; height: 52px; flex-shrink: 0;
  border-radius: var(--r-md);
  display: flex; align-items: center; justify-content: center;
  font-size: 22px;
  color: var(--brand-600);
  background: linear-gradient(135deg, var(--brand-100), var(--brand-50));
}
.product-info { min-width: 0; }
.product-name { font-weight: 600; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.cell-price { color: var(--ink-500); font-family: var(--font-num); }
.cell-subtotal { font-weight: 700; font-family: var(--font-num); color: var(--accent-600); font-size: var(--fs-md); }
.cell-remove { text-align: center; }

.checkout-bar {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 24px;
  padding-top: 24px;
}
.selected-count { color: var(--ink-500); font-size: var(--fs-sm); margin-right: auto; }
.selected-count b { color: var(--brand-600); font-family: var(--font-num); }
.checkout-total { display: flex; align-items: baseline; gap: 10px; color: var(--ink-500); font-size: var(--fs-sm); }
.checkout-total .price { font-size: 28px; }

.order-summary {
  background: var(--surface-2);
  border-radius: var(--r-md);
  padding: 16px 18px;
  margin-bottom: 20px;
}
.summary-line { display: flex; justify-content: space-between; gap: 16px; font-size: var(--fs-sm); padding: 4px 0; }
.summary-line > span:first-child { color: var(--ink-400); flex-shrink: 0; }
.summary-line > span:last-child { text-align: right; color: var(--ink-700); }
.summary-line.total { border-top: 1px solid var(--line); margin-top: 8px; padding-top: 12px; align-items: baseline; }
.summary-line.total .price { font-size: 22px; }
.summary-line .minus { color: var(--accent-600); font-family: var(--font-num); }

@media (max-width: 760px) {
  .cart-head { display: none; }
  /* 手机上一行放不下五个格子：商品占整行，价格与数量同排，小计右对齐，
     删除按钮绝对定位到右上角，才不会把数量选择器挤出屏幕 */
  .cart-row {
    position: relative;
    grid-template-columns: 1fr auto;
    row-gap: 8px;
    padding: 18px 0;
  }
  .cart-product { grid-column: 1 / -1; padding-right: 36px; }
  .cell-price { grid-column: 1; grid-row: 2; align-self: center; }
  .cell-qty { grid-column: 2; grid-row: 2; justify-self: end; }
  .cell-subtotal { grid-column: 1 / -1; grid-row: 3; justify-self: end; }
  .cell-remove { position: absolute; top: 10px; right: 0; }
  .checkout-bar { flex-wrap: wrap; gap: 14px; }
  .selected-count { width: 100%; }
}
</style>
