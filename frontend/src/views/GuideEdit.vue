<template>
  <div class="container edit-page">
    <div class="page-head enter-anim">
      <div>
        <h1 class="page-title">{{ guideId ? (isDraft ? '编辑草稿' : '编辑攻略') : '写攻略' }}</h1>
        <p class="page-sub">{{ isDraft ? '草稿只有你自己可见，写满意了再提交审核' : '分享你的旅途故事，提交后需管理员审核公开' }}</p>
      </div>
    </div>

    <div class="card edit-card enter-anim d1">
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="标题">
            <el-input v-model="form.title" placeholder="给你的攻略起个吸引人的标题" maxlength="60" show-word-limit />
          </el-form-item>
          <el-form-item label="分类">
            <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 100%">
              <template v-for="g in categoryTree" :key="g.id">
                <el-option-group v-if="g.kids.length" :label="g.categoryName">
                  <el-option :label="g.categoryName + '（不细分）'" :value="g.id" />
                  <el-option v-for="c in g.kids" :key="c.id" :label="c.categoryName" :value="c.id" />
                </el-option-group>
                <el-option v-else :label="g.categoryName" :value="g.id" />
              </template>
            </el-select>
          </el-form-item>
        </div>

        <el-form-item label="摘要">
          <el-input v-model="form.summary" placeholder="一句话介绍这篇攻略，让读者一眼了解亮点" maxlength="120" show-word-limit />
        </el-form-item>

        <div class="form-grid">
          <el-form-item label="目的地">
            <el-select v-model="form.destinationId" placeholder="选择目的地" clearable style="width: 100%">
              <el-option v-for="d in destinations" :key="d.id" :label="d.name" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="标签">
            <el-checkbox-group v-model="form.tagIds" class="tag-group">
              <el-checkbox v-for="t in tags" :key="t.id" :value="t.id" border>{{ t.tagName }}</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </div>

        <el-form-item label="封面">
          <div class="cover-upload">
            <el-upload :action="uploadUrl" :headers="headers" :show-file-list="false" :before-upload="beforeUpload" :on-success="onCover">
              <div v-if="form.coverImage" class="cover-preview">
                <img :src="form.coverImage" alt="封面预览" />
                <div class="cover-mask"><el-icon><Upload /></el-icon>点击更换封面</div>
              </div>
              <div v-else class="cover-empty">
                <el-icon><Picture /></el-icon>
                <span>点击上传封面</span>
              </div>
            </el-upload>
            <div class="cover-tip">
              <span class="muted">建议使用横版图片，展示效果更佳</span>
              <span v-if="galleryFiles.length" class="pick-cover" @click="coverFromGallery">
                <el-icon><MagicStick /></el-icon>用图集第一张作封面
              </span>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="正文">
          <RichEditor v-model="form.content" placeholder="分享你的旅行故事、路线安排、避坑经验……支持标题、列表、引用、表格与图片" />
        </el-form-item>

        <el-form-item label="旅途影像">
          <div class="gallery-wrap">
            <el-upload
              v-model:file-list="galleryFiles"
              action="/api/upload/image"
              :headers="headers"
              list-type="picture-card"
              :limit="9"
              accept="image/*"
              :before-upload="beforeUpload"
              :on-success="onGallerySuccess"
              :on-exceed="() => ElMessage.warning('最多上传 9 张图片')"
            >
              <div class="gallery-add">
                <el-icon><Plus /></el-icon>
              </div>
            </el-upload>
            <p class="gallery-tip">最多 9 张，单张不超过 8MB。会以九宫格形式展示在攻略结尾。</p>
          </div>
        </el-form-item>

        <div class="submit-bar">
          <span class="submit-hint">
            <el-icon><InfoFilled /></el-icon>
            {{ isDraft ? '草稿仅自己可见，可随时回来继续写' : '提交后需管理员审核通过才会公开展示' }}
          </span>
          <div class="submit-buttons">
            <el-button @click="$router.back()">取消</el-button>
            <el-button :loading="savingDraft" :disabled="saving" @click="save('draft')">存草稿</el-button>
            <el-button type="primary" :loading="saving" :disabled="savingDraft" @click="save('publish')">提交审核</el-button>
          </div>
        </div>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus, Upload, Picture, MagicStick, InfoFilled } from '@element-plus/icons-vue'
