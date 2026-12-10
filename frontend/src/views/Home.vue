<template>
  <div class="home">
    <!-- ============ Hero 主视觉：全站唯一的大胆视觉焦点 ============ -->
    <section class="hero">
      <div class="hero-copy enter-anim">
        <span class="hero-kicker">真实游客的经验 · 说走就走的底气</span>
        <h1>把想去的地方，<br />变成走过的风景。</h1>
        <p>从路线规划到避坑指南，这里每一篇攻略都来自真实旅程。<br class="desktop-only" />找到值得去的地方，也分享你眼中的世界。</p>

        <div class="search-bar">
          <el-input
            v-model="keyword"
            size="large"
            clearable
            placeholder="搜索景点、攻略或目的地，例如「西湖」"
            @keyup.enter="search"
          >
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" size="large" @click="search">搜索</el-button>
        </div>

        <div class="hero-facts">
          <span><b>{{ guides.length || '—' }}</b> 篇精选攻略</span>
          <span class="fact-sep"></span>
          <span><b>{{ destinations.length || '—' }}</b> 个热门目的地</span>
        </div>
      </div>

      <!-- 整幅背景图铺满 Hero，左侧渐变只压暗不染色，避免两块拼接的硬边 -->
      <img class="hero-bg" :src="heroArt" alt="" @error="onHeroError" aria-hidden="true" />
      <div class="hero-overlay" aria-hidden="true"></div>
    </section>

    <div class="home-body">
      <!-- ============ 热门目的地 ============ -->
      <section class="section-block">
        <div class="section-head enter-anim">
          <h2>热门目的地 <span class="section-note">下一站，去看看</span></h2>
          <router-link to="/spots" class="section-link">全部景点 <el-icon><ArrowRight /></el-icon></router-link>
        </div>
        <div class="dest-grid">
          <div
            v-for="(d, i) in destinations"
            :key="d.id"
            class="dest-card enter-anim"
            :class="'d' + (i % 4 + 1)"
            @click="$router.push('/destination/' + d.id)"
          >
            <img class="dest-cover" :src="destImage(d, i)" :alt="d.name + '风景'" />
            <div class="dest-shade"></div>
            <div class="dest-info">
              <div class="dest-name">{{ d.name }}</div>
              <div class="dest-sub">
                <span>{{ d.province }} · {{ d.city }}</span>
                <span class="dest-heat">热度 {{ d.hotLevel }}</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      <!-- ============ 精选攻略 ============ -->
      <section class="section-block">
        <div class="section-head enter-anim">
          <h2>精选攻略 <span class="section-note">来自真实旅程</span></h2>
          <router-link to="/guides" class="section-link">查看全部 <el-icon><ArrowRight /></el-icon></router-link>
        </div>

        <div class="grid guide-grid" v-if="guides.length">
          <article class="guide-card" v-for="g in guides" :key="g.id" @click="$router.push('/guide/' + g.id)">
            <img class="guide-cover" :src="g.coverImage || defaultCover" @error="$event.target.src = defaultCover" :alt="g.title" />
            <div class="guide-body">
              <div class="guide-title">
                <span v-if="g.isTop" class="badge top">置顶</span>
                <span v-if="g.isEssence" class="badge essence">精选</span>
                {{ g.title }}
              </div>
              <div class="guide-summary">{{ g.summary }}</div>
              <div class="guide-meta">
                <span class="meta-item author-link" @click.stop="$router.push('/user/' + g.authorId)"><el-icon><User /></el-icon>{{ g.authorName }}</span>
                <span class="meta-item"><el-icon><View /></el-icon>{{ g.viewCount }} <el-icon><Star /></el-icon>{{ g.likeCount }}</span>
              </div>
            </div>
          </article>
        </div>
        <el-empty v-else description="还没有攻略，快来发布第一篇吧" />
      </section>

      <!-- ============ 三步引导 ============ -->
      <section class="how-it-works enter-anim">
        <div class="how-head">
          <span class="how-kicker">HOW IT WORKS</span>
          <h2>从心动到出发，只需要三步</h2>
        </div>
        <div class="how-steps">
          <div class="how-step">
            <div class="step-icon"><el-icon><Reading /></el-icon></div>
            <div class="step-no">01 <span>发现</span></div>
            <h3>读攻略，找灵感</h3>
            <p>按目的地与分类浏览真实游客写下的路线与经验。</p>
          </div>
          <div class="how-step">
            <div class="step-icon"><el-icon><Star /></el-icon></div>
            <div class="step-no">02 <span>收藏</span></div>
            <h3>收藏心仪攻略</h3>
            <p>点赞、评论、收藏，把有用的内容留在自己的清单里。</p>
          </div>
          <div class="how-step">
            <div class="step-icon"><el-icon><Tickets /></el-icon></div>
            <div class="step-no">03 <span>出发</span></div>
            <h3>订票，去旅行</h3>
            <p>挑选景点门票，加入购物车一键下单，轻松开启旅程。</p>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { guideApi, resourceApi } from '../api'

