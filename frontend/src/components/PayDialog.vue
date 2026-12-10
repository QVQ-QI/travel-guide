<template>
  <el-dialog
    :model-value="visible"
    title="选择支付方式"
    width="420px"
    class="pay-dialog"
    @update:model-value="v => emit('update:visible', v)"
  >
    <div class="pay-body">
      <div class="pay-label">订单金额</div>
      <div class="price pay-amount">¥{{ order?.payAmount }}</div>
      <div class="pay-methods">
        <div :class="['pay-method', { active: payType === 1 }]" @click="payType = 1">
          <span class="pay-icon alipay">支</span>
          <span>支付宝</span>
          <el-icon v-if="payType === 1" class="pay-check"><CircleCheckFilled /></el-icon>
        </div>
        <div :class="['pay-method', { active: payType === 2 }]" @click="payType = 2">
          <span class="pay-icon wechat">微</span>
          <span>微信支付</span>
          <el-icon v-if="payType === 2" class="pay-check"><CircleCheckFilled /></el-icon>
        </div>
      </div>
      <div class="pay-note">毕业设计演示项目，支付为模拟流程，不会产生真实扣款</div>
      <el-button type="primary" size="large" class="pay-confirm" :loading="paying" @click="confirmPay">
        确认支付
      </el-button>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi } from '../api'

const props = defineProps({
  visible: { type: Boolean, default: false },
  order: { type: Object, default: null }
})
const emit = defineEmits(['update:visible', 'paid'])

const payType = ref(1)
const paying = ref(false)

watch(() => props.visible, v => { if (v) payType.value = 1 })

async function confirmPay() {
  if (!props.order) return
  paying.value = true
  try {
    await orderApi.pay(props.order.id, payType.value)
    ElMessage.success('支付成功')
    emit('update:visible', false)
    emit('paid', props.order)
  } finally {
    paying.value = false
  }
}
</script>

<style scoped>
.pay-body { text-align: center; padding: 8px 0; }
.pay-label { color: var(--ink-400); font-size: var(--fs-sm); }
.pay-amount { font-size: 40px; margin: 8px 0 24px; }
.pay-methods { display: flex; gap: 12px; }
.pay-method {
  flex: 1;
  display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 14px;
  border: 2px solid var(--line);
  border-radius: var(--r-md);
  cursor: pointer;
  font-weight: 600;
  transition: border-color var(--dur-fast), background var(--dur-fast);
  position: relative;
}
.pay-method.active { border-color: var(--brand-500); background: var(--brand-50); }
.pay-icon {
  width: 26px; height: 26px; border-radius: 7px; color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 700;
}
.pay-icon.alipay { background: #1677FF; }
.pay-icon.wechat { background: #07C160; }
.pay-check { color: var(--brand-600); position: absolute; right: 8px; top: 8px; font-size: 16px; }
.pay-note { color: var(--ink-400); font-size: var(--fs-xs); margin: 20px 0; line-height: 1.7; }
.pay-confirm { width: 100%; height: 46px; }
</style>
