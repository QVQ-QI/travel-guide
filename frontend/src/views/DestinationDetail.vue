<template>
  <div class="dest-page">
    <!-- 目的地不存在：给明确出口，不留白屏 -->
    <div class="container" v-if="error">
      <el-result icon="warning" title="目的地不存在或已下线" sub-title="它可能被管理员下线了，去看看别的地方吧">
        <template #extra>
          <el-button type="primary" @click="$router.push('/spots')">浏览全部景点</el-button>
          <el-button @click="$router.push('/')">返回首页</el-button>
        </template>
      </el-result>
    </div>

    <template v-else-if="dest">
      <!-- 通栏头图：目的地封面 + 标题 + 三项核心数据 -->
      <section class="dest-hero">
        <img class="hero-bg" :src="cover" :alt="dest.name + '风景'" @error="onCoverError" />
        <div class="hero-shade"></div>

        <div class="hero-inner">
          <el-breadcrumb separator="/" class="crumb">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item :to="{ path: '/spots' }">目的地</el-breadcrumb-item>
            <el-breadcrumb-item>{{ dest.name }}</el-breadcrumb-item>
          </el-breadcrumb>

          <h1 class="hero-title">{{ dest.name }}</h1>
          <div class="hero-meta">
            <span><el-icon><Location /></el-icon>{{ dest.province }} · {{ dest.city }}</span>
            <span class="heat">热度 {{ dest.hotLevel }}</span>
          </div>
          <p class="hero-desc">{{ dest.description || '这里有值得停留的风景，等你亲自来看。' }}</p>

          <div class="hero-stats">
            <div class="stat">
              <b>{{ dest.spotCount }}</b>
              <span>个景点</span>
            </div>
            <div class="stat">
              <b>{{ dest.guideCount }}</b>
              <span>篇攻略</span>
            </div>
            <div class="stat">
              <b>{{ dest.minPrice != null ? '¥' + dest.minPrice : '免费' }}</b>
              <span>{{ dest.minPrice != null ? '门票起价' : '无需门票' }}</span>
            </div>
          </div>
        </div>
      </section>

      <div class="container">
        <!-- 景点 -->
        <section class="block">
          <div class="section-head">
            <h2>这里的景点 <span class="section-note">共 {{ dest.spotCount }} 处，可直接订票</span></h2>
            <router-link :to="{ path: '/spots', query: { destinationId: dest.id } }" class="section-link">
              在筛选中查看 <el-icon><ArrowRight /></el-icon>
            </router-link>
          </div>

          <div class="grid spot-grid" v-if="dest.spots.length">
            <article class="spot-card" v-for="s in dest.spots" :key="s.id" @click="$router.push('/spot/' + s.id)">
              <img class="spot-cover" :src="s.coverImage || fallbackArt" :alt="s.name" @error="onSpotImgError" />
              <div class="spot-body">
                <h3 class="spot-name">{{ s.name }}</h3>
                <div class="spot-address"><el-icon><Location /></el-icon>{{ s.address || dest.city }}</div>
                <div class="spot-desc">{{ s.description }}</div>
                <div class="spot-footer">
                  <span class="price" :class="{ free: !(s.lowPrice != null && Number(s.lowPrice) > 0) }">
                    <template v-if="s.lowPrice != null && Number(s.lowPrice) > 0">¥{{ s.lowPrice }} <i>起</i></template>
                    <template v-else>免费</template>
                  </span>
                  <span class="spot-rate">
                    <template v-if="s.reviewCount">
                      <el-rate :model-value="Number(s.rating) || 0" disabled allow-half size="small" />
                      <em>{{ s.rating }}</em>
                    </template>
                    <em v-else class="none">暂无评价</em>
                  </span>
                </div>
              </div>
            </article>
          </div>
          <el-empty v-else description="这个目的地还没有收录景点" />
        </section>

        <!-- 攻略 -->
        <section class="block">
          <div class="section-head">
            <h2>旅人写的攻略 <span class="section-note">来自真实旅程</span></h2>
            <router-link :to="{ path: '/guides', query: { destinationId: dest.id } }" class="section-link">
              查看全部 <el-icon><ArrowRight /></el-icon>
            </router-link>
          </div>

          <div class="grid guide-grid" v-if="dest.guides.length">
            <article class="guide-card" v-for="g in dest.guides" :key="g.id" @click="$router.push('/guide/' + g.id)">
              <img class="guide-cover" :src="g.coverImage || defaultCover" :alt="g.title"
                   @error="$event.target.src = defaultCover" />
              <div class="guide-body">
                <div class="guide-title">
                  <span v-if="g.isTop" class="badge top">置顶</span>
                  <span v-if="g.isEssence" class="badge essence">精选</span>
                  {{ g.title }}
                </div>
                <div class="guide-summary">{{ g.summary }}</div>
                <div class="guide-meta">
                  <span class="meta-item"><el-icon><User /></el-icon>{{ g.authorName }}</span>
                  <span class="meta-item"><el-icon><View /></el-icon>{{ g.viewCount }}
                    <el-icon><Star /></el-icon>{{ g.likeCount }}</span>
                </div>
              </div>
            </article>
          </div>
          <el-empty v-else description="还没有关于这里的攻略，你可以写下第一篇">
            <el-button type="primary" @click="$router.push('/guide/edit/0')">写攻略</el-button>
          </el-empty>
        </section>

        <!-- 其他目的地 -->
        <section class="block" v-if="others.length">
          <div class="section-head">
            <h2>继续探索 <span class="section-note">换个地方看看</span></h2>
          </div>
          <div class="other-row">
            <div class="other-card" v-for="d in others" :key="d.id" @click="goOther(d.id)">
              <img :src="d.coverImage || fallbackArt" :alt="d.name" @error="onCoverError" />
              <div class="other-info">
                <b>{{ d.name }}</b>
                <span>{{ d.province }} · {{ d.city }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </template>

    <div class="container" v-else>
      <el-skeleton :rows="8" animated />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { resourceApi } from '../api'

const route = useRoute()
const router = useRouter()

const dest = ref(null)
const others = ref([])
const error = ref(false)
const fallbackArt = '/art/dest-mountain.svg'
const defaultCover = '/art/cover-default.svg'

// 封面缺失时按目的地 id 轮换内置矢量插画，保证头图不会开天窗
const artPool = [
  '/art/dest-mountain.svg',
  '/art/dest-lake.svg',
  '/art/dest-town.svg',
  '/art/dest-coast.svg',
  '/art/dest-forest.svg',
]
const cover = computed(() => {
  if (!dest.value) return fallbackArt
  return dest.value.coverImage || artPool[dest.value.id % artPool.length]
})

function onCoverError(e) {
  if (e.target.dataset.fallback) return
  e.target.dataset.fallback = '1'
  e.target.src = fallbackArt
}
function onSpotImgError(e) {
  e.target.src = '/art/cover-default.svg'
}
function goOther(id) {
  router.push('/destination/' + id)
}

async function load(id) {
  error.value = false
  dest.value = null
  try {
    dest.value = await resourceApi.destinationDetail(id)
  } catch {
    error.value = true
    return
  }
  // 其他目的地：只在首屏取一次，切目的地时不重复请求
  if (!others.value.length) {
    const all = await resourceApi.destinations()
    others.value = all.filter(d => d.id !== Number(id)).slice(0, 4)
  }
}

onMounted(() => load(route.params.id))
watch(() => route.params.id, id => { if (id) load(id) })
</script>

<style scoped>
.dest-page { padding-bottom: 8px; }

/* ============ 头图 ============ */
.dest-hero {
  position: relative;
  width: min(92%, 1240px);
  margin: 28px auto 0;
  min-height: 340px;
  border-radius: var(--r-xl);
  overflow: hidden;
  display: flex;
  align-items: flex-end;
  box-shadow: var(--sh-hero);
  background: var(--brand-900);
}
.hero-bg {
  position: absolute;
  inset: 0;
  width: 100%; height: 100%;
  object-fit: cover;
}
.hero-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(10, 34, 26, 0.92) 0%, rgba(10, 34, 26, 0.55) 42%, rgba(10, 34, 26, 0.12) 100%);
}
.hero-inner {
  position: relative;
  z-index: 2;
  padding: 32px 44px 38px;
  color: #fff;
  width: 100%;
}
.crumb { margin-bottom: 18px; }
.crumb :deep(.el-breadcrumb__inner),
.crumb :deep(.el-breadcrumb__separator) { color: rgba(255, 255, 255, 0.7); }
.crumb :deep(.el-breadcrumb__inner.is-link:hover) { color: #fff; }

.hero-title {
  color: #fff;
  font-size: 44px;
  line-height: 1.1;
  margin-bottom: 12px;
}
.hero-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: var(--fs-sm);
  color: rgba(255, 255, 255, 0.86);
  margin-bottom: 14px;
}
.hero-meta span { display: inline-flex; align-items: center; gap: 5px; }
.hero-meta .heat {
  background: rgba(18, 183, 156, 0.9);
  padding: 2px 10px;
  border-radius: var(--r-pill);
  font-weight: 600;
}
.hero-desc {
  max-width: 720px;
  font-size: var(--fs-base);
  line-height: 1.9;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 22px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.hero-stats {
  display: flex;
  gap: 40px;
  padding-top: 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.18);
}
.stat b {
  display: block;
  font-family: var(--font-num);
  font-size: 26px;
  color: var(--accent-400);
  line-height: 1.2;
}
.stat span { font-size: var(--fs-xs); color: rgba(255, 255, 255, 0.7); }

