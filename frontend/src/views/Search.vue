<template>
  <div class="container search-page">
    <!-- 搜索抬头：页面本身就是一个大搜索框 -->
    <div class="search-head enter-anim">
      <h1 class="page-title">搜索</h1>
      <div class="search-box">
        <el-input
          v-model="kw"
          size="large"
          clearable
          :placeholder="placeholder"
          @keyup.enter="doSearch()"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" size="large" :loading="loading" @click="doSearch()">搜索</el-button>
      </div>

      <!-- 关键词为空时：历史 + 热门 -->
      <div class="search-hints" v-if="!submitted">
        <div class="hint-row" v-if="history.length">
          <span class="hint-label">最近搜索</span>
          <button class="hint-chip" v-for="h in history" :key="h" @click="doSearch(h)">
            {{ h }}
            <el-icon class="chip-x" @click.stop="removeHistory(h)"><Close /></el-icon>
          </button>
        </div>
        <div class="hint-row">
          <span class="hint-label">大家在搜</span>
          <button class="hint-chip hot" v-for="h in hotWords" :key="h" @click="doSearch(h)">{{ h }}</button>
        </div>
      </div>
    </div>

    <!-- 有结果：分类切换 -->
    <template v-if="submitted">
      <div class="result-summary">
        <span>「<b>{{ submitted }}</b>」共找到 <b class="num">{{ data.total }}</b> 条结果</span>
        <span class="cost" v-if="!loading">用时 {{ cost }} ms</span>
      </div>

      <div class="chips" v-if="data.total">
        <button
          v-for="c in chips"
          :key="c.key"
          class="chip"
          :class="{ active: tab === c.key, disabled: !c.count }"
          :disabled="!c.count"
          @click="switchTab(c)"
        >
          {{ c.label }} <em>{{ c.count }}</em>
        </button>
      </div>

      <!-- 无结果 -->
      <div class="empty-block" v-if="!loading && !data.total">
        <el-empty :description="`没有找到与「${submitted}」相关的内容`">
          <p class="empty-tip">换个说法试试，比如只搜地名或景点名</p>
          <div class="empty-chips">
            <button class="hint-chip hot" v-for="h in hotWords" :key="h" @click="doSearch(h)">{{ h }}</button>
          </div>
        </el-empty>
      </div>

      <el-skeleton v-if="loading" :rows="6" animated />

      <!-- 结果区 -->
      <div class="result-body" v-else>
        <!-- 景点 -->
        <section class="group" v-if="show('spots') && data.spots.length">
          <div class="group-head">
            <h2>景点 <span class="count">{{ data.spotTotal }}</span></h2>
            <button v-if="tab === 'all' && data.spotTotal > data.spots.length" class="more" @click="tab = 'spots'">
              查看全部 {{ data.spotTotal }} 个 <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
          <div class="rows">
            <article class="row" v-for="s in data.spots" :key="s.id" @click="$router.push('/spot/' + s.id)">
              <img class="row-img" :src="s.coverImage || '/art/cover-default.svg'" :alt="s.name" @error="onImgError" />
              <div class="row-main">
                <div class="row-title" v-html="hl(s.name)"></div>
                <div class="row-sub" v-if="s.address"><el-icon><Location /></el-icon><span v-html="hl(s.address)"></span></div>
                <div class="row-desc" v-html="hl(s.description)"></div>
              </div>
              <div class="row-side">
                <span class="price" v-if="s.ticketPrice != null && Number(s.ticketPrice) > 0">¥{{ s.ticketPrice }}</span>
                <span class="price free" v-else>免费</span>
                <el-rate :model-value="Number(s.rating) || 0" disabled allow-half size="small" />
              </div>
            </article>
          </div>
        </section>

        <!-- 攻略 -->
        <section class="group" v-if="show('guides') && data.guides.length">
          <div class="group-head">
            <h2>攻略 <span class="count">{{ data.guideTotal }}</span></h2>
            <button v-if="tab === 'all' && data.guideTotal > data.guides.length" class="more" @click="tab = 'guides'">
              查看全部 {{ data.guideTotal }} 篇 <el-icon><ArrowRight /></el-icon>
            </button>
          </div>
          <div class="rows">
            <article class="row" v-for="g in data.guides" :key="g.id" @click="$router.push('/guide/' + g.id)">
              <img class="row-img" :src="g.coverImage || '/art/cover-default.svg'" :alt="g.title" @error="onImgError" />
              <div class="row-main">
                <div class="row-title">
                  <span v-if="g.isTop" class="badge top">置顶</span>
                  <span v-if="g.isEssence" class="badge essence">精选</span>
                  <span v-html="hl(g.title)"></span>
                </div>
                <div class="row-desc" v-html="hl(g.summary)"></div>
                <div class="row-foot">
                  <span class="author-hit" @click.stop="$router.push('/user/' + g.authorId)"><el-icon><User /></el-icon>{{ g.authorName }}</span>
                  <span><el-icon><View /></el-icon>{{ g.viewCount }}</span>
                  <span><el-icon><Star /></el-icon>{{ g.likeCount }}</span>
                </div>
              </div>
            </article>
          </div>
        </section>

        <!-- 目的地 -->
        <section class="group" v-if="show('destinations') && data.destinations.length">
          <div class="group-head">
            <h2>目的地 <span class="count">{{ data.destTotal }}</span></h2>
          </div>
          <div class="dest-row">
            <div class="dest-card" v-for="d in data.destinations" :key="d.id" @click="$router.push('/destination/' + d.id)">
              <img :src="d.coverImage || '/art/dest-mountain.svg'" :alt="d.name" @error="onImgError" />
              <div class="dest-info">
                <b v-html="hl(d.name)"></b>
                <span v-html="hl((d.province || '') + ' · ' + (d.city || ''))"></span>
                <p v-html="hl(d.description)"></p>
              </div>
            </div>
          </div>
        </section>

        <!-- 结果不是全部命中该 Tab 时的提示 -->
        <el-empty v-if="tab !== 'all' && !data[tab].length" :description="`这个分类下没有匹配结果`" />
      </div>
    </template>

    <!-- 初始态 -->
    <div class="idle-block" v-else>
      <el-empty description="输入关键词，一次搜到景点、攻略和目的地">
        <div class="empty-chips">
          <button class="hint-chip hot" v-for="h in hotWords" :key="h" @click="doSearch(h)">{{ h }}</button>
        </div>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { resourceApi } from '../api'

