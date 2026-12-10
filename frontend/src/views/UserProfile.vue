<template>
  <div class="container user-page" v-if="p">
    <!-- 作者名片：深绿横幅，信息全部压在一屏内 -->
    <section class="hero enter-anim">
      <div class="hero-grain" aria-hidden="true"></div>
      <div class="hero-inner">
        <el-avatar :size="96" :src="p.avatar" class="hero-avatar">{{ (p.nickname || 'U').charAt(0) }}</el-avatar>
        <div class="hero-text">
          <div class="hero-name-row">
            <h1>{{ p.nickname }}</h1>
            <span v-if="p.isSelf" class="self-chip">这是我</span>
          </div>
          <p class="hero-sign">{{ p.signature || '这位旅行者还没有写下签名' }}</p>
          <div class="hero-meta">
            <span><el-icon><Calendar /></el-icon>{{ joinText }} 加入</span>
            <span v-if="p.status === 0" class="banned">账号已被封禁</span>
          </div>
        </div>
        <div class="hero-actions">
          <el-button v-if="p.isSelf" plain class="ghost-btn" @click="$router.push('/profile')">
            <el-icon><Setting /></el-icon>编辑资料
          </el-button>
          <template v-else>
            <el-button :loading="fLoading" class="follow-btn"
                       :class="p.followed ? 'followed' : 'unfollowed'" @click="toggleFollow(p)">
              <el-icon><component :is="p.followed ? Check : Plus" /></el-icon>
              {{ p.followed ? '已关注' : '关注' }}
            </el-button>
            <el-button text class="hero-report" @click="openReport">
              <el-icon><Flag /></el-icon>举报
            </el-button>
          </template>
        </div>
      </div>

      <!-- 五项数据：粉丝/关注可点开列表 -->
      <div class="hero-stats">
        <div class="stat"><b>{{ p.guideCount }}</b><span>攻略</span></div>
        <div class="stat"><b>{{ p.likeCount }}</b><span>获赞</span></div>
        <div class="stat"><b>{{ p.viewCount }}</b><span>被浏览</span></div>
        <button class="stat clickable" @click="openRelations('followers')">
          <b>{{ p.followerCount }}</b><span>粉丝</span>
        </button>
        <button class="stat clickable" @click="openRelations('following')">
          <b>{{ p.followingCount }}</b><span>关注</span>
        </button>
      </div>
    </section>

    <!-- 攻略 / 收藏 -->
    <section class="body-section">
      <el-tabs v-model="tab" class="user-tabs">
        <el-tab-pane :label="`${p.isSelf ? '我的' : 'TA 的'}攻略 ${p.guides.length}`" name="guides">
          <div v-if="p.guides.length" class="guide-grid">
            <router-link v-for="g in p.guides" :key="g.id" :to="'/guide/' + g.id" class="guide-card">
              <div class="gc-cover">
                <img :src="g.coverImage || '/art/cover-default.svg'" :alt="g.title"
                     @error="$event.target.src = '/art/cover-default.svg'" />
                <span v-if="g.status === 1" class="state-chip pending">待审核</span>
                <span v-else-if="g.status === 3" class="state-chip rejected">未通过</span>
                <span v-else-if="g.status === 4" class="state-chip offline">已下架</span>
              </div>
              <div class="gc-body">
                <h3>{{ g.title }}</h3>
                <p class="gc-summary">{{ g.summary || '作者还没有写摘要' }}</p>
                <div class="gc-meta">
                  <span><el-icon><View /></el-icon>{{ g.viewCount || 0 }}</span>
                  <span><el-icon><Star /></el-icon>{{ g.likeCount || 0 }}</span>
                  <span><el-icon><ChatDotRound /></el-icon>{{ g.commentCount || 0 }}</span>
                  <em>{{ fmtDate(g.createTime) }}</em>
                </div>
              </div>
            </router-link>
          </div>
          <el-empty v-else :description="p.isSelf ? '你还没有发布攻略，去写一篇吧' : '这位作者还没有公开的攻略'">
            <el-button v-if="p.isSelf" type="primary" @click="$router.push('/guide/edit')">写攻略</el-button>
          </el-empty>
        </el-tab-pane>

        <el-tab-pane :label="`${p.isSelf ? '我的' : 'TA 的'}收藏 ${p.collects.length}`" name="collects">
          <div v-if="p.collects.length" class="guide-grid">
            <router-link v-for="g in p.collects" :key="'c' + g.id" :to="'/guide/' + g.id" class="guide-card">
              <div class="gc-cover">
                <img :src="g.coverImage || '/art/cover-default.svg'" :alt="g.title"
                     @error="$event.target.src = '/art/cover-default.svg'" />
              </div>
              <div class="gc-body">
                <h3>{{ g.title }}</h3>
                <p class="gc-summary">{{ g.summary || '' }}</p>
                <div class="gc-meta">
                  <span><el-icon><View /></el-icon>{{ g.viewCount || 0 }}</span>
                  <span><el-icon><Star /></el-icon>{{ g.likeCount || 0 }}</span>
                </div>
              </div>
            </router-link>
          </div>
          <el-empty v-else description="还没有收藏任何攻略" />
        </el-tab-pane>
      </el-tabs>
    </section>

    <!-- 粉丝 / 关注 弹窗 -->
    <el-dialog v-model="relVisible" :title="relType === 'followers' ? '粉丝' : '关注'" width="440px" class="rel-dialog">
      <div v-loading="relLoading" class="rel-list">
        <div v-for="u in relList" :key="u.id" class="rel-item">
          <el-avatar :size="44" :src="u.avatar" class="rel-avatar" @click="goUser(u.id)">
            {{ (u.nickname || 'U').charAt(0) }}
          </el-avatar>
          <div class="rel-info" @click="goUser(u.id)">
            <div class="rel-name">{{ u.nickname }}</div>
            <div class="rel-sign">{{ u.signature || u.followerCount + ' 位粉丝' }}</div>
          </div>
          <el-button v-if="!u.isSelf" size="small" :type="u.followed ? 'default' : 'primary'"
                     class="rel-btn" :class="{ followed: u.followed }" @click="toggleFollow(u)">
            {{ u.followed ? '已关注' : '关注' }}
          </el-button>
        </div>
        <el-empty v-if="!relLoading && !relList.length" :description="relType === 'followers' ? '还没有粉丝' : '还没有关注任何人'" :image-size="72" />
      </div>
      <div v-if="relTotal > relList.length" class="rel-more">
        <el-button text @click="loadRelations(true)">加载更多（{{ relList.length }}/{{ relTotal }}）</el-button>
      </div>
    </el-dialog>

    <ReportDialog
      v-model="reportVisible"
      mode="report"
      target-type="USER"
      :target-id="p.id"
      :target-title="p.nickname"
    />
  </div>

  <div v-else-if="loading" class="container" v-loading="true" style="min-height: 60vh"></div>
  <div v-else class="container">
    <el-result icon="warning" title="用户不存在" sub-title="这个主页可能已被删除，或者链接输错了">
      <template #extra>
        <el-button type="primary" @click="$router.push('/')">回首页</el-button>
      </template>
    </el-result>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Check, View, Star, ChatDotRound, Calendar, Setting, Flag } from '@element-plus/icons-vue'