import { guideApi, resourceApi } from '../api'
import { useUserStore } from '../stores/user'
import RichEditor from '../components/RichEditor.vue'

const route = useRoute()
const router = useRouter()
const store = useUserStore()
// 新建时没有 id，存过草稿后要立刻拿到新 id，后续保存才会走更新而不是重复插入
const guideId = ref(Number(route.params.id) || 0)
const status = ref(null)
const isDraft = computed(() => status.value === 0)

const form = ref({
  title: '', summary: '', content: '', coverImage: '',
  categoryId: null, destinationId: null, tagIds: [], images: []
})
const galleryFiles = ref([])
const categories = ref([])
// 分类两级：发布时按一级分组展示，攻略可以挂到一级（不细分）或具体子分类
const categoryTree = computed(() => {
  const all = categories.value
  return all.filter(c => !c.parentId).map(r => ({ ...r, kids: all.filter(c => c.parentId === r.id) }))
})
const tags = ref([])
const destinations = ref([])
const saving = ref(false)
const savingDraft = ref(false)
const uploadUrl = '/api/upload/image'
const headers = { Authorization: 'Bearer ' + store.token }

// 上传接口返回统一包装 { code, message, data: { url, filename } }
function pickUrl(res) { return res && res.data ? res.data.url : null }

function beforeUpload(file) {
  if (!/^image\/(jpeg|png|gif|webp)$/.test(file.type)) {
    ElMessage.error('仅支持 jpg / png / gif / webp 图片')
    return false
  }
  if (file.size > 8 * 1024 * 1024) {
    ElMessage.error('单张图片不能超过 8MB')
    return false
  }
  return true
}

function onCover(res) {
  const url = pickUrl(res)
  if (!url) return ElMessage.error('封面上传失败')
  form.value.coverImage = url
  ElMessage.success('封面上传成功')
}

function onGallerySuccess(res, file) {
  const url = pickUrl(res)
  if (!url) {
    ElMessage.error('图片上传失败')
    return
  }
  // el-upload 的 file 是原始对象，直接补 url 供缩略图显示
  file.url = url
}

function coverFromGallery() {
  const first = galleryFiles.value[0]
  const url = first && (first.url || (first.response && first.response.data && first.response.data.url))
  if (!url) return ElMessage.warning('图集里还没有上传成功的图片')
  form.value.coverImage = url
  ElMessage.success('已使用第一张图作为封面')
}

function collectImages() {
  return galleryFiles.value
    .map(f => f.url || (f.response && f.response.data && f.response.data.url))
    .filter(Boolean)
}

async function save(mode) {
  const draft = mode === 'draft'
  // 富文本是 HTML，判空要先把标签和 &nbsp; 剥掉，否则一串空 <p> 也算有内容
  const plain = (form.value.content || '')
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/g, ' ')
    .trim()
  if (draft) {
    if (!form.value.title.trim() && !plain) return ElMessage.warning('先写点内容再存草稿')
  } else {
    if (!form.value.title.trim()) return ElMessage.warning('请填写标题')
    if (!plain) return ElMessage.warning('正文不能为空')
    // 草稿转正时允许沿用默认封面，半成品不该卡在封面这一步
    if (!form.value.coverImage) {
      if (isDraft.value) form.value.coverImage = '/art/cover-default.svg'
      else return ElMessage.warning('请上传封面图')
    }
  }

  const flag = draft ? savingDraft : saving
  flag.value = true
  try {
    const payload = { ...form.value, images: collectImages(), status: draft ? 0 : 1 }
    if (guideId.value) {
      await guideApi.update({ ...payload, id: guideId.value })
    } else {
      const newId = await guideApi.publish(payload)
      guideId.value = newId
      // 换掉地址，否则再点一次保存又会插一条新记录
      router.replace('/guide/edit/' + newId)
    }
    status.value = draft ? 0 : 1
    if (draft) {
      ElMessage.success('草稿已保存，可随时回来继续写')
    } else {
      ElMessage.success('提交成功，等待管理员审核')
      router.push('/my-guides')
    }
  } finally {
    flag.value = false
  }
}

