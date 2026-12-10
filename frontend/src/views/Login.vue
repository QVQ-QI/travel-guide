<template>
  <div class="auth-page">
    <!-- 左侧品牌叙事 -->
    <aside class="auth-showcase">
      <router-link to="/" class="showcase-logo">漫游<span>·</span>攻略</router-link>
      <div class="showcase-copy">
        <h2>世界很大，<br />听听走过的人怎么说。</h2>
        <p>真实攻略 · 目的地指南 · 门票预订<br />把每一次出发，都变成值得记住的故事。</p>
      </div>
      <div class="showcase-art" aria-hidden="true">
        <img :src="showcaseArt" alt="" @error="onShowcaseError" />
      </div>
      <div class="showcase-foot">Spring Boot + Vue · 毕业设计作品</div>
    </aside>

    <!-- 右侧表单 -->
    <main class="auth-panel">
      <div class="auth-card enter-anim">
        <div class="auth-head">
          <h1>欢迎回来</h1>
          <p>登录后继续你的旅程</p>
        </div>

        <el-form :model="form" size="large" @keyup.enter="doLogin">
          <el-form-item>
            <el-input v-model="form.username" placeholder="账号" clearable>
              <template #prefix><el-icon><User /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <el-input v-model="form.password" type="password" placeholder="密码" show-password>
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>
          <el-form-item>
            <div class="captcha-row">
              <el-input v-model="form.captcha" placeholder="验证码" />
              <img :src="captchaImg" @click="loadCaptcha" class="captcha-img" title="点击刷新" alt="验证码" />
            </div>
          </el-form-item>
          <el-form-item>
            <el-checkbox v-model="form.remember">记住登录状态（24小时）</el-checkbox>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" class="submit-btn" @click="doLogin" :loading="loading">登录</el-button>
          </el-form-item>
        </el-form>

        <div class="auth-switch">
          还没有账号？<router-link to="/register">立即注册</router-link>
        </div>

        <div class="demo-tip">
          <div class="demo-tip-title">演示账号</div>
          <div><span>管理员</span><code>admin / 123456</code></div>
          <div><span>普通用户</span><code>demo / 123456</code></div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { auth } from '../api'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const form = ref({ username: '', password: '', captcha: '', remember: true })
const captchaImg = ref('')
const loading = ref(false)
const showcaseArt = '/uploads/dest-hangzhou.jpg'
const showcaseFallback = '/art/hero-mountains.svg'
function onShowcaseError(e) {
  if (e.target.dataset.fallback) return
  e.target.dataset.fallback = '1'
  e.target.src = showcaseFallback
}

async function loadCaptcha() {
  const data = await auth.captcha()
  captchaImg.value = data.image
}
async function doLogin() {
  if (!form.value.username || !form.value.password) return ElMessage.warning('请输入账号密码')
  loading.value = true
  try {
    const data = await auth.login(form.value)
    store.login(data)
    ElMessage.success('登录成功')
    router.push(route.query.redirect || '/')
  } catch (e) {
    loadCaptcha()
  } finally {
    loading.value = false
  }
}
onMounted(loadCaptcha)
</script>

<style scoped>
.auth-page { display: flex; min-height: 100vh; }

/* 左侧品牌区 */
.auth-showcase {
  position: relative;
  width: 46%;
  min-height: 100vh;
  background: linear-gradient(150deg, #16B299 0%, #0D6154 55%, #0B4F45 100%);
  color: #fff;
  padding: 40px 52px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.showcase-logo { font-size: 22px; font-weight: 800; position: relative; z-index: 2; }
.showcase-logo span { color: var(--accent-400); }
.showcase-copy { margin-top: 12vh; position: relative; z-index: 2; }
.showcase-copy h2 { color: #fff; font-size: clamp(28px, 3vw, 42px); line-height: 1.4; margin-bottom: 22px; }
.showcase-copy p { color: rgba(255,255,255,.75); line-height: 2; font-size: var(--fs-md); }
.showcase-art {
  position: absolute; left: 0; right: 0; bottom: 0; height: 48%;
  display: flex; align-items: flex-end;
}
.showcase-art img {
  width: 100%; height: 100%; object-fit: cover; object-position: bottom;
  -webkit-mask-image: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,.4) 30%, #000 65%);
  mask-image: linear-gradient(to bottom, transparent 0%, rgba(0,0,0,.4) 30%, #000 65%);
}
.showcase-foot { position: relative; z-index: 2; margin-top: auto; font-size: var(--fs-xs); color: rgba(255,255,255,.5); }

/* 右侧表单区 */
.auth-panel {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background: var(--bg);
}
.auth-card { width: min(420px, 100%); }
.auth-head { margin-bottom: 30px; }
.auth-head h1 { font-size: var(--fs-3xl); margin-bottom: 8px; }
.auth-head p { color: var(--ink-400); font-size: var(--fs-sm); }

.captcha-row { display: flex; gap: 10px; width: 100%; }
.captcha-row .el-input { flex: 1; }
.captcha-img {
  height: 40px;
  border-radius: var(--r-md);
  cursor: pointer;
  border: 1px solid var(--line);
  background: #fff;
}
.submit-btn { width: 100%; height: 46px; font-size: var(--fs-md); }
.auth-switch { text-align: center; color: var(--ink-500); font-size: var(--fs-sm); margin-top: 4px; }
.auth-switch a { color: var(--brand-600); font-weight: 700; }

.demo-tip {
  margin-top: 28px;
  background: var(--brand-50);
  border: 1px solid var(--brand-100);
  border-radius: var(--r-md);
  padding: 16px 18px;
  font-size: var(--fs-sm);
}
.demo-tip-title { font-weight: 700; color: var(--brand-700); margin-bottom: 10px; }
.demo-tip > div:not(.demo-tip-title) { display: flex; justify-content: space-between; padding: 3px 0; color: var(--ink-500); }
.demo-tip code { font-family: var(--font-num); color: var(--brand-700); font-weight: 600; }

@media (max-width: 860px) {
  .auth-showcase { display: none; }
}
</style>