import { followApi } from '../api'
import { useUserStore } from '../stores/user'
import ReportDialog from '../components/ReportDialog.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()

const p = ref(null)
const loading = ref(true)
const tab = ref('guides')
const fLoading = ref(false)
const reportVisible = ref(false)

function openReport() {
  if (!store.isLogin()) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  reportVisible.value = true
}

const joinText = computed(() => {
  if (!p.value?.createTime) return '很久前'
  return new Date(p.value.createTime).toLocaleDateString('zh-CN', { year: 'numeric', month: 'long' })
})

function fmtDate(t) {
  return t ? new Date(t).toLocaleDateString() : ''
}

async function load() {
  loading.value = true
  p.value = null
  try {
    p.value = await followApi.profile(route.params.id)
  } catch (e) {
    p.value = null
  } finally {
    loading.value = false
  }
}

/** 关注切换：列表项与主页头共用一套逻辑，传谁就更新谁 */
async function toggleFollow(target) {
  if (!store.isLogin()) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  // 先记下原状态，请求失败要能还原
  const before = target.followed
  target.followed = !before
  fLoading.value = true
  try {
    const data = await followApi.toggle(target.id)
    target.followed = data.followed
    // 粉丝数是本页主角时才动统计条
    if (p.value && target.id === p.value.id) {
      p.value.followerCount = Math.max(0, p.value.followerCount + (target.followed ? 1 : -1))
    }
    ElMessage.success(target.followed ? '已关注' : '已取消关注')
  } catch (e) {
    target.followed = before
  } finally {
    fLoading.value = false
  }
}

