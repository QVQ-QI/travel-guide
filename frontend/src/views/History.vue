<template>
  <div class="container">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">浏览足迹</h1>
        <p class="page-sub">看过的攻略和景点会留在这里，同一条内容重复打开只更新最近时间</p>
      </div>
      <el-button v-if="list.length" plain @click="clearAll">
        <el-icon><Delete /></el-icon>清空足迹
      </el-button>
    </div>

    <div class="status-tabs enter-anim">
      <el-radio-group v-model="type" @change="load">
        <el-radio-button :value="null">全部 {{ counts.all }}</el-radio-button>
        <el-radio-button :value="1">攻略 {{ counts.guide }}</el-radio-button>
        <el-radio-button :value="2">景点 {{ counts.spot }}</el-radio-button>
      </el-radio-group>
      <span class="total-tip" v-if="list.length">共 {{ total }} 条</span>
    </div>

    <!-- 按天分组，读起来像一本翻阅记录 -->
    <div v-if="groups.length" class="hist-list">
      <section v-for="g in groups" :key="g.date" class="hist-group enter-anim">
        <div class="group-head">
          <span class="group-label">{{ g.label }}</span>
          <span class="group-date">{{ g.date }}</span>
          <span class="group-count">{{ g.items.length }} 条</span>
        </div>

        <div class="card hist-card">
          <article
            v-for="it in g.items"
            :key="it.id"
            :class="['hist-row', { disabled: !it.available }]"
            @click="go(it)"
          >
            <img
              class="hist-cover"
              :src="it.coverImage || '/art/cover-default.svg'"
              @error="$event.target.src = '/art/cover-default.svg'"
              :alt="it.title"
            />
            <div class="hist-body">
              <div class="hist-title-row">
                <span class="hist-type">{{ it.targetType === 1 ? '攻略' : '景点' }}</span>
                <span class="hist-title">{{ it.title }}</span>
                <span v-if="!it.available" class="gone-chip">已下架</span>
              </div>
              <div class="hist-summary">{{ it.summary || '暂无简介' }}</div>
              <div class="hist-meta">
                <span v-if="it.authorName">{{ it.authorName }}</span>
                <span class="dot" v-if="it.authorName"></span>
                <span>{{ it.visitCount > 1 ? `看过 ${it.visitCount} 次` : '看过 1 次' }}</span>
                <span class="dot"></span>
                <span>{{ time(it.visitTime) }}</span>
              </div>
            </div>
            <el-button
              class="hist-del"
              text size="small"
              @click.stop="removeOne(it)"
            >
              <el-icon><Close /></el-icon>
            </el-button>
          </article>
        </div>
      </section>

      <div class="pager" v-if="total > size">
        <el-pagination
          background
          layout="prev,pager,next"
          :total="total"
          :page-size="size"
          v-model:current-page="current"
          @current-change="load"
        />
      </div>
    </div>

    <el-empty v-else :description="type ? '这个分类下还没有浏览记录' : '还没有浏览记录，去逛逛吧'">
      <el-button type="primary" @click="$router.push(type === 2 ? '/spots' : '/guides')">去逛逛</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { historyApi } from '../api'

const router = useRouter()
const type = ref(null)
const list = ref([])
const all = ref([])
const total = ref(0)
const current = ref(1)
const size = 50

const counts = computed(() => ({
  all: all.value.length,
  guide: all.value.filter(x => x.targetType === 1).length,
  spot: all.value.filter(x => x.targetType === 2).length,
}))

const groups = computed(() => {
  const map = new Map()
  for (const it of list.value) {
    const d = String(it.visitTime).slice(0, 10)
    if (!map.has(d)) map.set(d, [])
    map.get(d).push(it)
  }
  return [...map.entries()].map(([date, items]) => ({ date, label: labelOf(date), items }))
})

