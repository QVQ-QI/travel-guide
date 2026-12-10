<template>
  <div class="container detail" v-if="guide">
    <!-- 面包屑 -->
    <div class="breadcrumb">
      <router-link to="/guides">旅游攻略</router-link>
      <el-icon><ArrowRight /></el-icon>
      <span>{{ guide.title }}</span>
    </div>

    <div class="layout">
      <!-- 正文主体 -->
      <main class="main-col">
        <article class="card article-card">
          <!-- 文章头 -->
          <header class="article-head">
            <div class="head-badges">
              <span v-if="guide.isTop" class="badge top">置顶</span>
              <span v-if="guide.isEssence" class="badge essence">精选</span>
            </div>
            <h1>{{ guide.title }}</h1>
            <div class="byline">
              <el-avatar :size="38" :src="guide.authorAvatar" class="byline-avatar" @click="goAuthor">
                {{ (guide.authorName || '游').charAt(0) }}
              </el-avatar>
              <div class="byline-text">
                <div class="author-row">
                  <span class="author" @click="goAuthor">{{ guide.authorName }}</span>
                  <el-button
                    v-if="!isMine"
                    size="small"
                    class="follow-mini"
                    :class="{ followed: guide.authorFollowed }"
                    :type="guide.authorFollowed ? 'default' : 'primary'"
                    :loading="followLoading"
                    @click="toggleAuthor"
                  >
                    <el-icon><component :is="guide.authorFollowed ? Check : Plus" /></el-icon>
                    {{ guide.authorFollowed ? '已关注' : '关注' }}
                  </el-button>
                </div>
                <div class="byline-meta">
                  <span>{{ new Date(guide.createTime).toLocaleDateString() }}</span>
                  <span class="dot">·</span>
                  <span><el-icon><View /></el-icon> {{ guide.viewCount }} 次浏览</span>
                  <template v-if="guide.destinationName">
                    <span class="dot">·</span>
                    <router-link class="dest-tag" :to="'/destination/' + guide.destinationId">
                      <el-icon><Location /></el-icon>{{ guide.destinationName }}
                    </router-link>
                  </template>
                </div>
              </div>
              <el-button v-if="isMine" type="primary" text class="edit-btn" @click="$router.push('/guide/edit/' + guide.id)">
                <el-icon><EditPen /></el-icon>编辑
              </el-button>
            </div>
          </header>

          <!-- 封面 -->
          <img v-if="guide.coverImage" class="article-cover" :src="guide.coverImage" @error="$event.target.src = '/art/cover-default.svg'" :alt="guide.title" />

          <!-- 正文 -->
          <div class="article-content" v-html="safeContent"></div>

          <!-- 图集：点击可放大浏览 -->
          <div v-if="guide.images && guide.images.length" class="article-gallery">
            <div class="gallery-head">旅途影像 <span>{{ guide.images.length }} 张</span></div>
            <div class="gallery-grid">
              <el-image
                v-for="(img, i) in guide.images"
                :key="i"
                :src="img"
                :preview-src-list="guide.images"
                :initial-index="i"
                fit="cover"
                preview-teleported
                class="gallery-item"
              />
            </div>
          </div>

          <!-- 标签 -->
          <div class="tags" v-if="guide.tagList && guide.tagList.length">
            <span class="tags-label">标签</span>
            <router-link v-for="t in guide.tagList" :key="t.id" :to="'/tag/' + t.id" class="tag-link">
              <el-tag effect="plain" round>{{ t.tagName }}</el-tag>
            </router-link>
          </div>

          <!-- 互动条 -->
          <div class="action-bar">
            <el-button :type="guide.liked ? 'primary' : 'default'" round @click="doLike">
              <el-icon><Star /></el-icon>{{ guide.liked ? '已点赞' : '点赞' }} {{ guide.likeCount }}
            </el-button>
            <el-button :type="guide.collected ? 'warning' : 'default'" round @click="doCollect">
              <el-icon><Collection /></el-icon>{{ guide.collected ? '已收藏' : '收藏' }} {{ guide.collectCount }}
            </el-button>
            <span class="comment-count"><el-icon><ChatDotRound /></el-icon>{{ guide.commentCount }} 条评论</span>
            <el-button v-if="!isMine" text size="small" class="report-link" @click="openReport('GUIDE', guide.id, guide.title)">
              <el-icon><Flag /></el-icon>举报
            </el-button>
          </div>
        </article>

        <!-- 评论区 -->
        <section class="card comments">
          <h2 class="comments-title">评论互动 <span>{{ comments.length }}</span></h2>

          <div v-if="store.isLogin()" class="comment-compose">
            <el-avatar :size="40">{{ (store.user?.nickname || '我').charAt(0) }}</el-avatar>
            <div class="compose-body">
              <el-input v-model="commentText" type="textarea" :rows="3" resize="none" placeholder="写下你的想法，友好交流～" />
              <div class="compose-actions">
                <el-button type="primary" :disabled="!commentText.trim()" @click="postComment">发表评论</el-button>
              </div>
            </div>
          </div>
          <div v-else class="login-tip">
            <router-link to="/login">登录</router-link> 后可发表评论
          </div>

          <div class="comment-list">
            <div v-for="c in comments" :key="c.id" class="comment-item">
              <div class="comment-head">
                <div class="who">
                  <el-avatar :size="34" :src="c.avatar" class="who-avatar">{{ (c.userName || '游').charAt(0) }}</el-avatar>
                  <div class="who-text">
                    <span class="who-name">{{ c.userName || ('用户 #' + c.userId) }}</span>
                    <span class="who-time">{{ new Date(c.createTime).toLocaleString() }}</span>
                  </div>
                </div>
                <div class="comment-ops">
                  <el-button
                    v-if="c.userId === store.user?.id"
                    text size="small" class="del-mini"
                    @click="removeComment(c)"
                  >删除</el-button>
                  <el-button
                    v-else
                    text size="small" class="report-mini"
                    @click="openReport('COMMENT', c.id, c.content)"
                  >举报</el-button>
                </div>
              </div>
              <div class="comment-text">{{ c.content }}</div>
              <div v-for="r in c.replies" :key="r.id" class="comment-reply">
                <span class="reply-who">{{ r.userName || ('用户 #' + r.userId) }}：</span>{{ r.content }}
                <el-button
                  v-if="r.userId === store.user?.id"
                  text size="small" class="del-mini reply-del"
                  @click="removeComment(r, true)"
                >删除</el-button>
              </div>
            </div>
          </div>
          <el-empty v-if="!comments.length" description="还没有评论，来抢沙发吧" :image-size="70" />
        </section>
      </main>
    </div>

    <ReportDialog
      v-model="reportVisible"
      mode="report"
      :target-type="reportTarget.type"
      :target-id="reportTarget.id"
      :target-title="reportTarget.title"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Check, Flag } from '@element-plus/icons-vue'
