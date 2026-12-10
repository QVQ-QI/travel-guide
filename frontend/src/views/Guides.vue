<template>
  <div class="container">
    <!-- 页面抬头 -->
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">旅游攻略</h1>
        <p class="page-sub">按目的地与分类筛选，找到适合你的下一段旅程</p>
      </div>
      <el-button v-if="store.isLogin()" type="primary" @click="$router.push('/guide/edit/0')">
        <el-icon><EditPen /></el-icon>写攻略
      </el-button>
    </div>

    <!-- 筛选面板 -->
    <div class="filter-panel enter-anim">
      <el-input v-model="keyword" placeholder="搜索标题" clearable style="width: 240px" @keyup.enter="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="categoryId" placeholder="全部分类" clearable style="width: 180px" @change="load">
        <template v-for="g in categoryTree" :key="g.id">
          <el-option-group v-if="g.kids.length" :label="g.categoryName">
            <el-option :label="g.categoryName + '（全部）'" :value="g.id" />
            <el-option v-for="c in g.kids" :key="c.id" :label="c.categoryName" :value="c.id" />
          </el-option-group>
          <el-option v-else :label="g.categoryName" :value="g.id" />
        </template>
      </el-select>
      <el-select v-model="destinationId" placeholder="全部目的地" clearable style="width: 170px" @change="load">
        <el-option v-for="d in destinations" :key="d.id" :label="d.name" :value="d.id" />
      </el-select>
      <el-button type="primary" @click="load">搜索</el-button>
    </div>

    <!-- 标签快捷筛选：只展示已有攻略的标签，空标签留在编辑页可选 -->
    <div class="tag-filter enter-anim" v-if="usedTags.length">
      <span class="tag-filter-label">标签</span>
      <button class="tag-chip" :class="{ on: !tagId }" @click="pickTag(null)">全部</button>
      <button
        v-for="t in usedTags" :key="t.id"
        class="tag-chip" :class="{ on: tagId === t.id }"
        @click="pickTag(t.id)"
      >{{ t.tagName }}<em>{{ t.guideCount }}</em></button>
    </div>

    <!-- 结果条 -->
    <div class="result-bar" v-if="guides.length">
      <span>共 <b>{{ total }}</b> 篇攻略</span>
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
    <el-empty v-else description="没有找到符合条件的攻略，换个条件试试" />

    <div class="pagination-wrap" v-if="total > size">
      <el-pagination background layout="prev,pager,next" :total="total" :page-size="size" v-model:current-page="current" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { guideApi, resourceApi } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const store = useUserStore()
const keyword = ref(route.query.keyword || '')
const categoryId = ref(null)
const destinationId = ref(route.query.destinationId || null)
const tagId = ref(route.query.tagId ? Number(route.query.tagId) : null)
const guides = ref([])
const categories = ref([])
const destinations = ref([])
const tags = ref([])
const current = ref(1)
const size = 12
const total = ref(0)
const defaultCover = '/art/cover-default.svg'
// 没人用的标签点了只会得到空列表，筛选项里先剔掉
const usedTags = computed(() => tags.value.filter(t => t.guideCount > 0))
// 分类两级：有子分类的渲染成分组，没有子分类的直接平铺，避免组名与唯一选项重复
const categoryTree = computed(() => {
  const all = categories.value
  return all.filter(c => !c.parentId).map(r => ({ ...r, kids: all.filter(c => c.parentId === r.id) }))
})

async function load() {
  const data = await guideApi.list({
    current: current.value,
    size,
    keyword: keyword.value,
    categoryId: categoryId.value,
    destinationId: destinationId.value,
    tagId: tagId.value,
  })
  guides.value = data.records
  total.value = data.total
}

function pickTag(id) {
  tagId.value = tagId.value === id ? null : id
  current.value = 1
  load()
}

onMounted(async () => {
  categories.value = await guideApi.categories()
  destinations.value = await resourceApi.destinations()
  tags.value = await guideApi.tags()
  load()
})
watch(() => route.query, q => {
  keyword.value = q.keyword || ''
  destinationId.value = q.destinationId || null
  tagId.value = q.tagId ? Number(q.tagId) : null
  load()
})
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 24px;
}
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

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
.tag-filter {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin: -8px 0 20px;
}
.tag-filter-label { font-size: var(--fs-sm); color: var(--ink-400); margin-right: 2px; }
.tag-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--ink-500);
  font-size: var(--fs-sm);
  padding: 5px 14px;
  border-radius: 999px;
  cursor: pointer;
  transition: all var(--dur-fast);
}
.tag-chip:hover { border-color: var(--brand-300); color: var(--brand-600); }
.tag-chip.on { background: var(--brand-600); border-color: var(--brand-600); color: #fff; font-weight: 600; }
.tag-chip em {
  font-style: normal;
  font-size: 11px;
  opacity: .7;
  font-family: var(--font-num);
}

.result-bar {
  font-size: var(--fs-sm);
  color: var(--ink-400);
  margin-bottom: 14px;
}
.result-bar b { color: var(--brand-600); font-family: var(--font-num); font-size: var(--fs-md); }
.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

@media (max-width: 640px) {
  .page-head { flex-direction: column; gap: 14px; }
  .filter-panel > * { width: 100% !important; }
}
</style>
