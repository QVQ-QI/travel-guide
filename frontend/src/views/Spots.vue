<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">景点与目的地</h1>
      <p class="page-sub">发现值得停留的风景，门票一键预订</p>
    </div>

    <!-- 目的地快捷筛选：点城市筛景点，选中后可跳该城市聚合页 -->
    <div class="dest-strip enter-anim" v-if="destinations.length">
      <span class="strip-label">目的地</span>
      <button class="strip-chip" :class="{ active: !destinationId }" @click="pickDest(null)">全部</button>
      <button
        v-for="d in destinations"
        :key="d.id"
        class="strip-chip"
        :class="{ active: Number(destinationId) === d.id }"
        @click="pickDest(d.id)"
      >
        {{ d.name }}
      </button>
      <router-link v-if="currentDest" class="strip-link" :to="'/destination/' + currentDest.id">
        看{{ currentDest.name }}目的地详情 <el-icon><ArrowRight /></el-icon>
      </router-link>
    </div>

    <div class="filter-panel enter-anim">
      <el-input v-model="keyword" placeholder="搜索景点" clearable style="width: 220px" @keyup.enter="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="destinationId" placeholder="全部目的地" clearable style="width: 170px" @change="load">
        <el-option v-for="d in destinations" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
      <el-select v-model="sort" placeholder="默认排序" clearable style="width: 150px" @change="load">
        <el-option label="评分最高" value="rating" />
        <el-option label="最热门" value="hot" />
      </el-select>
      <el-button type="primary" @click="load">搜索</el-button>
    </div>

    <div class="grid spot-grid" v-if="spots.length">
      <article class="spot-card" v-for="s in spots" :key="s.id" @click="$router.push('/spot/' + s.id)">
        <img class="spot-cover" :src="spotImage(s)" :alt="s.name + '风景'" @error="$event.target.src = '/art/dest-mountain.svg'" />
        <div class="spot-body">
          <h3 class="spot-name">{{ s.name }}</h3>
          <div class="spot-address"><el-icon><Location /></el-icon>{{ s.address }}</div>
          <div class="spot-footer">
            <span class="price" :class="{ free: !(s.ticketPrice != null && Number(s.ticketPrice) > 0) }">
              <template v-if="s.ticketPrice != null && Number(s.ticketPrice) > 0">¥{{ s.ticketPrice }}</template>
              <template v-else>免费</template>
            </span>
            <span class="rate-line">
              <template v-if="s.reviewCount">
                <el-rate :model-value="Number(s.rating) || 0" disabled allow-half size="small" />
                <em>{{ s.rating }}</em>
              </template>
              <em v-else class="no-rate">暂无评价</em>
            </span>
          </div>
        </div>
      </article>
    </div>
    <el-empty v-else description="暂无景点，换个条件试试" />

    <div class="pagination-wrap" v-if="total > size">
      <el-pagination background layout="prev,pager,next" :total="total" :page-size="size" v-model:current-page="current" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { resourceApi } from '../api'

const route = useRoute()
const keyword = ref('')
const destinationId = ref(route.query.destinationId || null)
const sort = ref('')
const spots = ref([])
const destinations = ref([])
const current = ref(1)
const size = 12
const total = ref(0)

const spotArt = [
  '/art/dest-mountain.svg',
  '/art/dest-lake.svg',
  '/art/dest-town.svg',
  '/art/dest-coast.svg',
  '/art/dest-forest.svg',
]
// 优先使用景点封面，缺失时按 id 回落到内置矢量插画
const spotImage = (s) => s.coverImage || spotArt[(s.id || 0) % spotArt.length]

// 当前选中的目的地对象，用于给出「去目的地聚合页」的入口
const currentDest = computed(() => destinations.value.find(d => d.id === Number(destinationId.value)))

function pickDest(id) {
  destinationId.value = id
  current.value = 1
  load()
}

async function load() {
  const data = await resourceApi.spots({
    current: current.value,
    size,
    keyword: keyword.value,
    destinationId: destinationId.value,
    sort: sort.value,
  })
  spots.value = data.records
  total.value = data.total
}
onMounted(async () => {
  // 使用公开的目的地接口，避免未登录访问景点页时触发 403
  destinations.value = await resourceApi.destinations()
  load()
})
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

/* 目的地快捷筛选条 */
.dest-strip {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 16px;
}
.strip-label { font-size: var(--fs-sm); color: var(--ink-400); margin-right: 2px; }
.strip-chip {
  padding: 6px 16px;
  border-radius: var(--r-pill);
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--ink-500);
  font-size: var(--fs-sm);
  cursor: pointer;
  transition: all var(--dur-fast);
}
.strip-chip:hover { border-color: var(--brand-200); color: var(--brand-700); }
.strip-chip.active {
  background: var(--brand-700);
  border-color: var(--brand-700);
  color: #fff;
  font-weight: 600;
}
.strip-link {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-left: 6px;
  font-size: var(--fs-sm);
  font-weight: 600;
  color: var(--accent-500);
}
.strip-link:hover { color: var(--accent-600); }

.filter-panel {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
  background: var(--surface);
  border: 1px solid var(--line-soft);
  border-radius: var(--r-lg);
  padding: 16px 18px;
  box-shadow: var(--sh-1);
  margin-bottom: 22px;
}
.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

.spot-body { padding: 14px 16px 16px; }
.spot-name { font-size: var(--fs-md); margin-bottom: 6px; }
.spot-address {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--ink-400);
  font-size: var(--fs-xs);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.spot-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 12px;
}
/* 0 元票价不写「¥免费」，换成小号绿色「免费」 */
.price.free {
  font-family: var(--font-sans);
  font-size: var(--fs-sm);
  font-weight: 600;
  color: var(--brand-600);
}
.rate-line { display: inline-flex; align-items: center; gap: 5px; }
.rate-line :deep(.el-rate__icon) { font-size: 14px; margin-right: 1px; }
.rate-line em {
  font-style: normal; font-size: var(--fs-xs); font-weight: 700;
  color: var(--accent-600); font-family: var(--font-num);
}
.rate-line em.no-rate { font-weight: 400; color: var(--ink-400); font-family: var(--font-sans); }

@media (max-width: 640px) {
  .filter-panel > * { width: 100% !important; }
}
</style>