import { guideApi, followApi, historyApi } from '../api'
import { useUserStore } from '../stores/user'
import { sanitizeHtml } from '../utils/sanitize'
import ReportDialog from '../components/ReportDialog.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
const guide = ref(null)
const comments = ref([])
const commentText = ref('')
const followLoading = ref(false)
const reportVisible = ref(false)
const reportTarget = ref({ type: 'GUIDE', id: null, title: '' })
const isMine = computed(() => guide.value && store.user?.id === guide.value.userId)
// 正文是用户提交的 HTML，渲染前统一清洗，避免脚本注入
const safeContent = computed(() => sanitizeHtml(guide.value?.content || ''))

function openReport(type, id, title) {
  if (!store.isLogin()) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  reportTarget.value = { type, id, title: type === 'COMMENT' ? '评论：' + title : title }
  reportVisible.value = true
}

function goAuthor() {
  if (guide.value?.userId) router.push('/user/' + guide.value.userId)
}

async function toggleAuthor() {
  if (!store.isLogin()) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  followLoading.value = true
  try {
    const on = await followApi.toggle(guide.value.userId)
    guide.value.authorFollowed = on
    ElMessage.success(on ? '已关注该作者' : '已取消关注')
  } finally {
    followLoading.value = false
  }
}

async function load() {
  guide.value = await guideApi.detail(route.params.id)
  // 评论是公开内容，游客也要能看到；只有发表评论才需要登录
  comments.value = await guideApi.comments(route.params.id)
}
async function doLike() {
  if (!store.isLogin()) return ElMessage.warning('请先登录')
  const on = await guideApi.like(1, guide.value.id)
  guide.value.liked = on
  guide.value.likeCount += on ? 1 : -1
}
async function doCollect() {
  if (!store.isLogin()) return ElMessage.warning('请先登录')
  const on = await guideApi.collect(1, guide.value.id)
  guide.value.collected = on
  guide.value.collectCount += on ? 1 : -1
}
async function postComment() {
  if (!commentText.value.trim()) return ElMessage.warning('请输入评论内容')
  await guideApi.addComment({ guideId: guide.value.id, content: commentText.value })
  commentText.value = ''
  ElMessage.success('评论成功')
  load()
}
// 删除自己的评论/回复：二次确认，删完同步本地列表与计数，不必整页重拉
async function removeComment(c, isReply = false) {
  const replyN = isReply ? 0 : (c.replies?.length || 0)
  const tip = isReply
    ? '确定删除这条回复吗？'
    : replyN > 0
      ? `这条评论下有 ${replyN} 条回复，删除后会一并移除，确定继续？`
      : '确定删除这条评论吗？'
  try {
    await ElMessageBox.confirm(tip, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await guideApi.delComment(c.id)
  if (isReply) {
    const parent = comments.value.find(p => (p.replies || []).some(r => r.id === c.id))
    if (parent) parent.replies = parent.replies.filter(r => r.id !== c.id)
    if (guide.value.commentCount > 0) guide.value.commentCount -= 1
  } else {
    comments.value = comments.value.filter(x => x.id !== c.id)
    // 主评论下的回复会一起被删除，计数按实际移除条数扣
    guide.value.commentCount = Math.max(0, guide.value.commentCount - (1 + replyN))
  }
  ElMessage.success('已删除')
}
onMounted(() => {
  load()
  // 足迹只记登录用户；上报失败不打扰阅读，静默忽略
  if (store.isLogin()) historyApi.record(1, route.params.id).catch(() => {})
})
</script>

<style scoped>
.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--fs-sm);
  color: var(--ink-400);
  margin-bottom: 20px;
}
.breadcrumb a:hover { color: var(--brand-600); }
.breadcrumb span { color: var(--ink-500); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.layout { display: flex; justify-content: center; }
.main-col { width: min(100%, 860px); }

.article-card { padding: 36px 44px; }
.article-head { margin-bottom: 26px; }
.head-badges { margin-bottom: 12px; }
.article-head h1 { font-size: var(--fs-3xl); line-height: 1.35; margin-bottom: 22px; letter-spacing: .3px; }
.byline { display: flex; align-items: center; gap: 12px; }
.byline-avatar { cursor: pointer; flex: none; background: var(--brand-100); color: var(--brand-700); font-weight: 600; }
.byline-text { flex: 1; min-width: 0; }
.author-row { display: flex; align-items: center; gap: 10px; }
.author { font-weight: 700; color: var(--ink-900); font-size: var(--fs-base); cursor: pointer; }
.author:hover { color: var(--brand-600); text-decoration: underline; text-underline-offset: 3px; }
.follow-mini { height: 24px; padding: 0 10px; font-size: var(--fs-xs); }
.follow-mini.followed { color: var(--ink-400); }
.byline-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--ink-400);
  font-size: var(--fs-xs);
  margin-top: 2px;
}
.byline-meta .el-icon { vertical-align: -2px; }
.byline-meta .dot { opacity: .5; }
/* 所属目的地：正文与目的地页之间的双向内链 */
.dest-tag {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 1px 8px;
  border-radius: var(--r-pill);
  background: var(--brand-50);
  color: var(--brand-700);
  font-weight: 600;
  transition: all var(--dur-fast);
}
.dest-tag:hover { background: var(--brand-100); color: var(--accent-600); }
.edit-btn { margin-left: auto; }

