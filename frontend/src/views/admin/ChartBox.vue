<template>
  <div ref="box" class="adm-chart-box" :style="{ height: height + 'px' }"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import * as echarts from 'echarts/core'
import { LineChart, BarChart, PieChart } from 'echarts/charts'
import {
  GridComponent, TooltipComponent, LegendComponent, TitleComponent, AxisPointerComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'

// 按需注册，避免把整个 echarts 打进包里
echarts.use([
  LineChart, BarChart, PieChart,
  GridComponent, TooltipComponent, LegendComponent, TitleComponent, AxisPointerComponent,
  CanvasRenderer
])

const props = defineProps({
  option: { type: Object, default: null },
  height: { type: Number, default: 280 }
})

const box = ref(null)
let chart = null
let ro = null

function render() {
  if (!chart || !props.option) return
  chart.setOption(props.option, true)
}

onMounted(() => {
  chart = echarts.init(box.value)
  render()
  // 首帧父容器宽度可能还没定下来（栅格塌缩、字体回流），下一帧再校准一次尺寸
  nextTick(() => requestAnimationFrame(() => chart && chart.resize()))
  // 侧边栏折叠、窗口缩放都要跟着重排，用 ResizeObserver 比 window resize 更准
  ro = new ResizeObserver(() => chart && chart.resize())
  ro.observe(box.value)
})

watch(() => props.option, render, { deep: true })

onBeforeUnmount(() => {
  ro && ro.disconnect()
  chart && chart.dispose()
  chart = null
})
</script>
