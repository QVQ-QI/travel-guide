<template>
  <div class="adm-shell">
    <!-- ============ 侧边栏 ============ -->
    <aside class="adm-side">
      <router-link to="/admin/dashboard" class="adm-brand">
        <div class="mark">漫</div>
        <div>
          <b>漫游·攻略</b>
          <span>ADMIN</span>
        </div>
      </router-link>

      <nav class="adm-nav">
        <template v-for="g in menus" :key="g.group">
          <div class="adm-nav-group">{{ g.group }}</div>
          <router-link
            v-for="m in g.items"
            :key="m.path"
            :to="m.path"
            class="adm-nav-item"
            active-class="on"
          >
            <el-icon><component :is="m.icon" /></el-icon>
            <span>{{ m.label }}</span>
            <em v-if="badgeOf(m) > 0" class="badge">{{ badgeOf(m) }}</em>
          </router-link>
        </template>
      </nav>

      <div class="adm-side-foot">
        <el-avatar :size="28" :src="store.user?.avatar">
          {{ (store.user?.nickname || 'A').charAt(0) }}
        </el-avatar>
        <div style="min-width:0">
          <div style="color:#E9F3EE;font-weight:600">{{ store.user?.nickname || store.user?.username }}</div>
          <div style="font-size:11px">超级管理员</div>
        </div>
      </div>
    </aside>

    <!-- ============ 主区 ============ -->
    <div class="adm-main">
      <header class="adm-top">
        <div class="adm-crumb">
          <span class="full">后台管理</span>
          <span class="sep">/</span>
          <b>{{ pageTitle }}</b>
        </div>
        <div class="adm-top-actions">
          <el-button text @click="refresh">
            <el-icon><Refresh /></el-icon>
          </el-button>
          <el-button plain size="small" @click="$router.push('/')">
            <el-icon><Monitor /></el-icon>查看前台
          </el-button>
        </div>
      </header>

      <div class="adm-body">
        <router-view v-slot="{ Component }">
          <transition name="adm-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, provide, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../../stores/user'
import { guideApi, refundApi, reportApi } from '../../api'
import './admin.css'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const menus = [
  { group: '总览', items: [
    { path: '/admin/dashboard', label: '数据看板', icon: 'Odometer' }
  ] },
  { group: '内容', items: [
    { path: '/admin/guides', label: '攻略审核', icon: 'Reading', badge: 'guide' },
    { path: '/admin/comments', label: '评论管理', icon: 'ChatDotRound' },
    { path: '/admin/reviews', label: '评价管理', icon: 'ChatLineSquare' },
    { path: '/admin/categories', label: '分类管理', icon: 'Grid' },
    { path: '/admin/tags', label: '标签管理', icon: 'CollectionTag' },
    { path: '/admin/reports', label: '举报处理', icon: 'Flag', badge: 'report' }
  ] },
  { group: '交易', items: [
    { path: '/admin/orders', label: '订单管理', icon: 'Tickets' },
    { path: '/admin/refunds', label: '退款审核', icon: 'RefreshLeft', badge: 'refund' },
    { path: '/admin/coupons', label: '优惠券', icon: 'Discount' },
    { path: '/admin/users', label: '用户管理', icon: 'User' }
  ] },
  { group: '资源', items: [
    { path: '/admin/spots', label: '景点管理', icon: 'Location' },
    { path: '/admin/products', label: '票种库存', icon: 'PriceTag' },
    { path: '/admin/destinations', label: '目的地', icon: 'MapLocation' }
  ] }
]

const pageTitle = computed(() => route.meta.title || '控制台')

// 待审数量：存在侧栏徽标里，各子页审核完通过 provide 的 reload 回调刷新
const pending = ref(0)        // 攻略待审
const pendingRefund = ref(0)  // 退款待审
const pendingReport = ref(0)  // 举报/申诉待处理
const badgeOf = m => (m.badge === 'guide' ? pending.value
  : m.badge === 'refund' ? pendingRefund.value
    : m.badge === 'report' ? pendingReport.value : 0)

async function loadPending() {
  try {
    const data = await guideApi.adminList({ status: 1, current: 1, size: 1 })
    pending.value = data.total || 0
  } catch (e) { /* 徽标失败不影响主流程 */ }
  try {
    const data = await refundApi.pending()
    pendingRefund.value = data.count || 0
  } catch (e) { /* 同上 */ }
  try {
    const data = await reportApi.pending()
    pendingReport.value = data.count || 0
  } catch (e) { /* 同上 */ }
}
provide('adminReloadPending', loadPending)
provide('adminPending', pending)

// 顶栏刷新按钮：子页监听这个 key 重新拉数据
const refreshKey = ref(0)
provide('adminRefreshKey', refreshKey)
function refresh() {
  refreshKey.value++
  loadPending()
  // 同一路由内不重建组件，用 query 微调触发不了；这里直接广播自定义事件
  window.dispatchEvent(new CustomEvent('admin:refresh'))
}

onMounted(() => {
  if (!store.isAdmin()) return router.push('/')
  loadPending()
})
</script>