/* ---------------- 粉丝 / 关注弹窗 ---------------- */
const relVisible = ref(false)
const relType = ref('followers')
const relList = ref([])
const relTotal = ref(0)
const relLoading = ref(false)
const relCurrent = ref(1)

function openRelations(type) {
  relType.value = type
  relVisible.value = true
  relList.value = []
  relCurrent.value = 1
  loadRelations(false)
}

async function loadRelations(append) {
  if (!p.value) return
  relLoading.value = true
  try {
    const data = await followApi.relations(p.value.id, { type: relType.value, current: relCurrent.value, size: 20 })
    const rows = data.records || []
    relList.value = append ? [...relList.value, ...rows] : rows
    relTotal.value = data.total
    relCurrent.value += 1
  } finally {
    relLoading.value = false
  }
}

function goUser(id) {
  relVisible.value = false
  router.push('/user/' + id)
}

watch(() => route.params.id, () => { if (route.name === 'UserProfile') load() })
onMounted(load)
</script>

<style scoped>
.user-page { padding-bottom: var(--sp-12); }

/* ---------------- 头部横幅 ---------------- */
.hero {
  position: relative;
  margin-top: var(--sp-6);
  border-radius: var(--r-lg);
  overflow: hidden;
  background:
    radial-gradient(120% 140% at 88% -20%, rgba(127, 183, 155, .38), transparent 58%),
    linear-gradient(135deg, var(--brand-900) 0%, var(--brand-700) 62%, #1E6349 100%);
  color: #fff;
  box-shadow: 0 18px 40px -22px rgba(11, 79, 69, .7);
}
.hero-grain {
  position: absolute; inset: 0;
  background-image: radial-gradient(rgba(255,255,255,.10) 1px, transparent 1px);
  background-size: 22px 22px;
  opacity: .5;
  pointer-events: none;
}
.hero-inner {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--sp-5);
  padding: var(--sp-8) var(--sp-8) var(--sp-6);
}
.hero-avatar {
  flex: none;
  border: 3px solid rgba(255,255,255,.28);
  box-shadow: 0 8px 24px -8px rgba(0,0,0,.5);
  background: var(--brand-500);
  font-size: 34px;
  color: #fff;
}
.hero-text { min-width: 0; flex: 1; }
.hero-name-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.hero-text h1 {
  margin: 0;
  font-size: var(--fs-2xl);
  font-weight: 800;
  letter-spacing: -.5px;
  color: #fff;
}
.self-chip {
  font-size: var(--fs-xs);
  padding: 2px 8px;
  border-radius: var(--r-pill);
  background: rgba(255,255,255,.16);
  color: var(--brand-100);
}
.hero-sign {
  margin: 6px 0 10px;
  color: rgba(255,255,255,.78);
  font-size: var(--fs-sm);
  line-height: 1.6;
  max-width: 560px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}
