<template>
  <el-dialog
    v-model="visible"
    title="评价这次旅行"
    width="560px"
    :close-on-click-modal="false"
    class="review-dialog"
    @closed="reset"
  >
    <!-- 票种信息 -->
    <div class="rv-head">
      <div class="rv-thumb">
        <img v-if="item?.productImage" :src="item.productImage" :alt="item.productName" @error="item.productImage = null" />
        <el-icon v-else><Ticket /></el-icon>
      </div>
      <div class="rv-head-main">
        <div class="rv-name">{{ item?.productName || '门票' }}</div>
        <div class="rv-spot">
          <el-icon><Location /></el-icon>{{ item?.spotName || '景区' }}
          <span v-if="item?.payTime" class="rv-date">· 出行 {{ String(item.payTime).slice(0, 10) }}</span>
        </div>
      </div>
    </div>

    <!-- 总评 -->
    <div class="rv-row rv-total">
      <span class="rv-label">总体评分</span>
      <el-rate
        v-model="form.rating"
        :texts="['很差', '一般', '不错', '满意', '超赞']"
        show-text
        size="large"
      />
    </div>

    <!-- 两个维度 -->
    <div class="rv-dims">
      <div class="rv-row">
        <span class="rv-label">景区服务</span>
        <el-rate v-model="form.scoreService" />
      </div>
      <div class="rv-row">
        <span class="rv-label">性价比</span>
        <el-rate v-model="form.scoreValue" />
      </div>
    </div>

    <!-- 文字 -->
    <el-input
      v-model="form.content"
      type="textarea"
      :rows="4"
      maxlength="500"
      show-word-limit
      resize="none"
      placeholder="说说这次体验：取票是否方便、景区服务如何、有什么建议…"
    />

    <!-- 图片 -->
    <div class="rv-upload">
      <el-upload
        v-model:file-list="fileList"
        :action="uploadUrl"
        :headers="headers"
        list-type="picture-card"
        accept="image/*"
        :limit="6"
        :on-success="onUploaded"
        :on-error="onUploadError"
        :before-upload="beforeUpload"
      >
        <el-icon><Plus /></el-icon>
      </el-upload>
      <p class="rv-tip">最多 6 张实拍图，单张不超过 5MB</p>
    </div>

    <div class="rv-foot">
      <el-checkbox v-model="form.anonymous">匿名评价</el-checkbox>
      <span class="rv-foot-note">评价发布后会展示在景点详情页</span>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">发布评价</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Ticket, Location, Plus } from '@element-plus/icons-vue'
import { reviewApi } from '../api'
import { useUserStore } from '../stores/user'

const props = defineProps({
  item: { type: Object, default: null },
  order: { type: Object, default: null }
})
const emit = defineEmits(['submitted'])

const visible = defineModel('visible', { type: Boolean, default: false })
const store = useUserStore()

const form = reactive({
  rating: 5,
  scoreService: 5,
  scoreValue: 5,
  content: '',
  anonymous: false
})
const fileList = ref([])
const submitting = ref(false)

const uploadUrl = '/api/upload/image'
const headers = computed(() => ({ Authorization: 'Bearer ' + store.token }))

// 已上传成功的图片 url
const images = computed(() =>
  fileList.value
    .map(f => f.url || f.response?.data?.url)
    .filter(u => typeof u === 'string' && u.startsWith('/uploads/'))
)

function beforeUpload(file) {
  if (!file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片文件')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('图片不能超过 5MB')
    return false
  }
  return true
}

function onUploaded(res, file) {
  if (res?.code !== 200 || !res?.data?.url) {
    ElMessage.error(res?.message || '图片上传失败')
    fileList.value = fileList.value.filter(f => f.uid !== file.uid)
    return
  }
  file.url = res.data.url
}

function onUploadError() {
  ElMessage.error('图片上传失败，请重试')
}

function reset() {
  form.rating = 5
  form.scoreService = 5
  form.scoreValue = 5
  form.content = ''
  form.anonymous = false
  fileList.value = []
  submitting.value = false
}

async function submit() {
  if (!form.rating) return ElMessage.warning('请先给个总体评分')
  if (!form.content.trim() && images.value.length === 0)
    return ElMessage.warning('写一句评价或上传一张图片吧')

  submitting.value = true
  try {
    await reviewApi.submit({
      orderId: props.order?.id,
      orderItemId: props.item?.id,
      rating: form.rating,
      scoreService: form.scoreService,
      scoreValue: form.scoreValue,
      content: form.content.trim(),
      images: images.value,
      anonymous: form.anonymous
    })
    ElMessage.success('评价已发布，感谢你的分享')
    visible.value = false
    emit('submitted')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.rv-head {
  display: flex; align-items: center; gap: 12px;
  padding: 12px 14px; border-radius: var(--r-md);
  background: var(--brand-50); margin-bottom: 20px;
}
.rv-thumb {
  width: 52px; height: 52px; border-radius: 10px; overflow: hidden;
  flex-shrink: 0; display: flex; align-items: center; justify-content: center;
  background: #fff; color: var(--brand-400); font-size: 22px;
}
.rv-thumb img { width: 100%; height: 100%; object-fit: cover; }
.rv-name { font-weight: 700; color: var(--ink-900); font-size: var(--fs-base); }
.rv-spot {
  display: flex; align-items: center; gap: 4px;
  color: var(--ink-500); font-size: var(--fs-xs); margin-top: 5px;
}
.rv-date { color: var(--ink-400); }

.rv-row { display: flex; align-items: center; gap: 14px; }
.rv-label { width: 72px; flex-shrink: 0; color: var(--ink-700); font-size: var(--fs-sm); font-weight: 600; }
.rv-total { padding: 4px 0 6px; }
.rv-dims { display: flex; flex-direction: column; gap: 6px; margin-bottom: 18px; }
.rv-dims :deep(.el-rate__icon) { font-size: 18px; }

.rv-upload { margin-top: 16px; }
.rv-upload :deep(.el-upload--picture-card),
.rv-upload :deep(.el-upload-list__item) { width: 84px; height: 84px; border-radius: 10px; }
.rv-tip { color: var(--ink-400); font-size: var(--fs-xs); margin-top: 6px; }

.rv-foot {
  display: flex; align-items: center; justify-content: space-between;
  margin-top: 14px; padding-top: 14px; border-top: 1px solid var(--line-soft);
}
.rv-foot-note { color: var(--ink-400); font-size: var(--fs-xs); }

@media (max-width: 640px) {
  .rv-row { flex-wrap: wrap; gap: 6px 10px; }
  .rv-label { width: auto; }
  .rv-foot { flex-direction: column; align-items: flex-start; gap: 8px; }
}
</style>