/* ============ 内容区 ============ */
.container { margin-top: 48px; }
.block { margin-bottom: 56px; }
.block:last-child { margin-bottom: 24px; }
.section-note {
  font-size: var(--fs-sm);
  font-weight: 400;
  color: var(--ink-400);
  margin-left: 10px;
}
.section-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-sm);
  font-weight: 600;
  color: var(--brand-600);
}
.section-link:hover { color: var(--accent-500); }

/* 景点卡片：比列表页多一行简介，高度保持一致 */
.spot-card { display: flex; flex-direction: column; }
.spot-cover { height: 168px; }
.spot-desc {
  font-size: var(--fs-xs);
  color: var(--ink-400);
  line-height: 1.7;
  margin-top: 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.spot-body { flex: 1; }
.price i { font-style: normal; font-size: var(--fs-xs); color: var(--ink-400); font-weight: 400; }
.price.free { font-family: var(--font-sans); font-size: var(--fs-sm); font-weight: 600; color: var(--brand-600); }
.spot-rate { display: inline-flex; align-items: center; gap: 5px; }
.spot-rate :deep(.el-rate__icon) { font-size: 14px; margin-right: 1px; }
.spot-rate em {
  font-style: normal; font-size: var(--fs-xs); font-weight: 700;
  color: var(--accent-600); font-family: var(--font-num);
}
.spot-rate em.none { font-weight: 400; color: var(--ink-400); font-family: var(--font-sans); }

/* 其他目的地 */
.other-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}
.other-card {
  position: relative;
  height: 130px;
  border-radius: var(--r-lg);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--sh-1);
  transition: transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease);
}
.other-card:hover { transform: translateY(-4px); box-shadow: var(--sh-3); }
.other-card img { width: 100%; height: 100%; object-fit: cover; }
.other-info {
  position: absolute;
  inset: auto 0 0 0;
  padding: 26px 16px 12px;
  background: linear-gradient(to top, rgba(11, 79, 69, 0.85), transparent);
  color: #fff;
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.other-info b { font-size: var(--fs-md); }
.other-info span { font-size: var(--fs-xs); color: rgba(255, 255, 255, 0.75); }

/* ============ 响应式 ============ */
@media (max-width: 768px) {
  .dest-hero { min-height: 300px; margin-top: 16px; }
  .hero-inner { padding: 24px 22px 26px; }
  .hero-title { font-size: 32px; }
  .hero-desc { -webkit-line-clamp: 3; }
  .hero-stats { gap: 26px; }
  .stat b { font-size: 22px; }
  .container { margin-top: 32px; }
  .block { margin-bottom: 40px; }
}

/* 手机上两列会把「简介 + 地址 + 价格」挤成碎行，聚合页改成单列大卡更耐看 */
@media (max-width: 640px) {
  .spot-grid, .guide-grid { grid-template-columns: 1fr; }
  .spot-cover { height: 190px; }
  .section-note { display: none; }
}
</style>