const route = useRoute()
const router = useRouter()

const placeholder = '搜索景点、攻略或目的地，例如「西湖」'
const hotWords = ['西湖', '三亚', '成都', '宋城', '美食', '亲子']

const kw = ref(route.query.keyword || '')
const submitted = ref('')
const loading = ref(false)
const cost = ref(0)
const tab = ref('all')
const history = ref([])
const data = ref({ spots: [], guides: [], destinations: [], spotTotal: 0, guideTotal: 0, destTotal: 0, total: 0 })

// 历史记录存本地，最多 6 条；用户可单独删掉
const HISTORY_KEY = 'search-history'
function loadHistory() {
  try { history.value = JSON.parse(localStorage.getItem(HISTORY_KEY) || '[]') } catch { history.value = [] }
}
function saveHistory(q) {
  const next = [q, ...history.value.filter(x => x !== q)].slice(0, 6)
  history.value = next
  localStorage.setItem(HISTORY_KEY, JSON.stringify(next))
}
function removeHistory(q) {
  history.value = history.value.filter(x => x !== q)
  localStorage.setItem(HISTORY_KEY, JSON.stringify(history.value))
}

// 转义后再拼高亮，避免把用户输入当 HTML 执行
function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]))
}
function hl(text) {
  const safe = esc(text)
  const q = submitted.value
  if (!q) return safe
  const pattern = esc(q).replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  try {
    return safe.replace(new RegExp(pattern, 'gi'), m => `<mark>${m}</mark>`)
  } catch {
    return safe
  }
}

