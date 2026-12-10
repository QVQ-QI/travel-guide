<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>攻略审核</h1>
        <p>审核通过后才会出现在前台攻略列表；驳回请写清原因，作者可在“我的攻略”里看到</p>
      </div>
      <el-radio-group v-model="status" size="small" @change="reload">
        <el-radio-button :value="1">待审核</el-radio-button>
        <el-radio-button :value="2">已通过</el-radio-button>
        <el-radio-button :value="3">已驳回</el-radio-button>
        <el-radio-button :value="4">已下架</el-radio-button>
        <el-radio-button :value="null">全部</el-radio-button>
      </el-radio-group>
    </div>

    <div class="adm-toolbar">
      <el-input
        v-model="keyword"
        placeholder="搜索攻略标题"
        clearable
        style="width: 260px"
        @keyup.enter="reload"
        @clear="reload"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button type="primary" @click="reload">查询</el-button>
      <div class="spacer"></div>
      <span style="font-size: 12px; color: var(--ink-400)">共 {{ total }} 篇</span>
    </div>

    <div class="adm-card adm-table-card">
      <el-table :data="rows" stripe v-loading="loading" row-key="id">
        <el-table-column label="攻略" min-width="300">
          <template #default="{ row }">
            <div class="g-cell">
              <img v-if="row.coverImage" :src="row.coverImage" class="g-cover" alt="" />
              <div v-else class="g-cover g-cover-empty"><el-icon><Picture /></el-icon></div>
              <div class="g-main">
                <div class="g-title">
                  <span>{{ row.title }}</span>
                  <el-tag v-if="row.isTop" size="small" type="warning" effect="plain">置顶</el-tag>
                  <el-tag v-if="row.isEssence" size="small" type="danger" effect="plain">精华</el-tag>
                </div>
                <div class="g-sub">
                  浏览 {{ row.viewCount }} · 赞 {{ row.likeCount }} · 藏 {{ row.collectCount }} · 评 {{ row.commentCount }}
                  <span v-if="row.auditRemark" class="g-remark">驳回原因：{{ row.auditRemark }}</span>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="authorName" label="作者" width="120" />

        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <el-tag :type="ST[statusOf(row)] ? ST[statusOf(row)].type : 'info'" effect="plain" size="small">
              {{ ST[statusOf(row)] ? ST[statusOf(row)].text : '—' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="发布时间" width="150">
          <template #default="{ row }">{{ (row.createTime || '').replace('T', ' ').slice(0, 16) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="316" fixed="right">
          <template #default="{ row }">
            <template v-if="statusOf(row) === 1">
              <el-button size="small" type="success" @click="audit(row, 2)">通过</el-button>
              <el-button size="small" type="danger" plain @click="reject(row)">驳回</el-button>
            </template>
            <el-button v-if="statusOf(row) === 2" size="small" type="warning" plain @click="audit(row, 4)">下架</el-button>
            <el-button v-if="statusOf(row) === 3" size="small" type="success" plain @click="audit(row, 2)">恢复上架</el-button>
            <el-button v-if="statusOf(row) === 4" size="small" type="success" plain @click="audit(row, 2)">重新上架</el-button>
            <el-button size="small" @click="view(row)">查看</el-button>
            <el-tooltip :content="row.isTop ? '取消置顶' : '置顶'" placement="top">
              <el-button size="small" :type="row.isTop ? 'warning' : ''" circle @click="mark(row, 'top')">
                <el-icon><Top /></el-icon>
              </el-button>
            </el-tooltip>
            <el-tooltip :content="row.isEssence ? '取消加精' : '加精'" placement="top">
              <el-button size="small" :type="row.isEssence ? 'danger' : ''" circle @click="mark(row, 'essence')">
                <el-icon><Star /></el-icon>
              </el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <div class="adm-pager">
        <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, inject, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { guideApi } from '../../api'

const ST = {
  1: { text: '待审核', type: 'warning' },
  2: { text: '已通过', type: 'success' },
  3: { text: '已驳回', type: 'danger' },
  4: { text: '已下架', type: 'info' }
}

const reloadPending = inject('adminReloadPending', () => {})

const status = ref(1)
const keyword = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

const statusOf = row => row.status ?? status.value

async function load() {
  loading.value = true
  try {
    const data = await guideApi.adminList({
      status: status.value,
      keyword: keyword.value || undefined,
      current: page.value,
      size
    })
    rows.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

function onPage(p) {
  page.value = p
  load()
}

async function audit(row, to) {
  const label = { 2: '通过', 3: '驳回', 4: '下架' }[to]
  try {
    await ElMessageBox.confirm(`确定要${label}《${row.title}》吗？`, `${label}确认`, { type: 'warning' })
  } catch { return }
  await guideApi.audit(row.id, to, '')
  ElMessage.success(`已${label}`)
  load()
  reloadPending()
}

async function reject(row) {
  let remark = ''
  try {
    const { value } = await ElMessageBox.prompt('请写清驳回原因，作者会在“我的攻略”里看到', '驳回攻略', {
      inputType: 'textarea',
      inputPlaceholder: '例如：图片不清晰 / 内容与标题不符 / 涉嫌广告',
      inputValidator: v => (v && v.trim() ? true : '驳回原因不能为空')
    })
    remark = value.trim()
  } catch { return }
  await guideApi.audit(row.id, 3, remark)
  ElMessage.success('已驳回')
  load()
  reloadPending()
}

async function mark(row, type) {
  const old = type === 'top' ? row.isTop : row.isEssence
  await guideApi.mark(row.id, type, old ? 0 : 1)
  ElMessage.success(old ? '已取消' : '设置成功')
  load()
}

function view(row) {
  window.open(`/guide/${row.id}`, '_blank')
}

onMounted(load)
</script>

<style scoped>
.g-cell { display: flex; align-items: center; gap: 12px; padding: 4px 0; }
.g-cover {
  width: 64px; height: 44px; border-radius: 7px; object-fit: cover;
  flex-shrink: 0; border: 1px solid var(--line-soft);
}
.g-cover-empty {
  display: grid; place-items: center; background: var(--surface-2); color: var(--ink-400);
}
.g-main { min-width: 0; }
.g-title {
  display: flex; align-items: center; gap: 6px;
  font-weight: 600; color: var(--ink-900); line-height: 1.4;
}
.g-title > span {
  max-width: 300px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.g-sub { font-size: 11.5px; color: var(--ink-400); margin-top: 2px; }
.g-remark { color: var(--danger); margin-left: 8px; }
</style>
