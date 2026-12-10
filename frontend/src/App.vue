<template>
  <el-config-provider :locale="zhCn">
    <!-- 登录/注册页与后台管理：沉浸式，不套用前台骨架 -->
    <router-view v-if="chromeless" />

    <!-- 前台骨架：左侧固定侧边栏 + 右侧主列（工具条 + 内容 + 页脚） -->
    <div v-else class="app-shell">
      <!-- ============ 侧边栏：品牌 + 导航 + 账户 ============ -->
      <aside class="sidebar" :class="{ open: drawerOpen }" aria-label="主导航">
        <router-link to="/" class="side-logo" aria-label="返回首页" @click="drawerOpen = false">
          <span class="side-logo-mark" aria-hidden="true"></span>
          漫游<span class="dot">·</span>攻略
        </router-link>

        <nav class="side-nav">
          <!-- 发现：无需登录即可浏览 -->
          <div class="side-group-label">发现</div>
          <router-link to="/" :class="{ active: $route.path === '/' }" @click="drawerOpen = false">
            <el-icon><House /></el-icon><span>首页</span>
          </router-link>
          <router-link to="/guides" :class="{ active: $route.path.startsWith('/guide') }" @click="drawerOpen = false">
            <el-icon><Reading /></el-icon><span>攻略</span>
          </router-link>
          <router-link to="/spots" :class="{ active: $route.path.startsWith('/spot') }" @click="drawerOpen = false">
            <el-icon><Location /></el-icon><span>景点</span>
          </router-link>
          <router-link to="/destinations" :class="{ active: $route.path.startsWith('/destination') }" @click="drawerOpen = false">
            <el-icon><MapLocation /></el-icon><span>目的地</span>
          </router-link>
          <router-link to="/tags" :class="{ active: $route.path.startsWith('/tag') }" @click="drawerOpen = false">
            <el-icon><CollectionTag /></el-icon><span>标签</span>
          </router-link>
          <router-link to="/search" :class="{ active: $route.path === '/search' }" @click="drawerOpen = false">
            <el-icon><Search /></el-icon><span>搜索</span>
          </router-link>
          <router-link to="/coupons" :class="{ active: $route.path === '/coupons' }" @click="drawerOpen = false">
            <el-icon><Discount /></el-icon><span>领券中心</span>
          </router-link>

          <!-- 我的：登录后可见，与浏览导航拉开层级 -->
          <template v-if="store.isLogin()">
            <div class="side-divider" aria-hidden="true"></div>
            <div class="side-group-label">我的</div>
            <router-link to="/cart" :class="{ active: $route.path === '/cart' }" @click="drawerOpen = false">
              <el-icon><ShoppingCart /></el-icon><span>购物车</span>
            </router-link>
            <router-link to="/orders" :class="{ active: $route.path.startsWith('/order') }" @click="drawerOpen = false">
              <el-icon><Tickets /></el-icon><span>我的订单</span>
            </router-link>
            <router-link to="/my-guides" :class="{ active: $route.path === '/my-guides' }" @click="drawerOpen = false">
              <el-icon><Document /></el-icon><span>我的攻略</span>
            </router-link>
            <router-link to="/my-collects" :class="{ active: $route.path === '/my-collects' }" @click="drawerOpen = false">
              <el-icon><Star /></el-icon><span>我的收藏</span>
            </router-link>
            <router-link to="/my-coupons" :class="{ active: $route.path === '/my-coupons' }" @click="drawerOpen = false">
              <el-icon><Wallet /></el-icon><span>我的优惠券</span>
            </router-link>
            <router-link to="/history" :class="{ active: $route.path === '/history' }" @click="drawerOpen = false">
              <el-icon><Clock /></el-icon><span>浏览足迹</span>
            </router-link>
            <router-link to="/notifications" :class="{ active: $route.path === '/notifications' }" @click="drawerOpen = false">
              <el-icon><Bell /></el-icon><span>消息中心</span>
              <span v-if="unread > 0" class="side-badge">{{ unread > 99 ? '99+' : unread }}</span>
            </router-link>
          </template>

          <template v-if="store.isAdmin()">
            <div class="side-divider" aria-hidden="true"></div>
            <div class="side-group-label">管理</div>
            <router-link to="/admin" :class="{ active: $route.path.startsWith('/admin') }" @click="drawerOpen = false">
              <el-icon><Setting /></el-icon><span>后台管理</span>
            </router-link>
          </template>
        </nav>

        <!-- 侧边栏底部：账户区 -->
        <div class="side-account">
          <el-dropdown v-if="store.isLogin()" @command="onCommand" trigger="click">
            <button class="account-trigger" aria-label="账户菜单">
              <el-avatar :size="38" :src="store.user?.avatar">{{ (store.user?.nickname || 'U').charAt(0) }}</el-avatar>
              <span class="account-meta">
                <span class="account-name">{{ store.user?.nickname || store.user?.username }}</span>
                <span class="account-sub">个人中心</span>
              </span>
              <el-icon class="account-caret"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile"><el-icon><User /></el-icon>个人中心</el-dropdown-item>
                <el-dropdown-item command="my-guides"><el-icon><Document /></el-icon>我的攻略</el-dropdown-item>
                <el-dropdown-item command="my-collects"><el-icon><Star /></el-icon>我的收藏</el-dropdown-item>
                <el-dropdown-item command="my-likes"><el-icon><StarFilled /></el-icon>我赞过的</el-dropdown-item>
                <el-dropdown-item command="history"><el-icon><Clock /></el-icon>浏览足迹</el-dropdown-item>
                <el-dropdown-item command="my-coupons"><el-icon><Discount /></el-icon>我的优惠券</el-dropdown-item>
                <el-dropdown-item command="my-reviews"><el-icon><ChatDotRound /></el-icon>我的评价</el-dropdown-item>
                <el-dropdown-item command="notifications">
                  <el-icon><Bell /></el-icon>消息中心
                  <span v-if="unread > 0" class="menu-badge">{{ unread > 99 ? '99+' : unread }}</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout"><el-icon><SwitchButton /></el-icon>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <div v-else class="account-guest">
            <el-button class="guest-login" text @click="$router.push('/login')">登录</el-button>
            <el-button type="primary" @click="$router.push('/register')">注册</el-button>
          </div>
        </div>
      </aside>

      <!-- 移动端抽屉遮罩 -->
      <transition name="fade">
        <div v-if="drawerOpen" class="side-mask" @click="drawerOpen = false" aria-hidden="true"></div>
      </transition>

      <!-- ============ 主列 ============ -->
      <div class="main-col">
        <header class="topbar">
          <button class="hamburger" aria-label="打开导航" @click="drawerOpen = true">
            <el-icon><Menu /></el-icon>
          </button>
          <span class="topbar-title">{{ route.meta.title || '漫游·攻略' }}</span>

          <div class="topbar-right">
            <!-- 搜索：搜索页自身有大搜索框，不重复展示 -->
            <div class="nav-search" v-if="route.path !== '/search'">
              <el-input
                v-model="navKw"
                class="nav-search-input"
                placeholder="搜索景点 / 攻略"
                clearable
                @keyup.enter="goSearch"
              >
                <template #prefix><el-icon><Search /></el-icon></template>
              </el-input>
              <button class="nav-search-icon" aria-label="搜索" @click="$router.push('/search')">
                <el-icon><Search /></el-icon>
              </button>
            </div>

            <router-link v-if="store.isLogin()" to="/notifications" class="bell" :class="{ ringing: unread > 0 }" aria-label="消息中心">
              <el-badge :value="unread" :hidden="unread === 0" :max="99" class="bell-badge">
                <el-icon><Bell /></el-icon>
              </el-badge>
            </router-link>
          </div>
        </header>

        <main class="content">
          <router-view />
        </main>

        <footer class="footer">
          漫游·攻略 —— 旅游攻略分享平台 · 基于 Spring Boot + Vue 的毕业设计 · 2026
        </footer>
      </div>
    </div>
  </el-config-provider>
