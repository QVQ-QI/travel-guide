<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">领券中心</h1>
      <p class="page-sub">先领券再下单，门票更划算</p>
    </div>

    <div class="coupon-hero enter-anim">
      <div>
        <div class="hero-kicker">COUPON</div>
        <h2>这一趟，省一点</h2>
        <p>满减、折扣、景点专属券，领了就能在结算时直接抵扣</p>
      </div>
      <router-link to="/my-coupons" class="hero-link">
        我的优惠券<el-icon><ArrowRight /></el-icon>
      </router-link>
    </div>

    <div v-loading="loading" class="coupon-grid">
      <CouponCard v-for="c in list" :key="c.id" :c="c" :disabled="!c.canReceive">
        <div class="card-act">
          <el-button
            v-if="c.canReceive"
            type="primary"
            round
            :loading="busyId === c.id"
            @click="receive(c)"
          >立即领取</el-button>
          <el-button v-else disabled round>{{ c.blockReason }}</el-button>
          <span v-if="c.canReceive && c.myCount > 0" class="mine">已领 {{ c.myCount }} 张</span>
        </div>
      </CouponCard>
    </div>

    <el-empty
      v-if="!loading && !list.length"
      description="暂时没有可领的券，过几天再来看看"
    />

    <p v-if="list.length" class="foot-note">
      券的数量有限，领取后请在有效期内使用；同一订单只能使用一张券。
    </p>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight } from '@element-plus/icons-vue'
import { couponApi } from '../api'
import { useUserStore } from '../stores/user'
import CouponCard from '../components/CouponCard.vue'

const router = useRouter()
const store = useUserStore()
const list = ref([])
const loading = ref(true)
const busyId = ref(null)

async function load() {
  loading.value = true
  try {
    list.value = await couponApi.center()
  } finally {
    loading.value = false
  }
}

async function receive(c) {
  if (!store.isLogin()) {
    ElMessage.warning('登录后才能领券')
    return router.push({ path: '/login', query: { redirect: '/coupons' } })
  }
  busyId.value = c.id
  try {
    await couponApi.receive(c.id)
    ElMessage.success('领取成功，结算时即可使用')
    await load()
  } finally {
    busyId.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 22px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.coupon-hero {
  display: flex; align-items: center; justify-content: space-between; gap: 24px;
  padding: 26px 30px;
  margin-bottom: 22px;
  border-radius: var(--r-lg);
  background: linear-gradient(120deg, var(--brand-800), var(--brand-600) 62%, var(--brand-500));
  color: #fff;
  position: relative;
  overflow: hidden;
}
/* 右侧一圈淡淡的光晕，避免大块纯色显得空 */
/* 这块是纯装饰的绝对定位层，会盖在右侧按钮上，必须让它不接收鼠标事件 */
.coupon-hero::after {
  content: '';
  position: absolute; right: -60px; top: -80px;
  width: 260px; height: 260px; border-radius: 50%;
  background: rgba(255, 255, 255, .08);
  pointer-events: none;
}
.hero-kicker { font-size: 11px; letter-spacing: 3px; opacity: .7; font-weight: 700; }
.coupon-hero h2 { margin: 6px 0 6px; font-size: 26px; letter-spacing: .5px; }
.coupon-hero p { margin: 0; font-size: var(--fs-sm); color: rgba(255, 255, 255, .82); }
.hero-link {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 10px 20px; border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, .4);
  color: #fff; font-size: var(--fs-sm); font-weight: 600;
  white-space: nowrap; flex-shrink: 0;
  position: relative; z-index: 1;
  transition: background .2s ease, border-color .2s ease;
}
.hero-link:hover { background: rgba(255, 255, 255, .14); border-color: #fff; }

.coupon-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  min-height: 120px;
}
.card-act { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.card-act .el-button { margin: 0; }
.mine { font-size: 11px; color: var(--ink-400); }
.foot-note {
  margin: 20px 0 0;
  font-size: var(--fs-xs);
  color: var(--ink-400);
  text-align: center;
}

@media (max-width: 860px) {
  .coupon-grid { grid-template-columns: minmax(0, 1fr); }
}
@media (max-width: 560px) {
  .coupon-hero { padding: 20px; flex-direction: column; align-items: flex-start; gap: 14px; }
  .coupon-hero h2 { font-size: 22px; }
}
</style>
