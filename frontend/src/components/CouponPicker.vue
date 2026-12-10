<template>
  <div class="cp-picker">
    <el-select
      :model-value="modelValue"
      :loading="loading"
      placeholder="不使用优惠券"
      clearable
      style="width: 100%"
      @update:model-value="pick"
    >
      <el-option
        v-for="c in list"
        :key="c.userCouponId"
        :value="c.userCouponId"
        :label="c.name"
        :disabled="!c.usable"
      >
        <div class="opt">
          <span class="opt-name">
            {{ c.name }}
            <em class="opt-desc">{{ c.desc }}</em>
          </span>
          <span :class="['opt-side', { off: !c.usable }]">
            {{ c.usable ? '-¥' + money(c.discount) : c.blockReason }}
          </span>
        </div>
      </el-option>
    </el-select>
    <div class="cp-hint">
      <template v-if="!list.length">暂无可用券，<router-link to="/coupons">去领券中心</router-link></template>
      <template v-else-if="usableCount">共 {{ usableCount }} 张可用，选中后自动抵扣</template>
      <template v-else>本单没有满足条件的券</template>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { couponApi } from '../api'

const props = defineProps({
  modelValue: { type: Number, default: null },
  amount: { type: Number, default: 0 },
  cartIds: { type: String, default: '' },
})
const emit = defineEmits(['update:modelValue', 'update:discount'])

const list = ref([])
const loading = ref(false)
const usableCount = computed(() => list.value.filter(c => c.usable).length)

const money = v => Number(v || 0).toFixed(2)

function pick(v) {
  emit('update:modelValue', v || null)
  const hit = list.value.find(c => c.userCouponId === v)
  emit('update:discount', hit && hit.usable ? Number(hit.discount) : 0)
}

async function load() {
  if (!props.amount) { list.value = []; return }
  loading.value = true
  try {
    list.value = await couponApi.usable(props.amount, props.cartIds || undefined)
    // 金额或票种变了，原来选中的券可能已经不满足条件，此时自动取消选择
    const cur = list.value.find(c => c.userCouponId === props.modelValue)
    if (props.modelValue && (!cur || !cur.usable)) {
      emit('update:modelValue', null)
      emit('update:discount', 0)
    }
  } finally {
    loading.value = false
  }
}

watch(() => [props.amount, props.cartIds], load)
onMounted(load)
</script>

<style scoped>
/* el-form-item__content 是 flex 容器，子项不写 flex 会被内容宽度顶住 */
.cp-picker { flex: 1; min-width: 0; }
.cp-hint { font-size: var(--fs-xs); color: var(--ink-400); margin-top: 6px; line-height: 1.5; }
.cp-hint a { color: var(--accent-600); font-weight: 600; }
.opt { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.opt-name { min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.opt-desc { font-style: normal; color: var(--ink-400); font-size: 12px; margin-left: 6px; }
.opt-side { flex-shrink: 0; color: var(--accent-600); font-family: var(--font-num); font-weight: 700; }
.opt-side.off { color: var(--ink-400); font-weight: 400; font-family: inherit; font-size: 12px; }
</style>
