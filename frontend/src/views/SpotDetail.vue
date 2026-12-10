<template>
  <div class="container" v-if="spot">
    <div class="breadcrumb">
      <router-link to="/spots">景点与目的地</router-link>
      <el-icon><ArrowRight /></el-icon>
      <span>{{ spot.name }}</span>
    </div>

    <!-- 景点主卡：左侧图集 + 右侧信息 -->
    <section class="card spot-hero enter-anim">
      <div class="spot-media">
        <div class="spot-visual">
          <el-carousel
            v-if="gallery.length > 1"
            ref="carouselRef"
            height="100%"
            :interval="6000"
            arrow="hover"
            indicator-position="none"
            @change="onSlide"
          >
            <el-carousel-item v-for="(img, i) in gallery" :key="i">
              <img :src="img" :alt="spot.name + '风景'" @error="onImgError($event)" />
            </el-carousel-item>
          </el-carousel>
          <img v-else :src="gallery[0]" :alt="spot.name + '风景'" @error="onImgError($event)" />
          <div class="rating-chip" v-if="spot.reviewCount">
            <el-icon><Star /></el-icon>{{ spot.rating }}
            <span class="rating-num">{{ spot.reviewCount }} 条</span>
          </div>
          <div class="gallery-count" v-if="gallery.length > 1">
            {{ activeIdx + 1 }} / {{ gallery.length }}
          </div>
        </div>
        <div class="thumbs" v-if="gallery.length > 1">
          <button
            v-for="(img, i) in gallery"
            :key="i"
            type="button"
            class="thumb"
            :class="{ active: i === activeIdx }"
            @click="goSlide(i)"
          >
            <img :src="img" alt="" @error="onImgError($event)" />
          </button>
        </div>
      </div>
      <div class="spot-info">
        <h1>{{ spot.name }}</h1>
        <div class="spot-meta">
          <span><el-icon><Location /></el-icon>{{ spot.destinationName }} · {{ spot.address }}</span>
          <span><el-icon><Clock /></el-icon>开放时间：{{ spot.openTime || '详见景区公告' }}</span>
          <span><el-icon><View /></el-icon>{{ spot.viewCount }} 次浏览</span>
        </div>
        <p class="spot-desc">{{ spot.description }}</p>
        <div class="spot-actions">
          <el-button :type="liked ? 'primary' : 'default'" round @click="doLike">
            <el-icon><Star /></el-icon>{{ liked ? '已点赞' : '点赞' }}
          </el-button>
          <el-button :type="collected ? 'warning' : 'default'" round @click="doCollect">
            <el-icon><Collection /></el-icon>{{ collected ? '已收藏' : '收藏' }}
          </el-button>
        </div>
      </div>
    </section>

    <!-- 门票预订 -->
    <section class="card booking enter-anim d1">
      <div class="section-head">
        <h2>门票预订 <span class="section-note">选择票种，加入购物车</span></h2>
      </div>
      <el-table :data="spot.products" stripe style="width: 100%">
        <el-table-column prop="name" label="票种名称" min-width="150" />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ ['', '门票', '联票', '讲解', '景区交通'][row.productType] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="useRule" label="使用说明" min-width="200" />
        <el-table-column label="价格" width="110">
          <template #default="{ row }"><span class="price">¥{{ row.price }}</span></template>
        </el-table-column>
        <el-table-column label="库存" width="90">
          <template #default="{ row }"><span :class="['stock', { low: row.stock < 5 }]">{{ row.stock }} 张</span></template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" size="small" :disabled="row.stock < 1" @click="addCart(row)">
              <el-icon><ShoppingCart /></el-icon>加购
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!spot.products?.length" description="暂无可售票种" :image-size="70" />
    </section>

    <!-- 用户评价 -->
    <section class="card reviews enter-anim d2">
      <div class="section-head">
        <h2>用户评价 <span class="section-note">来自真实订单的游玩反馈</span></h2>
      </div>

      <div class="rv-layout">
        <!-- 评分概览 -->
        <aside class="rv-summary">
          <div class="rv-score">
            <b>{{ summary.total ? Number(summary.avg).toFixed(1) : '—' }}</b>
            <div class="rv-score-side">
              <el-rate :model-value="summary.total ? Number(summary.avg) : 0" disabled allow-half />
              <span class="rv-count">{{ summary.total }} 条评价</span>
            </div>
          </div>

          <div class="rv-bars">
            <button
              v-for="d in summary.dist"
              :key="d.star"
              type="button"
              class="rv-bar"
              :class="{ dim: !d.count }"
              @click="jumpByStar(d)"
            >
              <span class="rv-bar-label">{{ d.star }} 星</span>
              <span class="rv-bar-track"><i :style="{ width: d.percent + '%' }"></i></span>
              <span class="rv-bar-count">{{ d.count }}</span>
            </button>
          </div>

          <div v-if="summary.total" class="rv-dim-line">
            <div><span>景区服务</span><b>{{ Number(summary.serviceAvg || 0).toFixed(1) }}</b></div>
            <div><span>性价比</span><b>{{ Number(summary.valueAvg || 0).toFixed(1) }}</b></div>
            <div><span>有图评价</span><b>{{ summary.imageCount }}</b></div>
          </div>
        </aside>

        <!-- 列表 -->
        <div class="rv-main">
          <div class="rv-filters">
            <button
              v-for="f in filters"
              :key="f.key"
              type="button"
              class="rv-chip"
              :class="{ active: filter === f.key }"
              @click="setFilter(f.key)"
            >{{ f.label }}<em v-if="f.count !== null">{{ f.count }}</em></button>
          </div>

          <div v-if="reviews.length" class="rv-list">
            <article v-for="r in reviews" :key="r.id" class="rv-item">
              <div class="rv-item-head">
                <el-avatar :size="38" :src="r.avatar">{{ (r.userName || '游').charAt(0) }}</el-avatar>
                <div class="rv-item-user">
                  <div class="rv-user-name">{{ r.userName }}</div>
                  <div class="rv-user-meta">{{ r.productName }} · {{ fmtDate(r.createTime) }}</div>
                </div>
                <el-rate :model-value="r.rating" disabled size="small" class="rv-item-stars" />
              </div>

              <p v-if="r.content" class="rv-content">{{ r.content }}</p>

              <div v-if="r.images?.length" class="rv-imgs">
                <el-image
                  v-for="(img, i) in r.images"
                  :key="img + i"
                  :src="img"
                  fit="cover"
                  :preview-src-list="r.images"
                  :initial-index="i"
                  preview-teleported
                  class="rv-img"
                />
              </div>

              <div v-if="r.reply" class="rv-reply">
                <span class="rv-reply-tag">官方回复</span>{{ r.reply }}
              </div>
            </article>
          </div>

          <el-empty v-else :description="filter === 'all' ? '还没有评价，预订后欢迎来分享' : '该筛选下暂无评价'" :image-size="70" />

          <div v-if="reviews.length < reviewTotal" class="rv-more">
            <el-button :loading="loadingMore" @click="loadMore">加载更多评价</el-button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { resourceApi, orderApi, guideApi, reviewApi, historyApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const spot = ref(null)
const liked = ref(false)
const collected = ref(false)

const spotArt = [
  '/art/dest-mountain.svg',
  '/art/dest-lake.svg',
  '/art/dest-town.svg',
  '/art/dest-coast.svg',
  '/art/dest-forest.svg',
]
const FALLBACK = '/art/dest-mountain.svg'
const gallery = ref([])
const activeIdx = ref(0)
const carouselRef = ref(null)

async function load() {
  spot.value = await resourceApi.spotDetail(route.params.id)
  const imgs = (spot.value.images || []).filter(Boolean)
  gallery.value = imgs.length
    ? imgs
    : [spot.value.coverImage || spotArt[(spot.value.id || 0) % spotArt.length]]
  activeIdx.value = 0
}

function onSlide(i) { activeIdx.value = i }
function goSlide(i) {
  activeIdx.value = i
  carouselRef.value?.setActiveItem(i)
}
// 图片加载失败时降级到矢量兜底图，并加标记避免死循环
function onImgError(e) {
  if (e.target.dataset.fallback) return
  e.target.dataset.fallback = '1'
  e.target.src = FALLBACK
}
async function addCart(p) {
  if (!store.isLogin()) return router.push('/login')
  await orderApi.addCart(p.id, 1)
  ElMessage.success('已加入购物车')
  router.push('/cart')
}
async function doLike() {
  if (!store.isLogin()) return router.push('/login')
  liked.value = await guideApi.like(2, spot.value.id)
  ElMessage.success(liked.value ? '已点赞' : '已取消')
}
async function doCollect() {
  if (!store.isLogin()) return router.push('/login')
  collected.value = await guideApi.collect(2, spot.value.id)
  ElMessage.success(collected.value ? '已收藏' : '已取消')
}

// ---------------- 评价 ----------------
const reviews = ref([])
const reviewTotal = ref(0)
const page = ref(1)
const filter = ref('all')
const loadingMore = ref(false)
const summary = ref({ total: 0, avg: 0, serviceAvg: 0, valueAvg: 0, imageCount: 0, dist: [] })

const starCount = star => (summary.value.dist || []).find(d => d.star === star)?.count || 0
const filters = computed(() => [
  { key: 'all', label: '全部', count: summary.value.total },
  { key: 'good', label: '好评', count: starCount(5) + starCount(4) },
  { key: 'mid', label: '中评', count: starCount(3) },
  { key: 'bad', label: '差评', count: starCount(2) + starCount(1) },
  { key: 'image', label: '有图', count: summary.value.imageCount }
])

async function loadReviews(reset = false) {
  if (reset) { page.value = 1; reviews.value = [] }
  loadingMore.value = true
  try {
    const res = await reviewApi.bySpot(route.params.id, {
      filter: filter.value, current: page.value, size: 5
    })
    const p = res.page || { records: [], total: 0 }
    reviews.value = page.value === 1 ? p.records : reviews.value.concat(p.records)
    reviewTotal.value = p.total
    if (res.summary) summary.value = res.summary
  } finally {
    loadingMore.value = false
  }
}

function setFilter(key) {
  if (filter.value === key) return
  filter.value = key
  loadReviews(true)
}

function jumpByStar(d) {
  if (!d.count) return
  setFilter(d.star >= 4 ? 'good' : d.star === 3 ? 'mid' : 'bad')
}

function loadMore() {
  page.value += 1
  loadReviews(false)
}

function fmtDate(v) {
  if (!v) return ''
  const d = new Date(v)
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

onMounted(() => {
  load(); loadReviews(true)
  // 足迹只记登录用户；上报失败不打扰浏览
  if (store.isLogin()) historyApi.record(2, route.params.id).catch(() => {})
})
</script>

<style scoped>
.breadcrumb {
  display: flex; align-items: center; gap: 8px;
  font-size: var(--fs-sm); color: var(--ink-400); margin-bottom: 20px;
}
.breadcrumb a:hover { color: var(--brand-600); }

.spot-hero { display: flex; gap: 32px; padding: 28px; align-items: stretch; }
.spot-media {
  width: 40%;
  min-width: 280px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.spot-visual {
  position: relative;
  width: 100%;
  height: 300px;
  border-radius: var(--r-lg);
  overflow: hidden;
}
.spot-visual img { width: 100%; height: 100%; object-fit: cover; display: block; }
.spot-visual :deep(.el-carousel),
.spot-visual :deep(.el-carousel__container) { height: 100%; }
.thumbs { display: flex; gap: 8px; overflow-x: auto; padding-bottom: 2px; }
.thumb {
  width: 66px; height: 48px; flex-shrink: 0;
  border-radius: 8px; overflow: hidden; padding: 0;
  border: 2px solid transparent; background: none;
  cursor: pointer; opacity: .62; transition: opacity .2s, border-color .2s;
}
.thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.thumb:hover { opacity: 1; }
.thumb.active { border-color: var(--brand-500); opacity: 1; }
.gallery-count {
  position: absolute; right: 14px; bottom: 14px;
  background: rgba(0,0,0,.55); color: #fff;
  font-size: 12px; font-family: var(--font-num);
  padding: 3px 10px; border-radius: var(--r-pill);
}
.rating-chip {
  position: absolute; left: 14px; top: 14px;
  display: inline-flex; align-items: center; gap: 5px;
  background: rgba(255,255,255,.92);
  color: var(--accent-600);
  font-weight: 700; font-family: var(--font-num);
  padding: 5px 12px; border-radius: var(--r-pill); font-size: var(--fs-sm);
}
.rating-num { font-weight: 400; font-size: 11px; color: var(--ink-500); }
.spot-info { flex: 1; display: flex; flex-direction: column; }
.spot-info h1 { font-size: var(--fs-3xl); margin-bottom: 16px; }
.spot-meta { display: flex; flex-direction: column; gap: 9px; color: var(--ink-500); font-size: var(--fs-sm); }
.spot-meta span { display: inline-flex; align-items: center; gap: 7px; }
.spot-meta .el-icon { color: var(--brand-500); font-size: 15px; }
.spot-desc { color: var(--ink-700); line-height: 1.9; margin-top: 18px; font-size: var(--fs-base); flex: 1; }
.spot-actions { display: flex; gap: 12px; margin-top: 20px; }
.spot-actions .el-icon { margin-right: 4px; }

.booking { margin-top: 20px; padding: 28px; }
.booking .section-head { margin-bottom: 18px; }
.stock { color: var(--ink-500); font-size: var(--fs-sm); }
.stock.low { color: var(--danger); font-weight: 700; }

/* ---------------- 评价区 ---------------- */
.reviews { margin-top: 20px; padding: 28px; }
.reviews .section-head { margin-bottom: 22px; }
.rv-layout { display: grid; grid-template-columns: 250px minmax(0, 1fr); gap: 34px; }

.rv-summary { border-right: 1px solid var(--line-soft); padding-right: 30px; }
.rv-score { display: flex; align-items: center; gap: 14px; }
.rv-score b { font-size: 46px; font-family: var(--font-num); line-height: 1; color: var(--ink-900); }
.rv-score-side { display: flex; flex-direction: column; gap: 3px; }
.rv-count { color: var(--ink-400); font-size: var(--fs-xs); }

.rv-bars { display: flex; flex-direction: column; gap: 7px; margin-top: 20px; }
.rv-bar {
  display: flex; align-items: center; gap: 9px;
  background: none; border: 0; padding: 2px 0; cursor: pointer; width: 100%;
}
.rv-bar.dim { cursor: default; opacity: .42; }
.rv-bar-label { width: 30px; flex-shrink: 0; text-align: left; font-size: var(--fs-xs); color: var(--ink-500); }
.rv-bar-track { flex: 1; height: 6px; border-radius: 999px; background: var(--line-soft); overflow: hidden; }
.rv-bar-track i { display: block; height: 100%; border-radius: 999px; background: var(--accent-400); transition: width .45s ease; }
.rv-bar:not(.dim):hover .rv-bar-track i { background: var(--accent-500); }
.rv-bar-count { width: 24px; text-align: right; font-size: var(--fs-xs); color: var(--ink-400); font-family: var(--font-num); }

.rv-dim-line {
  margin-top: 20px; padding-top: 16px; border-top: 1px dashed var(--line-soft);
  display: flex; flex-direction: column; gap: 8px;
  font-size: var(--fs-xs); color: var(--ink-500);
}
.rv-dim-line div { display: flex; justify-content: space-between; }
.rv-dim-line b { font-family: var(--font-num); color: var(--ink-800); }

.rv-main { min-width: 0; }
.rv-filters { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 4px; }
.rv-chip {
  border: 1px solid var(--line, #E3E8E4); background: #fff; color: var(--ink-600);
  font-size: var(--fs-xs); padding: 5px 13px; border-radius: 999px; cursor: pointer;
  transition: background var(--dur-fast), color var(--dur-fast), border-color var(--dur-fast);
}
.rv-chip em { font-style: normal; margin-left: 5px; color: var(--ink-400); font-family: var(--font-num); }
.rv-chip.active { background: var(--brand-700); border-color: var(--brand-700); color: #fff; }
.rv-chip.active em { color: rgba(255, 255, 255, .72); }

.rv-list { display: flex; flex-direction: column; }
.rv-item { padding: 18px 0; border-top: 1px solid var(--line-soft); }
.rv-list .rv-item:first-child { border-top: 0; padding-top: 14px; }
.rv-item-head { display: flex; align-items: center; gap: 11px; }
.rv-item-user { flex: 1; min-width: 0; }
.rv-user-name { font-weight: 700; font-size: var(--fs-sm); color: var(--ink-800); }
.rv-user-meta { font-size: var(--fs-xs); color: var(--ink-400); margin-top: 2px; }
.rv-item-stars { flex-shrink: 0; }
.rv-item-stars :deep(.el-rate__icon) { font-size: 15px; margin-right: 2px; }
.rv-content {
  margin: 12px 0 0; line-height: 1.9; color: var(--ink-700);
  font-size: var(--fs-sm); white-space: pre-wrap; word-break: break-word;
}
.rv-imgs { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
.rv-img { width: 92px; height: 92px; border-radius: 10px; overflow: hidden; cursor: zoom-in; }
.rv-reply {
  margin-top: 12px; background: var(--brand-50); border-radius: 10px;
  padding: 10px 13px; font-size: var(--fs-xs); line-height: 1.8; color: var(--ink-600);
}
.rv-reply-tag { font-weight: 700; color: var(--brand-700); margin-right: 8px; }
.rv-more { text-align: center; margin-top: 18px; }

@media (max-width: 900px) {
  .rv-layout { grid-template-columns: 1fr; gap: 22px; }
  .rv-summary { border-right: 0; border-bottom: 1px solid var(--line-soft); padding: 0 0 22px; }
}
@media (max-width: 640px) {
  .reviews { padding: 20px 18px; }
  .rv-score b { font-size: 38px; }
  .rv-img { width: 76px; height: 76px; }
}

@media (max-width: 900px) {
  .spot-hero { flex-direction: column; }
  .spot-media { width: 100%; min-width: 0; }
  .spot-visual { height: 240px; }
}
@media (max-width: 640px) {
  .spot-info h1 { font-size: var(--fs-2xl); }
}
</style>
