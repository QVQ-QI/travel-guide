<template>
  <div class="container">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">旅行标签</h1>
        <p class="page-sub">按兴趣标签探索攻略，找到志同道合的旅行灵感</p>
      </div>
    </div>

    <div class="tag-grid" v-if="list.length">
      <div
        v-for="(t, i) in list"
        :key="t.id"
        class="tag-card enter-anim"
        :class="'d' + (i % 4 + 1)"
        @click="$router.push('/tag/' + t.id)"
      >
        <div class="tag-symbol" :style="{ background: tagColor(i) }">{{ t.tagName.charAt(0) }}</div>
        <div class="tag-body">
          <div class="tag-name">{{ t.tagName }}</div>
          <div class="tag-count"><el-icon><Reading /></el-icon>{{ t.guideCount || 0 }} 篇攻略</div>
        </div>
        <el-icon class="tag-arrow"><ArrowRight /></el-icon>
      </div>
    </div>
    <el-empty v-else description="暂无标签" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { guideApi } from '../api'

const list = ref([])

// 一组柔和渐变色，按索引轮换给标签首字上色
const palette = [
  'linear-gradient(135deg, #16B299, #0F7A68)',
  'linear-gradient(135deg, #45C7AD, #149A82)',
  'linear-gradient(135deg, #E0A030, #C77E1E)',
  'linear-gradient(135deg, #D9675A, #B84E43)',
  'linear-gradient(135deg, #5C9BD9, #3E77B4)',
  'linear-gradient(135deg, #8E7CC3, #6C5AA8)',
]
const tagColor = i => palette[i % palette.length]

onMounted(async () => {
  try {
    const data = await guideApi.tags()
    list.value = data || []
  } catch (e) { /* 失败时展示空状态 */ }
})
</script>

<style scoped>
.tag-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 16px;
}
.tag-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 18px;
  background: var(--surface);
  border: 1px solid var(--line-soft);
  border-radius: var(--r-lg);
  cursor: pointer;
  box-shadow: var(--sh-1);
  transition: transform var(--dur) var(--ease), box-shadow var(--dur) var(--ease);
}
.tag-card:hover { transform: translateY(-4px); box-shadow: var(--sh-3); }
.tag-symbol {
  width: 46px; height: 46px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  color: #fff;
  font-size: 20px;
  font-weight: 800;
}
.tag-body { flex: 1; min-width: 0; }
.tag-name {
  font-size: var(--fs-md);
  font-weight: 700;
  color: var(--ink-900);
}
.tag-count {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: var(--fs-xs);
  color: var(--ink-400);
  margin-top: 4px;
}
.tag-arrow { color: var(--ink-400); font-size: 16px; transition: color var(--dur-fast), transform var(--dur-fast); }
.tag-card:hover .tag-arrow { color: var(--brand-600); transform: translateX(3px); }
</style>
