<template>
  <div class="container">
    <div class="page-head enter-anim">
      <h1 class="page-title">我赞过的</h1>
      <p class="page-sub">点过赞的内容都留在这里，取消点赞后会从列表移除</p>
    </div>

    <div class="status-tabs enter-anim">
      <el-radio-group v-model="type" @change="load">
        <el-radio-button :value="null">全部 {{ counts.all }}</el-radio-button>
        <el-radio-button :value="1">攻略 {{ counts.guide }}</el-radio-button>
        <el-radio-button :value="2">景点 {{ counts.spot }}</el-radio-button>
      </el-radio-group>
      <span class="total-tip" v-if="list.length">共 {{ list.length }} 条</span>
    </div>

    <div class="grid guide-grid" v-if="list.length">
      <article
        v-for="it in list"
        :key="it.id"
        :class="['guide-card', 'like-card', { disabled: !it.available }]"
        @click="go(it)"
      >
        <div class="cover-wrap">
          <img
            class="guide-cover"
            :src="it.coverImage || '/art/cover-default.svg'"
            @error="$event.target.src = '/art/cover-default.svg'"
            :alt="it.title"
          />
          <span class="type-chip">{{ it.targetType === 1 ? '攻略' : '景点' }}</span>
          <span v-if="!it.available" class="gone-chip">{{ it.targetType === 1 ? '已下架' : '已失效' }}</span>
        </div>
        <div class="guide-body">
          <div class="guide-title">{{ it.title }}</div>
          <div class="guide-summary">{{ it.summary || '暂无简介' }}</div>
          <div class="like-meta">
            <span v-if="it.authorName" class="meta-author">
              <el-icon><User /></el-icon>{{ it.authorName }}
            </span>
            <span v-if="it.likeCount != null" class="meta-num">
              <el-icon><StarFilled /></el-icon>{{ it.likeCount }}
            </span>
            <span class="meta-time">{{ day(it.createTime) }} 赞</span>
          </div>
        </div>
        <el-button
          class="unlike-btn"
          text
          size="small"
          :loading="removing === it.id"
          @click.stop="unlike(it)"
        >取消点赞</el-button>
      </article>
    </div>

    <el-empty v-else :description="type ? '这个分类下还没有点赞的内容' : '还没有点赞，看到喜欢的内容点个赞吧'">
      <el-button type="primary" @click="$router.push(type === 2 ? '/spots' : '/guides')">去逛逛</el-button>
    </el-empty>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { guideApi } from '../api'

const router = useRouter()
const type = ref(null)
const list = ref([])
const all = ref([])
const removing = ref(null)

const counts = computed(() => ({
  all: all.value.length,
  guide: all.value.filter(x => x.targetType === 1).length,
  spot: all.value.filter(x => x.targetType === 2).length,
}))

const day = v => (v ? String(v).replace('T', ' ').slice(0, 10) : '')

// 一次拉全量用于统计，切 Tab 只在本地过滤，避免来回打接口
async function load() {
  all.value = await guideApi.myLikes()
  list.value = type.value == null ? all.value : all.value.filter(x => x.targetType === type.value)
}

function go(it) {
  if (!it.available) {
    ElMessage.warning(it.targetType === 1 ? '该攻略已下架，暂时无法查看' : '该内容已失效')
    return
  }
  router.push(it.targetType === 1 ? '/guide/' + it.targetId : '/spot/' + it.targetId)
}

async function unlike(it) {
  removing.value = it.id
  try {
    await guideApi.like(it.targetType, it.targetId)
    all.value = all.value.filter(x => x.id !== it.id)
    list.value = list.value.filter(x => x.id !== it.id)
    ElMessage.success('已取消点赞')
  } catch {
    // 失败提示由拦截器统一处理
  } finally {
    removing.value = null
  }
}

onMounted(load)
</script>

<style scoped>
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }
.status-tabs { margin-bottom: 22px; display: flex; align-items: center; gap: 14px; }
.total-tip { font-size: var(--fs-sm); color: var(--ink-400); }

.cover-wrap { position: relative; }
.type-chip {
  position: absolute; right: 10px; top: 10px;
  background: rgba(255,255,255,.94);
  color: var(--brand-700);
  font-size: var(--fs-xs); font-weight: 700;
  padding: 3px 11px; border-radius: var(--r-pill);
  box-shadow: var(--sh-1);
}
.gone-chip {
  position: absolute; left: 10px; top: 10px;
  background: rgba(30, 41, 38, .78); color: #fff;
  font-size: var(--fs-xs); font-weight: 600;
  padding: 3px 10px; border-radius: var(--r-pill);
  backdrop-filter: blur(4px);
}

/* 已下架的内容保留在列表里，但视觉上明显退后一层，点它只给提示不跳转 */
.like-card { position: relative; }
.like-card.disabled { opacity: .62; cursor: default; }
.like-card.disabled .guide-cover { filter: grayscale(.7); }

.like-meta {
  display: flex; align-items: center; gap: 12px;
  margin-top: 10px; font-size: var(--fs-xs); color: var(--ink-400);
}
.meta-author, .meta-num { display: inline-flex; align-items: center; gap: 3px; }
.meta-author { max-width: 42%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.meta-num { color: var(--accent-600); font-weight: 600; }
.meta-time { margin-left: auto; }

.unlike-btn {
  position: absolute; right: 10px; bottom: 10px;
  color: var(--ink-300); opacity: 0;
  transition: opacity var(--dur-fast), color var(--dur-fast);
}
.like-card:hover .unlike-btn { opacity: 1; }
.unlike-btn:hover { color: var(--danger); background: transparent; }

@media (hover: none) {
  .unlike-btn { opacity: 1; }
}
</style>
