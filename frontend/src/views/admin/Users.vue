<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>用户管理</h1>
        <p>封禁后该账号无法登录；管理员拥有后台全部权限，请谨慎授予</p>
      </div>
      <div style="display:flex;gap:8px">
        <el-tag effect="plain" round>共 {{ rows.length }} 人</el-tag>
        <el-tag effect="plain" round type="danger">管理员 {{ adminCount }}</el-tag>
        <el-tag effect="plain" round type="info">封禁 {{ bannedCount }}</el-tag>
      </div>
    </div>

    <div class="adm-toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索账号或昵称"
        clearable
        style="width: 260px"
        @keyup.enter="load"
        @clear="load"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="load">搜索</el-button>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading">
        <el-table-column label="用户" min-width="220">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:10px">
              <el-avatar :size="34" :src="row.avatar">{{ (row.nickname || row.username || 'U').charAt(0) }}</el-avatar>
              <div style="min-width:0">
                <div style="font-weight:600;color:var(--ink-900)">
                  {{ row.nickname || row.username }}
                  <el-tag v-if="isMe(row)" size="small" effect="plain" style="margin-left:6px">我</el-tag>
                </div>
                <div style="font-size:11.5px;color:var(--ink-400)">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="联系方式" min-width="200">
          <template #default="{ row }">
            <div style="font-size:12.5px;color:var(--ink-700)">{{ row.phone || '—' }}</div>
            <div style="font-size:11.5px;color:var(--ink-400)">{{ row.email || '未绑定邮箱' }}</div>
          </template>
        </el-table-column>

        <el-table-column label="角色" width="110">
          <template #default="{ row }">
            <el-tag :type="row.roleCode === 'ADMIN' ? 'danger' : 'info'" effect="plain" size="small">
              {{ row.roleCode === 'ADMIN' ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain" size="small">
              {{ row.status === 1 ? '正常' : '已封禁' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ (row.createTime || '').replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button
              size="small"
              :type="row.status === 1 ? 'danger' : 'success'"
              plain
              :disabled="isMe(row)"
              @click="toggle(row)"
            >
              {{ row.status === 1 ? '封禁' : '解封' }}
            </el-button>
            <el-button size="small" :disabled="isMe(row)" @click="changeRole(row)">改角色</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '../../api'
import { useUserStore } from '../../stores/user'

const store = useUserStore()
const rows = ref([])
const keyword = ref('')
const loading = ref(false)

const adminCount = computed(() => rows.value.filter(r => r.roleCode === 'ADMIN').length)
const bannedCount = computed(() => rows.value.filter(r => r.status !== 1).length)
const isMe = row => String(row.id) === String(store.user?.id)

async function load() {
  loading.value = true
  try {
    rows.value = (await userApi.list(keyword.value)) || []
  } finally {
    loading.value = false
  }
}

async function toggle(row) {
  const ban = row.status === 1
  try {
    await ElMessageBox.confirm(
      ban ? `封禁后「${row.nickname || row.username}」将无法登录，确定？` : `确定解封「${row.nickname || row.username}」？`,
      ban ? '封禁用户' : '解封用户',
      { type: 'warning' }
    )
  } catch { return }
  await userApi.setStatus(row.id, ban ? 0 : 1)
  ElMessage.success('操作成功')
  load()
}

async function changeRole(row) {
  const toAdmin = row.roleCode !== 'ADMIN'
  try {
    await ElMessageBox.confirm(
      toAdmin ? `将「${row.nickname || row.username}」提升为管理员？` : `取消「${row.nickname || row.username}」的管理员权限？`,
      '修改角色',
      { type: 'warning' }
    )
  } catch { return }
  await userApi.setRole(row.id, toAdmin ? 'ADMIN' : 'USER')
  ElMessage.success('角色已更新')
  load()
}

onMounted(() => {
  load()
  window.addEventListener('admin:refresh', load)
})
onBeforeUnmount(() => window.removeEventListener('admin:refresh', load))
</script>