.hero-meta { display: flex; align-items: center; gap: var(--sp-4); color: rgba(255,255,255,.6); font-size: var(--fs-xs); }
.hero-meta span { display: inline-flex; align-items: center; gap: 4px; }
.hero-meta .banned { color: #FFC9A8; font-weight: 600; }
.hero-actions { flex: none; }
.follow-btn { min-width: 104px; font-weight: 600; }
/* 深绿横幅上不用品牌绿按钮，改用唯一的暖色，一眼能看见 */
.follow-btn.unfollowed {
  background: var(--accent-500);
  border-color: var(--accent-500);
  color: #fff;
}
.follow-btn.unfollowed:hover { background: var(--accent-600); border-color: var(--accent-600); color: #fff; }
.follow-btn.followed { background: rgba(255,255,255,.12); border-color: rgba(255,255,255,.34); color: #fff; }
.follow-btn.followed:hover { background: rgba(255,255,255,.2); border-color: #fff; color: #fff; }
.ghost-btn { background: rgba(255,255,255,.1); border-color: rgba(255,255,255,.3); color: #fff; }
.ghost-btn:hover { background: rgba(255,255,255,.2); border-color: #fff; color: #fff; }
/* 举报是低频操作，放在关注旁边做成一条弱化的文字链，不抢视线 */
.hero-report { color: rgba(255,255,255,.62); font-size: var(--fs-xs); margin-left: 2px; }
.hero-report:hover { color: #fff; background: transparent; }

.hero-stats {
  position: relative;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  border-top: 1px solid rgba(255,255,255,.12);
  background: rgba(0,0,0,.12);
}
.stat {
  display: flex; flex-direction: column; align-items: center; gap: 2px;
  padding: var(--sp-4) 0;
  border: 0; background: none; color: inherit; font-family: inherit;
}
.stat b { font-family: var(--font-num); font-size: var(--fs-xl); font-weight: 700; line-height: 1.1; }
.stat span { font-size: var(--fs-xs); color: rgba(255,255,255,.62); }
.stat.clickable { cursor: pointer; transition: background var(--dur-fast); }
.stat.clickable:hover { background: rgba(255,255,255,.08); }

/* ---------------- 内容区 ---------------- */
.body-section { margin-top: var(--sp-6); }
.user-tabs :deep(.el-tabs__header) { margin-bottom: var(--sp-5); }
.user-tabs :deep(.el-tabs__item) { font-weight: 600; }

.guide-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(268px, 1fr));
  gap: var(--sp-4);
}
.guide-card {
  display: flex; flex-direction: column;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--r-lg);
  overflow: hidden;
  text-decoration: none;
  transition: transform var(--dur-mid) var(--ease-out), box-shadow var(--dur-mid), border-color var(--dur-mid);
}
.guide-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 16px 32px -18px rgba(11, 79, 69, .45);
  border-color: var(--brand-200);
}
.gc-cover { position: relative; aspect-ratio: 16 / 9; overflow: hidden; background: var(--brand-50); }
.gc-cover img { width: 100%; height: 100%; object-fit: cover; display: block; transition: transform .5s var(--ease-out); }
.guide-card:hover .gc-cover img { transform: scale(1.045); }
.state-chip {
  position: absolute; top: 10px; left: 10px;
  font-size: var(--fs-xs); padding: 3px 9px; border-radius: var(--r-pill);
  background: rgba(255,255,255,.94); font-weight: 600;
}
.state-chip.pending { color: var(--warning); }
.state-chip.rejected { color: var(--danger); }
.state-chip.offline { color: var(--ink-400); }
.gc-body { padding: var(--sp-4); display: flex; flex-direction: column; gap: 6px; }
.gc-body h3 {
  margin: 0; font-size: var(--fs-md); font-weight: 700; color: var(--ink-900);
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.gc-summary {
  margin: 0; font-size: var(--fs-sm); color: var(--ink-500); line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.gc-meta { display: flex; align-items: center; gap: var(--sp-4); color: var(--ink-400); font-size: var(--fs-xs); margin-top: 2px; }
.gc-meta span { display: inline-flex; align-items: center; gap: 3px; }
.gc-meta em { margin-left: auto; font-style: normal; }

/* ---------------- 粉丝弹窗 ---------------- */
.rel-list { min-height: 80px; max-height: 52vh; overflow-y: auto; }
.rel-item { display: flex; align-items: center; gap: var(--sp-3); padding: 10px 2px; border-bottom: 1px solid var(--line-soft); }
.rel-item:last-child { border-bottom: 0; }
.rel-avatar { cursor: pointer; flex: none; background: var(--brand-100); color: var(--brand-700); font-weight: 600; }
.rel-info { flex: 1; min-width: 0; cursor: pointer; }
.rel-name { font-weight: 600; color: var(--ink-900); font-size: var(--fs-base); }
.rel-sign { font-size: var(--fs-xs); color: var(--ink-400); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.rel-btn.followed { color: var(--ink-400); }
.rel-more { text-align: center; padding-top: var(--sp-2); }

@media (max-width: 760px) {
  .hero-inner { flex-wrap: wrap; padding: var(--sp-6) var(--sp-5); gap: var(--sp-4); }
  .hero-avatar { width: 72px !important; height: 72px !important; font-size: 26px; }
  .hero-text h1 { font-size: var(--fs-xl); }
  .hero-actions { width: 100%; }
  .hero-actions .el-button { width: 100%; }
  .stat b { font-size: var(--fs-lg); }
  .guide-grid { grid-template-columns: 1fr; }
}
</style>
