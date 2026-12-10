<template>
  <div class="container profile">
    <div class="page-head enter-anim">
      <h1 class="page-title">个人中心</h1>
      <p class="page-sub">管理你的资料与账号安全</p>
    </div>

    <div class="profile-layout">
      <!-- 左侧名片 -->
      <aside class="card profile-card enter-anim">
        <div class="avatar-ring">
          <el-avatar :size="92" :src="form.avatar">{{ (form.nickname || form.username || 'U').charAt(0) }}</el-avatar>
        </div>
        <h2>{{ form.nickname || form.username || '旅行者' }}</h2>
        <div class="role-badge">{{ store.isAdmin() ? '管理员' : '旅行者' }}</div>
        <div class="profile-lines">
          <div v-if="form.signature" class="signature">“{{ form.signature }}”</div>
          <div class="profile-line"><el-icon><User /></el-icon><span>{{ form.username }}</span></div>
          <div class="profile-line" v-if="form.phone"><el-icon><Iphone /></el-icon><span>{{ form.phone }}</span></div>
          <div class="profile-line" v-if="form.email"><el-icon><Message /></el-icon><span>{{ form.email }}</span></div>
        </div>
        <div class="profile-actions">
          <router-link v-if="form.id" :to="'/user/' + form.id"><el-icon><User /></el-icon>我的主页</router-link>
          <router-link to="/my-guides"><el-icon><Document /></el-icon>我的攻略</router-link>
          <router-link to="/my-collects"><el-icon><Star /></el-icon>我的收藏</router-link>
          <router-link to="/my-likes"><el-icon><StarFilled /></el-icon>我赞过的</router-link>
          <router-link to="/history"><el-icon><Clock /></el-icon>浏览足迹</router-link>
          <router-link to="/my-reviews"><el-icon><ChatDotRound /></el-icon>我的评价</router-link>
          <router-link to="/my-coupons"><el-icon><Discount /></el-icon>我的优惠券</router-link>
          <router-link to="/orders"><el-icon><Tickets /></el-icon>我的订单</router-link>
          <router-link to="/my-reports"><el-icon><Flag /></el-icon>举报与申诉</router-link>
        </div>
      </aside>

      <!-- 右侧表单 -->
      <div class="profile-forms">
        <section class="card form-section enter-anim d1">
          <div class="section-head">
            <h2>编辑资料</h2>
          </div>
          <el-form label-width="90px">
            <el-form-item label="昵称"><el-input v-model="form.nickname" /></el-form-item>
            <el-form-item label="头像">
              <div class="avatar-upload">
                <el-upload :action="uploadUrl" :headers="headers" :show-file-list="false" :on-success="onAvatar">
                  <el-button><el-icon><Upload /></el-icon>上传头像</el-button>
                </el-upload>
                <span class="muted">支持 JPG / PNG 格式</span>
              </div>
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio :value="0">未知</el-radio>
                <el-radio :value="1">男</el-radio>
                <el-radio :value="2">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="生日"><el-date-picker v-model="form.birthday" type="date" value-format="YYYY-MM-DD" /></el-form-item>
            <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
            <el-form-item label="签名"><el-input v-model="form.signature" type="textarea" :rows="2" placeholder="一句话介绍自己" /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="save">保存资料</el-button>
            </el-form-item>
          </el-form>
        </section>

        <section class="card form-section enter-anim d2">
          <div class="section-head">
            <h2>修改密码</h2>
          </div>
          <el-form label-width="90px">
            <el-form-item label="原密码"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
            <el-form-item label="新密码"><el-input v-model="pwd.newPassword" type="password" show-password /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="changePwd">修改密码</el-button>
            </el-form-item>
          </el-form>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '../api'
import { useUserStore } from '../stores/user'

const store = useUserStore()
const form = ref({})
const pwd = ref({ oldPassword: '', newPassword: '' })
const uploadUrl = '/api/upload/image'
const headers = { Authorization: 'Bearer ' + store.token }

async function load() { form.value = await userApi.profile() }
function onAvatar(res) {
  form.value.avatar = res.url
  ElMessage.success('头像已上传')
}
async function save() {
  await userApi.updateProfile(form.value)
  ElMessage.success('保存成功')
  load()
}
async function changePwd() {
  if (!pwd.value.oldPassword || !pwd.value.newPassword) return ElMessage.warning('请填写完整')
  await userApi.changePassword(pwd.value.oldPassword, pwd.value.newPassword)
  ElMessage.success('密码已修改，请重新登录')
  pwd.value = { oldPassword: '', newPassword: '' }
}
onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.profile-layout { display: grid; grid-template-columns: 300px 1fr; gap: 20px; align-items: start; }
.profile-card { text-align: center; padding: 32px 24px; }
.avatar-ring {
  width: 108px; height: 108px; margin: 0 auto 18px;
  border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, var(--brand-300), var(--brand-600));
  box-shadow: 0 0 0 6px var(--brand-50);
}
.profile-card h2 { font-size: var(--fs-xl); margin-bottom: 8px; }
.role-badge {
  display: inline-block; font-size: var(--fs-xs); font-weight: 700;
  color: var(--brand-700); background: var(--brand-50);
  padding: 3px 14px; border-radius: var(--r-pill); margin-bottom: 24px;
}
.profile-lines { text-align: left; border-top: 1px solid var(--line-soft); padding-top: 18px; }
.signature { color: var(--ink-500); font-size: var(--fs-sm); font-style: italic; line-height: 1.8; margin-bottom: 14px; }
.profile-line { display: flex; align-items: center; gap: 9px; padding: 6px 0; color: var(--ink-700); font-size: var(--fs-sm); }
.profile-line .el-icon { color: var(--brand-500); }
.profile-actions { display: flex; flex-direction: column; gap: 4px; margin-top: 20px; border-top: 1px solid var(--line-soft); padding-top: 16px; }
.profile-actions a {
  display: flex; align-items: center; gap: 9px;
  padding: 9px 12px; border-radius: var(--r-md);
  color: var(--ink-700); font-size: var(--fs-sm); font-weight: 600;
  transition: background var(--dur-fast), color var(--dur-fast);
}
.profile-actions a:hover { background: var(--brand-50); color: var(--brand-700); }

.form-section { padding: 26px 28px; }
.form-section + .form-section { margin-top: 20px; }
.form-section .section-head { margin-bottom: 20px; }
.form-section .section-head h2 { font-size: var(--fs-lg); }
.avatar-upload { display: flex; align-items: center; gap: 14px; }

@media (max-width: 860px) { .profile-layout { grid-template-columns: 1fr; } }
</style>
