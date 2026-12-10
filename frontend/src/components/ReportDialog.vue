<template>
  <el-dialog
    v-model="visible"
    :title="isAppeal ? '发起申诉' : '举报'"
    width="500px"
    append-to-body
    destroy-on-close
    class="report-dialog"
  >
    <div v-if="targetTitle" class="rd-target">
      <span class="rd-chip">{{ isAppeal ? '申诉对象' : '举报对象' }}</span>
      <span class="rd-title">{{ targetTitle }}</span>
    </div>

    <div class="rd-section">
      <div class="rd-label">{{ isAppeal ? '申诉类型' : '举报原因' }} <em>*</em></div>
      <div class="rd-reasons">
        <button
          v-for="r in reasons"
          :key="r"
          type="button"
          class="rd-reason"
          :class="{ on: reasonType === r }"
          @click="reasonType = r"
        >{{ r }}</button>
      </div>
    </div>

    <div class="rd-section">
      <div class="rd-label">
        补充说明
        <span class="rd-hint">{{ isAppeal ? '说明具体情况，附上能证明的材料线索会更快' : '写清楚问题出在哪，便于我们核实' }}</span>
      </div>
      <el-input
        v-model="reason"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        resize="none"
        :placeholder="isAppeal
          ? '例如：文中店铺是我自己实际入住的，没有收取任何推广费用……'
          : '例如：文中反复出现同一个微信号，疑似引流广告'"
      />
    </div>

    <div class="rd-note">
      <el-icon><InfoFilled /></el-icon>
      <span>{{ isAppeal
        ? '复核结果会通过站内消息通知你，通过后内容会自动恢复。'
        : '平台会在 24 小时内核实，处理结果会通过站内消息通知你。恶意举报会被记录。' }}</span>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="loading" @click="submit">
        {{ isAppeal ? '提交申诉' : '提交举报' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { reportApi } from '../api'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  mode: { type: String, default: 'report' }, // report | appeal
  targetType: { type: String, default: 'GUIDE' },
  targetId: { type: [Number, String], default: null },
  targetTitle: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue', 'done'])

const visible = computed({
  get: () => props.modelValue,
  set: v => emit('update:modelValue', v),
})
const isAppeal = computed(() => props.mode === 'appeal')

const REPORT_REASONS = ['广告营销', '垃圾信息', '内容抄袭', '虚假信息', '人身攻击', '违法违规', '色情低俗', '其他']
const APPEAL_REASONS = ['误判违规', '处置过重', '非本人内容', '其他']
const reasons = computed(() => (isAppeal.value ? APPEAL_REASONS : REPORT_REASONS))

const reasonType = ref('')
const reason = ref('')
const loading = ref(false)

// 每次打开都从干净状态开始，避免上一次的选择残留
watch(visible, v => {
  if (v) { reasonType.value = ''; reason.value = '' }
})

async function submit() {
  if (!reasonType.value) return ElMessage.warning(isAppeal.value ? '请选择申诉类型' : '请选择举报原因')
  if (!props.targetId) return ElMessage.warning('对象不存在，请刷新页面')
  loading.value = true
  try {
    const payload = {
      targetType: props.targetType,
      targetId: Number(props.targetId),
      reasonType: reasonType.value,
      reason: reason.value.trim(),
    }
    if (isAppeal.value) await reportApi.appeal(payload)
    else await reportApi.submit(payload)
    ElMessage.success(isAppeal.value ? '申诉已提交，请等待复核' : '举报已提交，感谢你的反馈')
    visible.value = false
    emit('done')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.rd-target {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 14px; margin-bottom: 18px;
  background: var(--brand-50);
  border-radius: var(--r-md);
  font-size: var(--fs-sm);
}
.rd-chip {
  flex: none;
  font-size: 11px; font-weight: 700;
  color: var(--brand-700);
  background: #fff;
  border: 1px solid var(--brand-200);
  padding: 1px 7px; border-radius: var(--r-pill);
}
.rd-title {
  color: var(--ink-800); font-weight: 600;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.rd-section { margin-bottom: 18px; }
.rd-label { font-size: var(--fs-sm); font-weight: 700; color: var(--ink-800); margin-bottom: 10px; }
.rd-label em { color: var(--danger); font-style: normal; }
.rd-hint { font-weight: 400; color: var(--ink-400); font-size: var(--fs-xs); margin-left: 6px; }

.rd-reasons { display: flex; flex-wrap: wrap; gap: 8px; }
.rd-reason {
  padding: 6px 14px;
  border: 1px solid var(--line);
  background: #fff;
  border-radius: var(--r-pill);
  font-size: var(--fs-sm);
  color: var(--ink-600);
  cursor: pointer;
  transition: all var(--dur-fast);
  font-family: inherit;
}
.rd-reason:hover { border-color: var(--brand-300); color: var(--brand-700); }
.rd-reason.on {
  background: var(--brand-600);
  border-color: var(--brand-600);
  color: #fff;
  font-weight: 600;
}

.rd-note {
  display: flex; align-items: flex-start; gap: 7px;
  font-size: var(--fs-xs); color: var(--ink-400); line-height: 1.6;
  background: var(--surface-2);
  padding: 10px 12px; border-radius: var(--r-sm);
}
.rd-note .el-icon { color: var(--brand-500); margin-top: 2px; flex: none; }
</style>
