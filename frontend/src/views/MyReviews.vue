<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">我的评价</h1>
      <p class="page-sub">
        待评价 <b>{{ pending.length }}</b> 项 · 已发布 <b>{{ total }}</b> 条
      </p>
    </div>

    <el-tabs v-model="tab" class="rv-tabs enter-anim" @tab-change="onTab">
      <!-- 待评价 -->
      <el-tab-pane name="pending">
        <template #label>
          待评价
          <span v-if="pending.length" class="tab-badge">{{ pending.length }}</span>
        </template>

        <div v-if="pending.length" class="pend-list">
          <div v-for="p in pending" :key="p.itemId" class="card pend-card">
            <div class="pend-thumb">
              <img v-if="p.spotCover || p.productImage" :src="p.spotCover || p.productImage" :alt="p.productName" @error="$event.target.src = ''" />
              <el-icon v-else><Picture /></el-icon>
            </div>
            <div class="pend-main">
              <div class="pend-name">{{ p.spotName || p.productName }}</div>
              <div class="pend-ticket">{{ p.productName }} × {{ p.quantity }}</div>
              <div class="pend-meta">订单 {{ p.orderNo }} · 支付于 {{ fmt(p.payTime) }}</div>
            </div>
            <el-button type="primary" @click="open(p)">写评价</el-button>
          </div>
        </div>

        <el-empty v-else description="没有待评价的票种">
          <el-button type="primary" @click="$router.push('/orders')">查看我的订单</el-button>
        </el-empty>
      </el-tab-pane>

      <!-- 已评价 -->
      <el-tab-pane label="已评价" name="done">
        <div v-if="mine.length" class="done-list">
          <article v-for="r in mine" :key="r.id" class="card done-card">
            <div class="done-head">
              <div class="done-thumb">
                <img v-if="r.spotCover" :src="r.spotCover" :alt="r.spotName" />
                <el-icon v-else><Picture /></el-icon>
              </div>
              <div class="done-title">
                <div class="done-name">{{ r.spotName }}</div>
                <div class="done-meta">{{ r.productName }} · {{ fmt(r.createTime) }}</div>
              </div>
              <div class="done-stars">
                <el-rate :model-value="r.rating" disabled size="small" />
                <span v-if="r.status === 2" class="hidden-tag">已隐藏</span>
              </div>
            </div>

            <p v-if="r.content" class="done-content">{{ r.content }}</p>

            <div v-if="r.images?.length" class="done-imgs">
              <el-image
                v-for="(img, i) in r.images"
                :key="img + i"
                :src="img"
                fit="cover"
                :preview-src-list="r.images"
                :initial-index="i"
                preview-teleported
                class="done-img"
              />
            </div>

            <div v-if="r.reply" class="done-reply">
              <span class="done-reply-tag">官方回复</span>{{ r.reply }}
            </div>

            <div class="done-foot">
              <router-link :to="`/order/${r.orderId}`">查看对应订单</router-link>
              <span class="muted">评分会影响景点平均分</span>
            </div>
          </article>

          <div v-if="mine.length < total" class="more">
            <el-button :loading="loadingMore" @click="loadMore">加载更多</el-button>
          </div>
        </div>

        <el-empty v-else description="还没有发表过评价">
          <el-button type="primary" @click="tab = 'pending'">去看看待评价</el-button>
        </el-empty>
      </el-tab-pane>
    </el-tabs>

    <ReviewDialog v-model:visible="visible" :item="current" :order="{ id: current?.orderId }" @submitted="reload" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Picture } from '@element-plus/icons-vue'
import { reviewApi } from '../api'
import ReviewDialog from '../components/ReviewDialog.vue'

const tab = ref('pending')
const pending = ref([])
const mine = ref([])
const total = ref(0)
const page = ref(1)
const loadingMore = ref(false)

const visible = ref(false)
const current = ref(null)