onMounted(async () => {
  categories.value = await guideApi.categories()
  tags.value = await guideApi.tags()
  destinations.value = await resourceApi.destinations()
  if (guideId.value) {
    const data = await guideApi.detail(guideId.value)
    status.value = data.status
    form.value = {
      title: data.title, summary: data.summary || '', content: data.content || '',
      coverImage: data.coverImage || '', categoryId: data.categoryId,
      destinationId: data.destinationId, tagIds: data.tagIds || [],
      images: data.images || []
    }
    galleryFiles.value = (data.images || []).map((url, i) => ({ name: `image-${i}`, url }))
  }
})
</script>

<style scoped>
.edit-page { max-width: 960px; }
.page-head { margin-bottom: 24px; }
.page-head .page-title { margin-bottom: 4px; }
.page-sub { color: var(--ink-400); font-size: var(--fs-sm); padding-left: 19px; }

.edit-card { padding: 32px 36px; }
.form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }
:deep(.el-form-item__label) { font-weight: 700; color: var(--ink-700); font-size: var(--fs-sm); }
:deep(.el-form-item) { margin-bottom: 22px; }

.tag-group { display: flex; flex-wrap: wrap; gap: 8px; }
.tag-group :deep(.el-checkbox) { margin: 0; }

.cover-upload { display: flex; align-items: flex-start; gap: 18px; }
.cover-tip { display: flex; flex-direction: column; gap: 12px; padding-top: 6px; }
.pick-cover {
  display: inline-flex; align-items: center; gap: 5px;
  color: var(--brand-600); font-size: var(--fs-sm); cursor: pointer;
}
.pick-cover:hover { text-decoration: underline; }
.cover-preview { position: relative; width: 200px; height: 122px; border-radius: var(--r-md); overflow: hidden; cursor: pointer; }
.cover-preview img { width: 100%; height: 100%; object-fit: cover; }
.cover-mask {
  position: absolute; inset: 0;
  background: rgba(11, 79, 69, 0.65);
  color: #fff; display: flex; flex-direction: column;
  align-items: center; justify-content: center; gap: 6px;
  font-size: var(--fs-sm);
  opacity: 0; transition: opacity var(--dur-fast);
}
.cover-preview:hover .cover-mask { opacity: 1; }
.cover-empty {
  width: 200px; height: 122px;
  border: 2px dashed var(--brand-200);
  border-radius: var(--r-md);
  color: var(--brand-500);
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 8px;
  cursor: pointer; transition: border-color var(--dur-fast), background var(--dur-fast);
}
.cover-empty:hover { border-color: var(--brand-500); background: var(--brand-50); }
.cover-empty .el-icon { font-size: 28px; }

.gallery-wrap { width: 100%; }
.gallery-wrap :deep(.el-upload--picture-card),
.gallery-wrap :deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 108px; height: 108px; border-radius: var(--r-md);
}
.gallery-add { display: flex; align-items: center; justify-content: center; width: 100%; height: 100%; font-size: 24px; color: var(--ink-400); }
.gallery-tip { color: var(--ink-400); font-size: var(--fs-xs); margin-top: 8px; }

.submit-bar {
  display: flex; justify-content: space-between; align-items: center;
  margin-top: 8px; padding-top: 24px; border-top: 1px solid var(--line-soft);
}
.submit-hint { color: var(--ink-400); font-size: var(--fs-sm); display: inline-flex; align-items: center; gap: 6px; }
.submit-hint .el-icon { color: var(--brand-500); }
.submit-buttons { display: flex; gap: 10px; }

@media (max-width: 640px) {
  .edit-card { padding: 24px 18px; }
  .form-grid { grid-template-columns: 1fr; gap: 0; }
  .cover-upload { flex-direction: column; }
  .submit-bar { flex-direction: column; align-items: stretch; gap: 16px; }
  .submit-buttons { justify-content: flex-end; }
}
</style>