.article-cover {
  width: 100%;
  height: 380px;
  object-fit: cover;
  border-radius: var(--r-lg);
  margin-bottom: 30px;
  box-shadow: var(--sh-1);
}

/* 图集 */
.article-gallery { margin-top: 34px; }
.gallery-head {
  font-size: var(--fs-sm); font-weight: 600; color: var(--ink-600);
  margin-bottom: 12px;
}
.gallery-head span { color: var(--ink-400); font-weight: 400; margin-left: 6px; }
.gallery-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.gallery-item {
  width: 100%; height: 155px;
  border-radius: var(--r-md);
  overflow: hidden; cursor: zoom-in;
}
.gallery-item :deep(img) { transition: transform .4s ease; }
.gallery-item:hover :deep(img) { transform: scale(1.06); }

.tags { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 30px; }
.tags-label { font-size: var(--fs-sm); color: var(--ink-400); margin-right: 2px; }
.tags .el-tag { --el-tag-border-color: var(--brand-200); --el-tag-text-color: var(--brand-600); }
.tag-link { text-decoration: none; }
.tag-link:hover .el-tag { --el-tag-border-color: var(--brand-500); --el-tag-text-color: var(--brand-700); background: var(--brand-50); }

.action-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 28px;
  padding-top: 26px;
  border-top: 1px solid var(--line-soft);
}
.action-bar .el-icon { margin-right: 4px; }
.comment-count { margin-left: auto; color: var(--ink-400); font-size: var(--fs-sm); display: inline-flex; align-items: center; gap: 5px; }
/* 举报入口：作者本人看不到，平时低调，鼠标移到正文/评论上才明显 */
.report-link { color: var(--ink-300); margin-left: 6px; font-size: var(--fs-xs); }
.report-link:hover { color: var(--danger); }