function fmt(v) {
  if (!v) return '—'
  const d = new Date(v)
  const p = n => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

async function loadPending() {
  pending.value = (await reviewApi.pending()) || []
}

async function loadMine(reset = false) {
  if (reset) { page.value = 1; mine.value = [] }
  loadingMore.value = true
  try {
    const res = await reviewApi.my({ current: page.value, size: 10 })
    mine.value = page.value === 1 ? res.records : mine.value.concat(res.records)
    total.value = res.total
  } finally {
    loadingMore.value = false
  }
}

function loadMore() {
  page.value += 1
  loadMine(false)
}

function onTab(name) {
  if (name === 'done' && !mine.value.length) loadMine(true)
}

function open(p) {
  current.value = { ...p, id: p.itemId }
  visible.value = true
}

async function reload() {
  await Promise.all([loadPending(), loadMine(true)])
  tab.value = 'done'
}

onMounted(async () => {
  await loadPending()
  // 没有待评价时默认停在空白页很难看，直接落到「已评价」
  if (!pending.value.length) {
    await loadMine(true)
    if (mine.value.length) tab.value = 'done'
  }
})
</script>

<style scoped>
.page-head { margin-bottom: 20px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }
.page-sub b { color: var(--brand-700); font-family: var(--font-num); }

.rv-tabs { margin-top: 4px; }
.tab-badge {
  display: inline-block; margin-left: 6px; padding: 0 6px;
  background: var(--accent-500); color: #fff; font-size: 11px;
  border-radius: 999px; line-height: 17px; font-family: var(--font-num);
}

/* 待评价 */
.pend-list { display: flex; flex-direction: column; gap: 12px; }
.pend-card { display: flex; align-items: center; gap: 16px; padding: 16px 18px; }
.pend-thumb {
  width: 82px; height: 62px; flex-shrink: 0; border-radius: var(--r-md);
  overflow: hidden; display: flex; align-items: center; justify-content: center;
  background: var(--brand-50); color: var(--brand-400); font-size: 22px;
}
.pend-thumb img { width: 100%; height: 100%; object-fit: cover; }
.pend-main { flex: 1; min-width: 0; }
.pend-name { font-weight: 700; color: var(--ink-900); font-size: var(--fs-base); }
.pend-ticket { color: var(--ink-600); font-size: var(--fs-sm); margin-top: 3px; }
.pend-meta { color: var(--ink-400); font-size: var(--fs-xs); margin-top: 5px; }

/* 已评价 */
.done-list { display: flex; flex-direction: column; gap: 12px; }
.done-card { padding: 18px 20px; }
.done-head { display: flex; align-items: center; gap: 13px; }
.done-thumb {
  width: 54px; height: 54px; flex-shrink: 0; border-radius: 10px;
  overflow: hidden; display: flex; align-items: center; justify-content: center;
  background: var(--brand-50); color: var(--brand-400); font-size: 20px;
}
.done-thumb img { width: 100%; height: 100%; object-fit: cover; }
.done-title { flex: 1; min-width: 0; }
.done-name { font-weight: 700; color: var(--ink-900); }
.done-meta { color: var(--ink-400); font-size: var(--fs-xs); margin-top: 3px; }
.done-stars { display: flex; flex-direction: column; align-items: flex-end; gap: 3px; }
.done-stars :deep(.el-rate__icon) { font-size: 15px; }
.hidden-tag { font-size: 11px; color: var(--ink-400); }

.done-content {
  margin: 14px 0 0; line-height: 1.9; color: var(--ink-700);
  font-size: var(--fs-sm); white-space: pre-wrap; word-break: break-word;
}
.done-imgs { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
.done-img { width: 84px; height: 84px; border-radius: 10px; overflow: hidden; cursor: zoom-in; }
.done-reply {
  margin-top: 12px; background: var(--brand-50); border-radius: 10px;
  padding: 10px 13px; font-size: var(--fs-xs); line-height: 1.8; color: var(--ink-600);
}
.done-reply-tag { font-weight: 700; color: var(--brand-700); margin-right: 8px; }
.done-foot {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 14px; padding-top: 12px; border-top: 1px solid var(--line-soft);
  font-size: var(--fs-xs); color: var(--ink-400);
}
.done-foot a { color: var(--brand-600); font-weight: 600; }
.more { text-align: center; margin-top: 16px; }

@media (max-width: 640px) {
  .pend-card { flex-wrap: wrap; gap: 12px; }
  .pend-main { flex-basis: calc(100% - 100px); }
  .pend-card .el-button { width: 100%; }
  .done-head { flex-wrap: wrap; }
  .done-stars { width: 100%; flex-direction: row; align-items: center; gap: 8px; }
  .done-img { width: 72px; height: 72px; }
}
</style>
