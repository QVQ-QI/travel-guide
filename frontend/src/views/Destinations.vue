<template>
  <div class="container">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">热门目的地</h1>
        <p class="page-sub">从心仪的城市出发，规划你的下一段旅程</p>
      </div>
    </div>

    <div class="dest-grid" v-if="list.length">
      <div
        v-for="(d, i) in list"
        :key="d.id"
        class="dest-card enter-anim"
        :class="'d' + (i % 4 + 1)"
        @click="$router.push('/destination/' + d.id)"
      >
        <img class="dest-cover" :src="destImage(d, i)" :alt="d.name + '风景'" @error="$event.target.src = destArt[i % destArt.length]" />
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
    <el-empty v-else description="暂无目的地" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { resourceApi } from '../api'

const list = ref([])
const destArt = [
  '/art/dest-mountain.svg',
  '/art/dest-lake.svg',
  '/art/dest-town.svg',
  '/art/dest-coast.svg',
  '/art/dest-forest.svg',
]
const destImage = (d, i) => d.coverImage || destArt[i % destArt.length]

onMounted(async () => {
  try {
    const data = await resourceApi.destinations()
    list.value = data || []
  } catch (e) { /* 失败时展示空状态 */ }
})
</script>

<style scoped>
.dest-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(268px, 1fr));
  gap: 18px;
}
.dest-card {
  position: relative;
  height: 190px;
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
</style>
