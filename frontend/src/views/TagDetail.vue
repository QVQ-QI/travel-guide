<template>
  <div class="container">
    <template v-if="data">
      <!-- 标签抬头：深绿块 + 大号 # 标签名 -->
      <div class="tag-hero enter-anim">
        <div class="hero-text">
          <span class="hero-kicker">话题标签</span>
          <h1><span class="hash">#</span>{{ data.tagName }}</h1>
          <p class="hero-sub">
            共 <b>{{ data.total }}</b> 篇公开攻略
            <span v-if="data.related?.length"> · {{ data.related.length }} 个相关标签</span>
          </p>
        </div>
        <el-button class="ghost-btn" @click="$router.push('/guides')">
          <el-icon><ArrowLeft /></el-icon>全部攻略
        </el-button>
      </div>

      <div class="grid guide-grid" v-if="data.records.length">
        <article class="guide-card" v-for="g in data.records" :key="g.id" @click="$router.push('/guide/' + g.id)">
          <img class="guide-cover" :src="g.coverImage || defaultCover" @error="$event.target.src = defaultCover" :alt="g.title" />
          <div class="guide-body">
            <div class="guide-title">
              <span v-if="g.isTop" class="badge top">置顶</span>
              <span v-if="g.isEssence" class="badge essence">精选</span>
              {{ g.title }}
            </div>
            <div class="guide-summary">{{ g.summary }}</div>
            <div class="guide-meta">
              <span class="meta-item author-link" @click.stop="$router.push('/user/' + g.authorId)">
                <el-icon><User /></el-icon>{{ g.authorName }}
              </span>
              <span class="meta-item"><el-icon><View /></el-icon>{{ g.viewCount }}</span>
            </div>
          </div>
        </article>
      </div>
      <el-empty v-else description="这个话题下还没有公开的攻略，去写第一篇吧">
        <el-button type="primary" @click="$router.push('/guide/edit/0')">写攻略</el-button>
      </el-empty>

      <div class="pagination-wrap" v-if="data.total > data.size">
        <el-pagination
          background layout="prev,pager,next"
          :total="Number(data.total)" :page-size="Number(data.size)"
          v-model:current-page="current" @current-change="load"
        />
      </div>

      <!-- 相关标签：引导用户在话题之间横向跳转 -->
      <section class="related" v-if="data.related?.length">
        <h2 class="related-title">相关标签</h2>
        <div class="related-chips">
          <router-link v-for="t in data.related" :key="t.id" :to="'/tag/' + t.id" class="rel-chip">
            #{{ t.tagName }}<em>{{ t.guideCount }}</em>
          </router-link>
        </div>
      </section>
    </template>

    <el-skeleton v-else :rows="6" animated />
  </div>
</template>

<script setup>
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, User, View } from '@element-plus/icons-vue'
import { guideApi } from '../api'

const route = useRoute()
const router = useRouter()
const data = ref(null)
const current = ref(1)
const defaultCover = '/art/cover-default.svg'

async function load() {
  data.value = await guideApi.tagDetail(route.params.id, { current: current.value, size: 12 })
}
onMounted(load)
// 从相关标签点进来时路由参数变了但组件复用，必须重新拉一次
watch(() => route.params.id, () => {
  if (!route.params.id) return
  current.value = 1
  load()
})
</script>

<style scoped>
.tag-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding: 34px 38px;
  margin-bottom: 26px;
  border-radius: var(--r-xl);
  color: #fff;
  background:
    radial-gradient(circle at 88% 12%, rgba(255, 255, 255, .16), transparent 46%),
    linear-gradient(120deg, #0D6154 0%, #149A82 58%, #16B299 100%);
}
.hero-kicker {
  display: inline-block;
  font-size: var(--fs-xs);
  letter-spacing: .12em;
  text-transform: uppercase;
  opacity: .7;
  margin-bottom: 10px;
}
.tag-hero h1 {
  margin: 0 0 8px;
  font-size: clamp(26px, 3.4vw, 38px);
  font-weight: 800;
  line-height: 1.2;
  /* 全局 h1 是深墨绿，这里必须显式覆盖，否则压在深绿底上看不清 */
  color: #fff;
}
.hash { opacity: .45; margin-right: 4px; font-weight: 600; }
.hero-sub { margin: 0; font-size: var(--fs-sm); color: rgba(255, 255, 255, .78); }
.hero-sub b { font-family: var(--font-num); font-size: var(--fs-md); color: #fff; }
.ghost-btn {
  flex: none;
  background: rgba(255, 255, 255, .1);
  border-color: rgba(255, 255, 255, .32);
  color: #fff;
}
.ghost-btn:hover { background: rgba(255, 255, 255, .2); border-color: #fff; color: #fff; }

.pagination-wrap { display: flex; justify-content: center; margin-top: 32px; }

.related { margin-top: 38px; padding-top: 26px; border-top: 1px solid var(--line-soft); }
.related-title { font-size: var(--fs-md); margin: 0 0 14px; color: var(--ink-700); }
.related-chips { display: flex; flex-wrap: wrap; gap: 10px; }
.rel-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 7px 16px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--ink-600);
  font-size: var(--fs-sm);
  text-decoration: none;
  transition: all var(--dur-fast);
}
.rel-chip:hover { border-color: var(--brand-400); color: var(--brand-600); background: var(--brand-50); }
.rel-chip em { font-style: normal; font-size: 11px; color: var(--ink-400); font-family: var(--font-num); }

@media (max-width: 640px) {
  .tag-hero { flex-direction: column; align-items: flex-start; padding: 26px 22px; }
}
</style>
