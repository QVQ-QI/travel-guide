<template>
  <div class="notfound">
    <div class="nf-art" aria-hidden="true">
      <span class="num">4</span>
      <span class="compass"><el-icon><Compass /></el-icon></span>
      <span class="num">4</span>
    </div>

    <h1>这条路走不通了</h1>
    <p>你访问的页面不存在，可能已经搬家或被删除。</p>

    <div class="nf-actions">
      <el-button type="primary" size="large" @click="$router.push('/')">回到首页</el-button>
      <el-button size="large" @click="$router.push('/spots')">浏览景点</el-button>
    </div>

    <div class="nf-search">
      <span>或者直接搜一下</span>
      <div class="nf-input">
        <el-input v-model="kw" placeholder="搜索景点、攻略或目的地" @keyup.enter="go">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="go">搜索</el-button>
      </div>
    </div>

    <div class="nf-links">
      <router-link to="/guides">攻略广场</router-link>
      <span>·</span>
      <router-link to="/spots">景点门票</router-link>
      <span>·</span>
      <router-link to="/profile">个人中心</router-link>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const kw = ref('')
function go() {
  const q = kw.value.trim()
  router.push(q ? { path: '/search', query: { keyword: q } } : '/search')
}
</script>

<style scoped>
.notfound {
  width: min(92%, 720px);
  margin: 0 auto;
  padding: 72px 0 90px;
  text-align: center;
  min-height: calc(100vh - 340px);
}
.nf-art {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-bottom: 18px;
}
.nf-art .num {
  font-family: var(--font-num);
  font-size: 116px;
  font-weight: 800;
  line-height: 1;
  color: var(--brand-700);
  letter-spacing: -4px;
}
.nf-art .compass {
  width: 92px;
  height: 92px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 44px;
  color: #fff;
  background: linear-gradient(135deg, var(--accent-500), var(--accent-600));
  box-shadow: 0 12px 30px rgba(18, 183, 156, 0.32);
  animation: spin 9s linear infinite;
}
@keyframes spin {
  0% { transform: rotate(-12deg); }
  50% { transform: rotate(12deg); }
  100% { transform: rotate(-12deg); }
}
.notfound h1 { font-size: var(--fs-2xl); color: var(--ink-900); margin-bottom: 10px; }
.notfound > p { color: var(--ink-400); font-size: var(--fs-base); margin-bottom: 28px; }

.nf-actions { display: flex; gap: 12px; justify-content: center; margin-bottom: 40px; }
.nf-actions :deep(.el-button--primary) {
  --el-button-bg-color: var(--brand-600);
  --el-button-border-color: var(--brand-600);
  --el-button-hover-bg-color: var(--brand-700);
  --el-button-hover-border-color: var(--brand-700);
  padding: 0 30px;
}

.nf-search {
  padding: 22px 24px;
  background: var(--surface);
  border: 1px solid var(--line-soft);
  border-radius: var(--r-lg);
  box-shadow: var(--sh-1);
  margin-bottom: 28px;
}
.nf-search > span { display: block; font-size: var(--fs-sm); color: var(--ink-400); margin-bottom: 12px; }
.nf-input { display: flex; gap: 10px; max-width: 460px; margin: 0 auto; }

.nf-links { display: flex; gap: 10px; justify-content: center; font-size: var(--fs-sm); color: var(--ink-400); }
.nf-links a { color: var(--brand-600); font-weight: 600; }
.nf-links a:hover { color: var(--accent-500); }

@media (max-width: 640px) {
  .notfound { padding: 44px 0 60px; }
  .nf-art .num { font-size: 76px; }
  .nf-art .compass { width: 66px; height: 66px; font-size: 32px; }
  .nf-actions { flex-direction: column; }
  .nf-input { flex-direction: column; }
}
</style>