const chips = computed(() => [
  { key: 'all', label: '全部', count: data.value.total },
  { key: 'spots', label: '景点', count: data.value.spotTotal },
  { key: 'guides', label: '攻略', count: data.value.guideTotal },
  { key: 'destinations', label: '目的地', count: data.value.destTotal },
])
const show = key => tab.value === 'all' || tab.value === key

// 计数为 0 的分类不让人点进去看空白页
function switchTab(c) {
  if (c.count) tab.value = c.key
}

function onImgError(e) {
  if (e.target.dataset.done) return
  e.target.dataset.done = '1'
  e.target.src = '/art/cover-default.svg'
}

async function run(q) {
  if (!q) return
  submitted.value = q
  loading.value = true
  const t0 = performance.now()
  try {
    data.value = await resourceApi.search(q)
    // 换了关键词后当前分类可能已经没有结果，别把用户留在空白页
    if (tab.value !== 'all' && !data.value[tab.value]?.length) tab.value = 'all'
    cost.value = Math.max(1, Math.round(performance.now() - t0))
    saveHistory(q)
  } finally {
    loading.value = false
  }
}

function doSearch(word) {
  const q = String(word ?? kw.value).trim()
  if (!q) return
  kw.value = q
  tab.value = 'all'
  if (q === route.query.keyword) run(q)
  else router.push({ path: '/search', query: { keyword: q } })
}

watch(() => route.query.keyword, k => {
  kw.value = k || ''
  tab.value = 'all'
  if (k) run(k)
  else { submitted.value = ''; data.value = { spots: [], guides: [], destinations: [], spotTotal: 0, guideTotal: 0, destTotal: 0, total: 0 } }
})

onMounted(() => {
  loadHistory()
  if (route.query.keyword) run(route.query.keyword)
})
</script>

<style scoped>
.search-page { min-height: calc(100vh - 220px); }

/* ============ 抬头 ============ */
.search-head { margin-bottom: 28px; }
.search-box {
  display: flex;
  gap: 12px;
  max-width: 680px;
  margin-bottom: 20px;
}
.search-box :deep(.el-input__wrapper) { box-shadow: 0 0 0 1px var(--line) inset, var(--sh-1); }
.search-box :deep(.el-button--primary) { padding: 0 30px; }

.search-hints { display: flex; flex-direction: column; gap: 12px; }
.hint-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.hint-label { font-size: var(--fs-sm); color: var(--ink-400); min-width: 64px; }
.hint-chip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 14px;
  border-radius: var(--r-pill);
  background: var(--surface);
  border: 1px solid var(--line);
  color: var(--ink-500);
  font-size: var(--fs-sm);
  cursor: pointer;
  transition: all var(--dur-fast);
}
.hint-chip:hover { color: var(--brand-700); border-color: var(--brand-200); background: var(--brand-50); }
.hint-chip.hot { background: var(--brand-50); border-color: transparent; color: var(--brand-700); }
.hint-chip.hot:hover { background: var(--brand-100); }
.chip-x { font-size: 12px; opacity: .45; }
.chip-x:hover { opacity: 1; color: var(--danger); }

/* ============ 结果概览 ============ */
.result-summary {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  font-size: var(--fs-sm);
  color: var(--ink-500);
  margin-bottom: 16px;
}
.result-summary b { color: var(--brand-700); }
.result-summary .num { font-family: var(--font-num); font-size: var(--fs-lg); margin: 0 2px; }
.result-summary .cost { color: var(--ink-400); font-size: var(--fs-xs); }