</template>

<script setup>
import { computed, ref, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import { useUserStore } from './stores/user'
import { notifyApi } from './api'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

/* ---------------- 未读消息红点 ----------------
   切换页面时拉一次（做完操作回来就能看到新数字），
   另加 60 秒轮询兜底，避免一直停在同页错过新消息。 */
const unread = ref(0)
let unreadTimer = null

async function fetchUnread() {
  if (!store.isLogin()) { unread.value = 0; return }
  try {
    const data = await notifyApi.unread()
    unread.value = data.count || 0
  } catch (e) { /* 静默：红点拿不到不该打断页面 */ }
}

const navKw = ref('')
function goSearch() {
  const q = navKw.value.trim()
  router.push(q ? { path: '/search', query: { keyword: q } } : '/search')
}

// 登录、注册页使用沉浸式全屏布局，隐藏导航与页脚
const isAuthPage = computed(() => ['/login', '/register'].includes(route.path))
// 后台是独立的控制台骨架：自带侧边栏与顶栏，前台骨架要让位
const isAdminPage = computed(() => route.path.startsWith('/admin'))
const chromeless = computed(() => isAuthPage.value || isAdminPage.value)

// 移动端抽屉：路由跳转后自动收起
const drawerOpen = ref(false)
watch(() => route.fullPath, () => { drawerOpen.value = false })

function onCommand(cmd) {
  if (cmd === 'logout') {
    store.logout()
    router.push('/')
  } else {
    router.push('/' + cmd)
  }
}

watch(() => route.fullPath, fetchUnread)
watch(() => store.token, fetchUnread)
onMounted(() => {
  fetchUnread()
  unreadTimer = setInterval(fetchUnread, 60000)
})
onUnmounted(() => { if (unreadTimer) clearInterval(unreadTimer) })
</script>

<style scoped>
/* 顶栏右侧工具组 */
.topbar-right { display: flex; align-items: center; gap: 14px; margin-left: auto; }

/* 消息铃铛：未读时轻微摇摆一次，吸引但不打扰 */
.bell {
  display: inline-flex; align-items: center; justify-content: center;
  width: 38px; height: 38px;
  border-radius: 50%;
  color: var(--ink-500);
  font-size: 18px;
  transition: background var(--dur-fast), color var(--dur-fast);
}
.bell:hover { background: var(--brand-50); color: var(--brand-700); }
.bell.ringing .el-icon { animation: bell-swing 2.4s ease-in-out 2; transform-origin: 50% 8%; }
@keyframes bell-swing {
  0%, 60%, 100% { transform: rotate(0); }
  10%, 30%, 50% { transform: rotate(11deg); }
  20%, 40% { transform: rotate(-11deg); }
}
.bell-badge :deep(.el-badge__content) { border: 0; font-weight: 700; }
.menu-badge {
  margin-left: 8px; padding: 0 6px;
  font-size: 11px; line-height: 16px; border-radius: var(--r-pill);
  background: var(--accent-500); color: #fff; font-weight: 700;
}

/* 顶栏搜索 */
.nav-search { display: flex; align-items: center; }
.nav-search-input { width: 200px; }
.nav-search-input :deep(.el-input__wrapper) {
  border-radius: var(--r-pill);
  background: var(--surface-2);
  box-shadow: 0 0 0 1px transparent inset;
  transition: box-shadow var(--dur-fast), background var(--dur-fast);
}
.nav-search-input :deep(.el-input__wrapper:hover) { background: var(--brand-50); }
.nav-search-input :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--brand-300) inset;
}
.nav-search-icon {
  display: none;
  width: 38px; height: 38px;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 50%;
  background: var(--surface-2);
  color: var(--ink-500);
  font-size: 17px;
  cursor: pointer;
  transition: all var(--dur-fast);
}
.nav-search-icon:hover { background: var(--brand-50); color: var(--brand-700); }

/* 抽屉淡入淡出 */
.fade-enter-active, .fade-leave-active { transition: opacity var(--dur); }
.fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 1100px) {
  .nav-search-input { display: none; }
  .nav-search-icon { display: inline-flex; }
}
</style>
