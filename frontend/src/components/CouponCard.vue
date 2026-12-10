<template>
  <div class="coupon" :class="[tone, { off: disabled }]">
    <!-- 左侧面额：满减显示金额，折扣显示折数 -->
    <div class="cp-left">
      <div class="cp-face">
        <template v-if="c.type === 2">
          <span class="cp-num">{{ zhe }}</span><span class="cp-unit">折</span>
        </template>
        <template v-else>
          <span class="cp-unit">¥</span><span class="cp-num">{{ money(c.discountValue) }}</span>
        </template>
      </div>
      <div class="cp-cond">{{ condText }}</div>
    </div>

    <div class="cp-body">
      <div class="cp-name">{{ c.name }}</div>
      <div class="cp-scope">
        <el-icon><component :is="c.scope === 1 ? Location : Tickets" /></el-icon>
        {{ scopeText }}
      </div>
      <div class="cp-time">{{ timeText }}</div>
      <div v-if="c.remark" class="cp-remark">{{ c.remark }}</div>
    </div>

    <div class="cp-right">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Location, Tickets } from '@element-plus/icons-vue'

const props = defineProps({
  c: { type: Object, required: true },
  disabled: { type: Boolean, default: false },
  // 过期券用灰色调，避免和可用的券混在一起看错
  tone: { type: String, default: 'live' },
})

const money = v => Number(v || 0).toFixed(2).replace(/\.00$/, '')

const zhe = computed(() => {
  const n = Number(props.c.discountValue || 0) * 10
  return String(Number(n.toFixed(1)))
})

const condText = computed(() => {
  const t = Number(props.c.threshold || 0)
  return t > 0 ? `满 ${money(t)} 可用` : '无门槛'
})

const scopeText = computed(() =>
  props.c.scope === 1 ? `仅限 ${props.c.scopeName || '指定景点'}` : '全场通用')

const timeText = computed(() => {
  const v = props.c.expireTime || props.c.endTime
  if (!v) return ''
  const d = new Date(v)
  const p = n => String(n).padStart(2, '0')
  const day = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
  if (props.c.status === 2) return `已于 ${day} 过期`
  return `有效期至 ${day}`
})
</script>

<style scoped>
.coupon {
  --page-bg: var(--bg);
  display: flex;
  align-items: stretch;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--r-lg);
  overflow: hidden;
  position: relative;
  transition: box-shadow .22s ease, transform .22s ease;
}
.coupon:hover { box-shadow: var(--shadow-md, 0 8px 24px rgba(11, 79, 69, .08)); transform: translateY(-2px); }
.coupon.off { filter: grayscale(1); opacity: .62; }
.coupon.off:hover { transform: none; box-shadow: none; }

/* 左侧面额区 */
.cp-left {
  width: 116px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 16px 8px;
  background: linear-gradient(158deg, var(--brand-700), var(--brand-500));
  color: #fff;
  position: relative;
}
.coupon.used .cp-left { background: linear-gradient(158deg, #6E7F75, #93A198); }
.coupon.expired .cp-left { background: linear-gradient(158deg, #8A938D, #AEB6B1); }

/* 券面与右侧内容之间的两个凹口，做出"撕票"的形 */
.cp-left::before,
.cp-left::after {
  content: '';
  position: absolute;
  right: -7px;
  width: 14px; height: 14px;
  border-radius: 50%;
  background: var(--page-bg);
  z-index: 2;
}
.cp-left::before { top: -7px; }
.cp-left::after { bottom: -7px; }

.cp-face { display: flex; align-items: baseline; gap: 1px; font-family: var(--font-num); }
.cp-num { font-size: 34px; font-weight: 800; line-height: 1; letter-spacing: -.5px; }
.cp-unit { font-size: 15px; font-weight: 700; }
.cp-cond { font-size: 11px; opacity: .9; letter-spacing: .2px; }

/* 右侧内容区 */
.cp-body {
  flex: 1;
  min-width: 0;
  padding: 14px 14px 14px 18px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 5px;
  border-left: 1px dashed var(--line);
}
.cp-name {
  font-size: var(--fs-md);
  font-weight: 700;
  color: var(--ink-900);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.cp-scope {
  display: inline-flex; align-items: center; gap: 4px;
  font-size: var(--fs-xs); color: var(--brand-600);
}
.cp-time { font-size: var(--fs-xs); color: var(--ink-400); font-family: var(--font-num); }
.cp-remark {
  font-size: var(--fs-xs); color: var(--ink-400);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.cp-right {
  display: flex; align-items: center; justify-content: center;
  padding: 0 16px 0 4px; flex-shrink: 0;
}

@media (max-width: 560px) {
  .cp-left { width: 96px; }
  .cp-num { font-size: 28px; }
  .cp-body { padding: 12px 10px 12px 14px; }
  .cp-right { padding: 0 12px 0 2px; }
  .cp-remark { display: none; }
}
</style>
