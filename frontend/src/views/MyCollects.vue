<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">我的收藏</h1>
      <p class="page-sub">把喜欢的内容留在自己的清单里</p>
    </div>

    <div class="status-tabs enter-anim">
      <el-radio-group v-model="type" @change="load">
        <el-radio-button :value="null">全部</el-radio-button>
        <el-radio-button :value="1">攻略</el-radio-button>
        <el-radio-button :value="2">景点</el-radio-button>
      </el-radio-group>
    </div>

    <div class="grid guide-grid" v-if="list.length">
      <article class="guide-card" v-for="it in list" :key="it.id" @click="go(it)">
        <div class="cover-wrap">
          <img class="guide-cover" :src="it.coverImage || '/art/cover-default.svg'" @error="$event.target.src = '/art/cover-default.svg'" :alt="it.title" />
          <span class="type-chip">{{ it.targetType === 1 ? '攻略' : '景点' }}</span>
        </div>
        <div class="guide-body">
          <div class="guide-title">{{ it.title }}</div>
          <div class="guide-summary">{{ it.summary }}</div>
        </div>
      </article>
    </div>
    <el-empty v-else description="还没有收藏，去发现喜欢的内容吧">
      <el-button type="primary" @click="$router.push('/guides')">逛逛攻略</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { guideApi } from '../api'

const router = useRouter()
const type = ref(null)
const list = ref([])

async function load() { list.value = await guideApi.myCollects(type.value) }
function go(it) {
  router.push(it.targetType === 1 ? '/guide/' + it.targetId : '/spot/' + it.targetId)
}
onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }
.status-tabs { margin-bottom: 22px; }

.cover-wrap { position: relative; }
.type-chip {
  position: absolute; right: 10px; top: 10px;
  background: rgba(255,255,255,.94);
  color: var(--brand-700);
  font-size: var(--fs-xs); font-weight: 700;
  padding: 3px 11px; border-radius: var(--r-pill);
  box-shadow: var(--sh-1);
}
</style>
