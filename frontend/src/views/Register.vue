<template>
  <div class="auth-page">
    <aside class="auth-showcase">
      <router-link to="/" class="showcase-logo">漫游<span>·</span>攻略</router-link>
      <div class="showcase-copy">
        <h2>你的故事，<br />也值得被更多人看见。</h2>
        <p>写下旅途中的风景与心得<br />加入热爱旅行的分享社区。</p>
      </div>
      <div class="showcase-art" aria-hidden="true">
        <img :src="showcaseArt" alt="" @error="onShowcaseError" />
      </div>
      <div class="showcase-foot">Spring Boot + Vue · 毕业设计作品</div>
    </aside>

    <main class="auth-panel">
      <div class="auth-card enter-anim">
        <div class="auth-head">
          <h1>创建账号</h1>
          <p>填写基本信息，开启你的分享之旅</p>
        </div>

        <el-form :model="form" label-position="top" size="large">
          <el-form-item label="账号">
            <el-input v-model="form.username" placeholder="3-30 位字符">
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" placeholder="6-30 位" show-password>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" placeholder="选填，让别人更容易记住你" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" placeholder="11 位手机号">
              <template #prefix><el-icon><Iphone /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" placeholder="选填">
              <template #prefix><el-icon><Message /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" class="submit-btn" @click="doRegister" :loading="loading">注册</el-button>
          </el-form-item>
        </el-form>

        <div class="auth-switch">
          已有账号？<router-link to="/login">去登录</router-link>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { auth } from '../api'

const router = useRouter()
const form = ref({ username: '', password: '', nickname: '', phone: '', email: '' })
const loading = ref(false)
const showcaseArt = '/uploads/spot-xihu.jpg'
const showcaseFallback = '/art/dest-lake.svg'
function onShowcaseError(e) {
  if (e.target.dataset.fallback) return
  e.target.dataset.fallback = '1'
  e.target.src = showcaseFallback
}

async function doRegister() {
  if (!form.value.username || !form.value.password || !form.value.phone)
    return ElMessage.warning('请填写必填项')
  loading.value = true
  try {
    await auth.register(form.value)
    ElMessage.success('注册成功，请登录')
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { display: flex; min-height: 100vh; }
.auth-showcase {
  position: relative; width: 46%; min-height: 100vh;
  background: linear-gradient(150deg, #16B299 0%, #0D6154 55%, #0B4F45 100%);
  color: #fff; padding: 40px 52px; display: flex; flex-direction: column; overflow: hidden;
}
.showcase-logo { font-size: 22px; font-weight: 800; position: relative; z-index: 2; }
.showcase-logo span { color: var(--accent-400); }
.showcase-copy { margin-top: 12vh; position: relative; z-index: 2; }
.showcase-copy h2 { color: #fff; font-size: clamp(28px, 3vw, 42px); line-height: 1.4; margin-bottom: 22px; }
.showcase-copy p { color: rgba(255,255,255,.75); line-height: 2; font-size: var(--fs-md); }
.showcase-art { position: absolute; left: 0; right: 0; bottom: 0; height: 48%; display: flex; align-items: flex-end; }
.showcase-art img {
  width: 100%; height: 100%; object-fit: cover; object-position: bottom;
  -webkit-mask-image: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,.4) 30%, #000 65%);
  mask-image: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,.4) 30%, #000 65%);
}
.showcase-foot { position: relative; z-index: 2; margin-top: auto; font-size: var(--fs-xs); color: rgba(255,255,255,.5); }

.auth-panel { flex: 1; display: flex; align-items: center; justify-content: center; padding: 40px 24px; background: var(--bg); }
.auth-card { width: min(440px, 100%); }
.auth-head { margin-bottom: 24px; }
.auth-head h1 { font-size: var(--fs-3xl); margin-bottom: 8px; }
.auth-head p { color: var(--ink-400); font-size: var(--fs-sm); }
.submit-btn { width: 100%; height: 46px; font-size: var(--fs-md); }
.auth-switch { text-align: center; color: var(--ink-500); font-size: var(--fs-sm); margin-top: 4px; }
.auth-switch a { color: var(--brand-600); font-weight: 700; }
:deep(.el-form-item__label) { font-weight: 600; color: var(--ink-700); }

@media (max-width: 860px) { .auth-showcase { display: none; } }
</style>