const pad = n => String(n).padStart(2, '0')
const dayStr = d => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`

// 「今天/昨天/前天」比冷冰冰的日期更像足迹
function labelOf(date) {
  const now = new Date()
  const today = dayStr(now)
  const y = new Date(now); y.setDate(now.getDate() - 1)
  const b = new Date(now); b.setDate(now.getDate() - 2)
  if (date === today) return '今天'
  if (date === dayStr(y)) return '昨天'
  if (date === dayStr(b)) return '前天'
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][new Date(date + 'T00:00:00').getDay()]
  return week + ' · ' + date.slice(5).replace('-', '/')
}

const time = v => (v ? String(v).replace('T', ' ').slice(11, 16) : '')

async function load() {
  total.value = 0
  // 统计需要全量：Tab 用两条轻量请求，避免每次切换都等大列表
  const [page, allData] = await Promise.all([
    historyApi.list({ current: current.value, size, targetType: type.value ?? undefined }),
    historyApi.list({ current: 1, size: 200 }),
  ])
  list.value = page.records || []
  total.value = page.total || 0
  all.value = allData.records || []
}

function go(it) {
  if (!it.available) {
    ElMessage.warning(it.targetType === 1 ? '该攻略已下架，暂时无法查看' : '该内容已失效')
    return
  }
  router.push(it.targetType === 1 ? '/guide/' + it.targetId : '/spot/' + it.targetId)
}

async function removeOne(it) {
  try {
    await historyApi.remove(it.id)
    ElMessage.success('已从足迹中移除')
    if (current.value > 1 && list.value.length === 1) current.value -= 1
    load()
  } catch { /* 失败提示由拦截器统一处理 */ }
}

async function clearAll() {
  try {
    await ElMessageBox.confirm(
      type.value ? '确定清空这个分类下的全部足迹吗？' : '确定清空全部浏览足迹吗？清空后无法恢复。',
      '清空足迹',
      { type: 'warning', confirmButtonText: '清空', cancelButtonText: '取消' }
    )
  } catch { return }
  const n = await historyApi.clear(type.value ?? undefined)
  ElMessage.success(`已清空 ${n} 条足迹`)
  current.value = 1
  load()
}

onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 24px; display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }
.status-tabs { margin-bottom: 22px; display: flex; align-items: center; gap: 14px; }
.total-tip { font-size: var(--fs-sm); color: var(--ink-400); }

.hist-group { margin-bottom: 22px; }
.group-head { display: flex; align-items: baseline; gap: 10px; margin-bottom: 10px; padding-left: 4px; }
.group-label { font-size: var(--fs-md); font-weight: 700; color: var(--ink-800); }
.group-date { font-size: var(--fs-xs); color: var(--ink-300); font-variant-numeric: tabular-nums; }
.group-count { margin-left: auto; font-size: var(--fs-xs); color: var(--ink-400); }

.hist-card { padding: 4px 8px; }
.hist-row {
  display: flex; align-items: center; gap: 14px;
  padding: 12px 10px; border-radius: var(--r-md);
  cursor: pointer; position: relative;
  transition: background var(--dur-fast);
}
.hist-row + .hist-row { border-top: 1px solid var(--line-soft); }
.hist-row:hover { background: var(--surface-2); }
.hist-row.disabled { opacity: .6; cursor: default; }
.hist-row.disabled .hist-cover { filter: grayscale(.7); }

.hist-cover {
  width: 104px; height: 72px; flex: none;
  object-fit: cover; border-radius: var(--r-md);
  background: var(--brand-100);
}
.hist-body { flex: 1; min-width: 0; }
.hist-title-row { display: flex; align-items: center; gap: 8px; min-width: 0; }
.hist-type {
  flex: none; font-size: 11px; font-weight: 700;
  color: var(--brand-700); background: var(--brand-50);
  padding: 2px 8px; border-radius: var(--r-pill);
}
.hist-title {
  font-size: var(--fs-base); font-weight: 700; color: var(--ink-900);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.gone-chip {
  flex: none; font-size: 11px; font-weight: 600;
  color: #fff; background: rgba(30, 41, 38, .7);
  padding: 2px 8px; border-radius: var(--r-pill);
}
.hist-summary {
  margin-top: 5px; font-size: var(--fs-sm); color: var(--ink-400);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.hist-meta {
  margin-top: 7px; display: flex; align-items: center; gap: 7px;
  font-size: var(--fs-xs); color: var(--ink-400);
}
.hist-meta .dot { width: 3px; height: 3px; border-radius: 50%; background: var(--ink-300); }

/* 删除按钮压住右侧，hover 才显形，平时不打断阅读 */
.hist-del {
  flex: none; color: var(--ink-300); opacity: 0;
  transition: opacity var(--dur-fast), color var(--dur-fast);
}
.hist-row:hover .hist-del { opacity: 1; }
.hist-del:hover { color: var(--danger); background: transparent; }

.pager { display: flex; justify-content: center; margin-top: 26px; }

@media (max-width: 640px) {
  .page-head { flex-direction: column; }
  .hist-cover { width: 78px; height: 58px; }
  .hist-del { opacity: 1; }
  .hist-summary { display: none; }
}
</style>
