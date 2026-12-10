<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">我的优惠券</h1>
      <p class="page-sub">未使用的券会在这里等你，别放过期了</p>
    </div>

    <div class="mc-bar enter-anim">
      <el-radio-group v-model="tab" size="large">
        <el-radio-button value="0">未使用 {{ counts[0] }}</el-radio-button>
        <el-radio-button value="1">已使用 {{ counts[1] }}</el-radio-button>
        <el-radio-button value="2">已过期 {{ counts[2] }}</el-radio-button>
      </el-radio-group>
      <router-link to="/coupons" class="get-more">
        <el-icon><Present /></el-icon>去领券
      </router-link>
    </div>

    <div v-loading="loading" class="mc-grid">
      <CouponCard
        v-for="c in shown"
        :key="c.userCouponId"
        :c="c"
        :disabled="c.status !== 0"
        :tone="c.status === 1 ? 'used' : c.status === 2 ? 'expired' : 'live'"
      >
        <div class="mc-act">
          <template v-if="c.status === 0">
            <span v-if="daysLeft(c.expireTime) <= 7" class="urgent">
              仅剩 {{ daysLeft(c.expireTime) }} 天
            </span>
            <el-button type="primary" round size="small" @click="$router.push('/spots')">去使用</el-button>
          </template>
          <template v-else-if="c.status === 1">
            <span class="state">已使用</span>
            <el-button v-if="c.orderId" text size="small" @click="$router.push('/order/' + c.orderId)">
              查看订单
            </el-button>
          </template>
          <span v-else class="state">已过期</span>
        </div>
      </CouponCard>
    </div>

    <el-empty v-if="!loading && !shown.length" :description="emptyText">
      <el-button v-if="tab === '0'" type="primary" @click="$router.push('/coupons')">去领券中心</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Present } from '@element-plus/icons-vue'
import { couponApi } from '../api'
import CouponCard from '../components/CouponCard.vue'

const all = ref([])
const loading = ref(true)
const tab = ref('0')

const counts = computed(() => {
  const c = { 0: 0, 1: 0, 2: 0 }
  all.value.forEach(x => { c[x.status] = (c[x.status] || 0) + 1 })
  return c
})
const shown = computed(() => all.value.filter(x => String(x.status) === tab.value))
const emptyText = computed(() => ({
  '0': '还没有可用的券，去领券中心挑一张',
  '1': '还没有用过券',
  '2': '没有过期的券，说明你都用上了',
}[tab.value]))

function daysLeft(v) {
  if (!v) return 0
  return Math.max(0, Math.ceil((new Date(v).getTime() - Date.now()) / 86400000))
}

async function load() {
  loading.value = true
  try {
    all.value = await couponApi.my()
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 22px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.mc-bar {
  display: flex; align-items: center; justify-content: space-between;
  gap: 16px; margin-bottom: 20px; flex-wrap: wrap;
}
.get-more {
  display: inline-flex; align-items: center; gap: 5px;
  font-size: var(--fs-sm); font-weight: 600; color: var(--accent-600);
}
.get-more:hover { color: var(--accent-500); }

.mc-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  min-height: 100px;
}
.mc-act { display: flex; flex-direction: column; align-items: center; gap: 6px; }
.state { font-size: var(--fs-xs); color: var(--ink-400); font-weight: 600; }
.urgent { font-size: 11px; color: var(--accent-600); font-weight: 700; }

@media (max-width: 860px) {
  .mc-grid { grid-template-columns: minmax(0, 1fr); }
}
</style>