const router = useRouter()
const keyword = ref('')
const guides = ref([])
const destinations = ref([])

// 本地风景插画，按序轮换，避免外链依赖
const destArt = [
  '/art/dest-mountain.svg',
  '/art/dest-lake.svg',
  '/art/dest-town.svg',
  '/art/dest-coast.svg',
  '/art/dest-forest.svg',
]
// 目的地优先用后台上传的封面，缺失时回落到内置矢量插画
const destImage = (d, i) => d.coverImage || destArt[i % destArt.length]
const defaultCover = '/art/cover-default.svg'
// 用 JS 绑定路径，避免 vite 把静态 src 内联成 data URI 导致 SVG 内部渐变引用失效
const heroArt = '/uploads/hero-mountain.jpg'
const heroFallback = '/art/hero-mountains.svg'
function onHeroError(e) {
  if (e.target.dataset.fallback) return
  e.target.dataset.fallback = '1'
  e.target.src = heroFallback
}

async function load() {
  destinations.value = await resourceApi.destinations()
  const data = await guideApi.list({ current: 1, size: 8 })
  guides.value = data.records
}
function search() {
  const q = keyword.value.trim()
  router.push(q ? { path: '/search', query: { keyword: q } } : '/search')
}
onMounted(load)
</script>

<style scoped>
/* ============ Hero ============ */
.hero {
  position: relative;
  overflow: hidden;
  border-radius: var(--r-xl);
  background: linear-gradient(118deg, #16B299 0%, #0F7A68 46%, #0B4F45 100%);
  min-height: 430px;
  display: flex;
  align-items: center;
  box-shadow: var(--sh-hero);
  color: #fff;
}
/* 极淡的顶部暗角，增加层次但不给照片染色 */
.hero::before {
  content: "";
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(to bottom, rgba(6, 40, 35, 0.18), transparent 30%, transparent 78%, rgba(6, 40, 35, 0.28));
  pointer-events: none;
}
.hero-copy {
  position: relative;
  z-index: 2;
  padding: 56px 0 56px 58px;
  width: 60%;
  max-width: 720px;
}
.hero-kicker {
  display: inline-block;
  font-size: var(--fs-sm);
  font-weight: 600;
  letter-spacing: 2px;
  color: var(--accent-400);
  margin-bottom: 20px;
}
.hero h1 {
  color: #fff;
  font-size: var(--fs-hero);
  line-height: 1.28;
  letter-spacing: 1px;
  margin-bottom: 20px;
}
.hero p {
  font-size: var(--fs-md);
  line-height: 1.95;
  color: rgba(255, 255, 255, 0.82);
  margin-bottom: 30px;
}
.search-bar {
  display: flex;
  gap: 12px;
  max-width: 560px;
}
.search-bar :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.96);
  box-shadow: none;
}
.search-bar :deep(.el-button--primary) {
  --el-button-bg-color: var(--accent-500);
  --el-button-border-color: var(--accent-500);
  --el-button-hover-bg-color: var(--accent-600);
  --el-button-hover-border-color: var(--accent-600);
  padding: 0 26px;
  box-shadow: 0 6px 18px rgba(18, 183, 156, 0.34);
}
.hero-facts {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 30px;
  font-size: var(--fs-sm);
  color: rgba(255, 255, 255, 0.72);
}
.hero-facts b {
  font-family: var(--font-num);
  font-size: 20px;
  color: var(--accent-400);
  margin-right: 3px;
}
.fact-sep { width: 1px; height: 16px; background: rgba(255,255,255,.28); }

/* 背景图铺满整个 Hero：一张连续的图，不再有"纯色块 + 照片"的拼接硬边 */
.hero-bg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center bottom;
  z-index: 0;
}
/* 左侧压暗保证文字可读，向右平滑过渡到完全透明；用暗色而非绿色，不染照片 */
.hero-overlay {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(
    90deg,
    rgba(6, 40, 35, 0.92) 0%,
    rgba(6, 40, 35, 0.88) 24%,
    rgba(8, 46, 40, 0.66) 42%,
    rgba(8, 46, 40, 0.28) 58%,
    rgba(8, 46, 40, 0.04) 74%,
    transparent 86%
  );
  pointer-events: none;
}