/* 评论 */
.comments { margin-top: 20px; padding: 32px 44px; }
.comments-title { font-size: var(--fs-xl); margin-bottom: 24px; display: flex; align-items: center; gap: 10px; }
.comments-title span {
  font-family: var(--font-num);
  font-size: var(--fs-sm);
  color: var(--brand-600);
  background: var(--brand-50);
  padding: 1px 10px;
  border-radius: var(--r-pill);
}
.comment-compose { display: flex; gap: 12px; margin-bottom: 26px; }
.compose-body { flex: 1; }
.compose-actions { display: flex; justify-content: flex-end; margin-top: 10px; }
.login-tip { background: var(--brand-50); color: var(--brand-700); padding: 14px 18px; border-radius: var(--r-md); margin-bottom: 22px; font-size: var(--fs-sm); }
.login-tip a { font-weight: 700; text-decoration: underline; }

.comment-item { padding: 18px 0; border-top: 1px solid var(--line-soft); }
.comment-item:first-child { border-top: none; padding-top: 4px; }
.comment-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 9px; }
.who { display: flex; align-items: center; gap: 10px; min-width: 0; }
.who-avatar { flex: none; background: var(--brand-100); color: var(--brand-700); font-weight: 600; }
.who-text { display: flex; flex-direction: column; line-height: 1.35; min-width: 0; }
.who-name { font-size: var(--fs-sm); font-weight: 700; color: var(--ink-800); }
.who-time { font-size: var(--fs-xs); color: var(--ink-400); }
.comment-ops { flex: none; display: flex; align-items: center; gap: 2px; }
.report-mini { color: var(--ink-300); opacity: 0; transition: opacity var(--dur-fast), color var(--dur-fast); }
.comment-item:hover .report-mini { opacity: 1; }
.report-mini:hover { color: var(--danger); background: transparent; }
/* 自己的评论：删除常驻但低调 —— 入口找不到比不好看更糟 */
.del-mini { color: var(--ink-300); opacity: .45; transition: opacity var(--dur-fast), color var(--dur-fast); }
.comment-item:hover .del-mini, .comment-reply:hover .del-mini { opacity: 1; }
.del-mini:hover { color: var(--danger); background: transparent; }
.reply-del { height: auto; padding: 0 2px; margin-left: 8px; font-size: var(--fs-xs); vertical-align: baseline; }

.comment-text { color: var(--ink-700); font-size: var(--fs-base); line-height: 1.75; }
.comment-reply {
  margin-top: 10px;
  padding: 9px 13px;
  background: var(--surface-2);
  border-radius: var(--r-sm);
  font-size: var(--fs-sm);
  color: var(--ink-600);
  line-height: 1.7;
}
.reply-who { color: var(--brand-600); font-weight: 600; }

@media (max-width: 640px) {
  .article-card, .comments { padding: 24px 20px; }
  .article-head h1 { font-size: var(--fs-2xl); }
  .article-cover { height: 220px; }
  .gallery-grid { grid-template-columns: repeat(2, 1fr); }
  .gallery-item { height: 120px; }
  .action-bar { flex-wrap: wrap; }
  .comment-count { margin-left: 0; width: 100%; }
  .report-mini { opacity: 1; }
  .del-mini { opacity: 1; }
  .report-link { margin-left: auto; }
}
</style>