.chips { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 24px; }
.chip {
  padding: 7px 16px;
  border-radius: var(--r-pill);
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--ink-500);
  font-size: var(--fs-sm);
  font-weight: 600;
  cursor: pointer;
  transition: all var(--dur-fast);
}
.chip:hover { border-color: var(--brand-200); color: var(--brand-700); }
.chip.active { background: var(--brand-700); border-color: var(--brand-700); color: #fff; }
.chip.disabled { opacity: .42; cursor: not-allowed; }
.chip.disabled:hover { border-color: var(--line); color: var(--ink-500); }
.chip em {
  font-style: normal;
  font-family: var(--font-num);
  font-size: var(--fs-xs);
  opacity: .7;
  margin-left: 3px;
}

/* ============ 结果分组 ============ */
.group { margin-bottom: 40px; }
.group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--line-soft);
}
.group-head h2 { font-size: var(--fs-lg); color: var(--ink-900); }
.group-head .count {
  font-family: var(--font-num);
  font-size: var(--fs-sm);
  color: var(--ink-400);
  font-weight: 400;
  margin-left: 6px;
}
.more {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  border: 0;
  background: transparent;
  color: var(--brand-600);
  font-size: var(--fs-sm);
  font-weight: 600;
  cursor: pointer;
}
.more:hover { color: var(--accent-500); }

.rows { display: flex; flex-direction: column; gap: 12px; }
.row {
  display: flex;
  gap: 16px;
  padding: 12px;
  border-radius: var(--r-lg);
  background: var(--surface);
  border: 1px solid var(--line-soft);
  cursor: pointer;
  transition: transform var(--dur-fast) var(--ease), box-shadow var(--dur-fast), border-color var(--dur-fast);
}
.row:hover {
  transform: translateY(-2px);
  box-shadow: var(--sh-2);
  border-color: var(--brand-200);
}
.row-img {
  width: 132px;
  height: 92px;
  border-radius: var(--r-md);
  object-fit: cover;
  flex: 0 0 auto;
  background: var(--surface-2);
}
.row-main { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 5px; }
.row-title {
  font-size: var(--fs-md);
  font-weight: 700;
  color: var(--ink-900);
  line-height: 1.45;
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}
.row-sub {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-xs);
  color: var(--ink-400);
}
.row-desc {
  font-size: var(--fs-sm);
  color: var(--ink-500);
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.row-foot {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: var(--fs-xs);
  color: var(--ink-400);
  margin-top: auto;
}
.row-foot span { display: inline-flex; align-items: center; gap: 4px; }
.row-foot .author-hit { cursor: pointer; transition: color var(--dur-fast); }
.row-foot .author-hit:hover { color: var(--brand-600); }
.row-side {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  gap: 6px;
  flex: 0 0 auto;
}
.price { font-family: var(--font-num); font-size: var(--fs-lg); color: var(--accent-500); font-weight: 700; }
.price.free { font-family: var(--font-sans); font-size: var(--fs-sm); color: var(--brand-600); }

/* 目的地小卡 */
.dest-row {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 14px;
}
.dest-card {
  border-radius: var(--r-lg);
  overflow: hidden;
  background: var(--surface);
  border: 1px solid var(--line-soft);
  cursor: pointer;
  transition: transform var(--dur-fast) var(--ease), box-shadow var(--dur-fast);
}
.dest-card:hover { transform: translateY(-3px); box-shadow: var(--sh-2); }
.dest-card img { width: 100%; height: 120px; object-fit: cover; }
.dest-info { padding: 12px 14px 14px; }
.dest-info b { font-size: var(--fs-md); color: var(--ink-900); }
.dest-info span { display: block; font-size: var(--fs-xs); color: var(--ink-400); margin: 2px 0 6px; }
.dest-info p {
  font-size: var(--fs-xs);
  color: var(--ink-500);
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin: 0;
}

/* 高亮 */
:deep(mark) {
  background: var(--accent-100);
  color: var(--accent-600);
  padding: 0 2px;
  border-radius: 3px;
  font-weight: 700;
}

/* 空与初始态 */
.empty-block, .idle-block { padding: 30px 0 60px; }
.empty-tip { color: var(--ink-400); font-size: var(--fs-sm); margin-bottom: 14px; }
.empty-chips { display: flex; gap: 8px; justify-content: center; flex-wrap: wrap; }

@media (max-width: 640px) {
  .search-box { flex-direction: column; }
  .row { flex-direction: column; gap: 10px; }
  .row-img { width: 100%; height: 150px; }
  .row-side { flex-direction: row; align-items: center; justify-content: space-between; width: 100%; }
  .hint-label { min-width: 0; }
}
</style>