/* ============ 内容区 ============ */
.home-body {
  width: min(92%, 1240px);
  margin: 0 auto;
}
.section-block { margin-top: 56px; }

/* 目的地：错落有致的卡片网格 */
.dest-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 18px;
}
.dest-card {
  position: relative;
  height: 168px;
  border-radius: var(--r-lg);
  overflow: hidden;
  cursor: pointer;
  box-shadow: var(--sh-1);
  transition: transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease);
}
.dest-card:hover { transform: translateY(-5px); box-shadow: var(--sh-3); }
.dest-cover {
  width: 100%; height: 100%;
  object-fit: cover;
  transition: transform var(--dur-slow) var(--ease);
}
.dest-card:hover .dest-cover { transform: scale(1.08); }
.dest-shade {
  position: absolute; inset: 0;
  background: linear-gradient(to top, rgba(11, 79, 69, 0.85) 0%, rgba(11, 79, 69, 0.05) 62%);
}
.dest-info {
  position: absolute;
  left: 18px; right: 18px; bottom: 16px;
  color: #fff;
}
.dest-name { font-size: var(--fs-lg); font-weight: 700; margin-bottom: 2px; }
.dest-sub {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--fs-xs);
  color: rgba(255, 255, 255, 0.82);
}
.dest-heat {
  background: rgba(18, 183, 156, 0.9);
  padding: 2px 8px;
  border-radius: var(--r-pill);
  font-weight: 600;
}

/* ============ 三步引导 ============ */
.how-it-works {
  margin-top: 64px;
  background: var(--surface);
  border: 1px solid var(--line-soft);
  border-radius: var(--r-xl);
  padding: 44px 48px;
  box-shadow: var(--sh-1);
}
.how-head { text-align: center; margin-bottom: 40px; }
.how-kicker {
  font-size: var(--fs-xs);
  font-weight: 700;
  letter-spacing: 3px;
  color: var(--accent-500);
}
.how-head h2 { margin-top: 10px; font-size: var(--fs-2xl); }
.how-steps {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
}
.how-step { position: relative; text-align: center; }
.how-step:not(:last-child)::after {
  content: "";
  position: absolute;
  top: 30px; left: calc(50% + 46px); right: calc(-50% + 46px);
  border-top: 2px dashed var(--brand-200);
}
.step-icon {
  width: 60px; height: 60px;
  margin: 0 auto 18px;
  border-radius: 18px;
  display: flex; align-items: center; justify-content: center;
  font-size: 26px;
  color: var(--brand-600);
  background: var(--brand-50);
  position: relative;
  z-index: 1;
}
.step-no {
  font-family: var(--font-num);
  font-size: 13px;
  font-weight: 800;
  color: var(--accent-500);
  letter-spacing: 1px;
}
.step-no span { color: var(--ink-400); font-family: var(--font-sans); font-weight: 600; margin-left: 4px; }
.how-step h3 { font-size: var(--fs-md); margin: 6px 0 8px; }
.how-step p { color: var(--ink-500); font-size: var(--fs-sm); line-height: 1.8; }

/* ============ 响应式 ============ */
@media (max-width: 900px) {
  .hero-copy { width: 76%; padding: 44px 0 44px 36px; }
}
@media (max-width: 640px) {
  .hero { min-height: 0; }
  .hero-bg { object-position: 62% bottom; }
  .hero-copy { width: 100%; padding: 40px 24px; }
  /* 小屏文字占满整宽，压暗渐变更深，保证白字可读 */
  .hero-overlay {
    background: linear-gradient(
      90deg,
      rgba(6, 40, 35, 0.9) 0%,
      rgba(6, 40, 35, 0.82) 40%,
      rgba(8, 46, 40, 0.55) 75%,
      rgba(8, 46, 40, 0.35) 100%
    );
  }
  .desktop-only { display: none; }
  .search-bar { flex-direction: column; }
  .hero-facts { flex-wrap: wrap; }
  .section-block { margin-top: 40px; }
  .how-it-works { padding: 32px 24px; }
  .how-steps { grid-template-columns: 1fr; gap: 32px; }
  .how-step:not(:last-child)::after { display: none; }
}
</style>
