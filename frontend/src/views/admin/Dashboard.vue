<template>
  <div>
    <div class="adm-page-head">
      <div>
        <h1>数据看板</h1>
        <p>近 14 天运营概览 · 指标由订单、支付与内容表实时聚合</p>
      </div>
      <div style="display:flex;align-items:center;gap:10px">
        <el-tag effect="plain" round size="small">
          <el-icon><Timer /></el-icon> {{ updatedAt }} 更新
        </el-tag>
      </div>
    </div>

    <!-- ============ 指标带：去卡片化，一条紧凑横向带 ============ -->
    <div class="dash-strip">
      <div class="dash-metric">
        <div class="ic"><el-icon><Tickets /></el-icon></div>
        <div class="body">
          <div class="label">订单总数</div>
          <div class="num">{{ c.orders ?? '—' }}</div>
          <div class="foot">
            本周 <b>{{ c.weekOrders ?? 0 }}</b> 单
            <span v-if="delta" :class="delta.cls">{{ delta.text }}</span>
            <span v-if="delta">较上周</span>
          </div>
        </div>
      </div>

      <div class="dash-metric">
        <div class="ic"><el-icon><Wallet /></el-icon></div>
        <div class="body">
          <div class="label">累计成交额</div>
          <div class="num money">¥{{ fmtMoney(c.revenue) }}</div>
          <div class="foot">
            本周 <b>¥{{ fmtMoney(c.weekRevenue) }}</b>
            <span>· 支付率 {{ c.payRate ?? 0 }}%</span>
          </div>
        </div>
      </div>

      <div class="dash-metric">
        <div class="ic"><el-icon><User /></el-icon></div>
        <div class="body">
          <div class="label">注册用户</div>
          <div class="num">{{ c.users ?? '—' }}</div>
          <div class="foot">已支付订单 {{ c.paidOrder ?? 0 }} 笔</div>
        </div>
      </div>

      <div class="dash-metric dash-metric-link" @click="$router.push('/admin/guides')">
        <div class="ic"><el-icon><Reading /></el-icon></div>
        <div class="body">
          <div class="label">待审攻略</div>
          <div class="num" :class="{ hot: c.pendingGuides }">{{ c.pendingGuides ?? 0 }}</div>
          <div class="foot">
            <span>共 {{ c.guides ?? 0 }} 篇 · 去审核</span>
            <el-icon><ArrowRight /></el-icon>
          </div>
        </div>
      </div>
    </div>

    <!-- ============ 趋势主图：通栏独占一行 ============ -->
    <div class="adm-card adm-chart dash-trend">
      <div class="adm-chart-title">订单量与成交额趋势<span>近 14 天</span></div>
      <ChartBox :option="trendOpt" :height="300" />
    </div>

    <!-- ============ 三列分布：状态 / 支付 / 景点榜 ============ -->
    <div class="adm-grid c-3">
      <div class="adm-card adm-chart">
        <div class="adm-chart-title">攻略状态分布<span>共 {{ c.guides ?? 0 }} 篇</span></div>
        <ChartBox :option="guidePieOpt" :height="248" />
      </div>

      <div class="adm-card adm-chart">
        <div class="adm-chart-title">支付方式<span>已支付订单</span></div>
        <ChartBox v-if="hasPay" :option="payOpt" :height="248" />
        <el-empty v-else description="暂无支付记录" :image-size="70" />
      </div>

      <div class="adm-card adm-chart">
        <div class="adm-chart-title">景点销量 TOP<span>按已支付订单统计</span></div>
        <ChartBox v-if="topSpots.length" :option="spotOpt" :height="248" />
        <el-empty v-else description="暂无成交数据" :image-size="70" />
      </div>
    </div>

    <!-- ============ 热门攻略：通栏横向榜单 ============ -->
    <div class="adm-card dash-hot">
      <div class="adm-card-head">
        <h3>热门攻略</h3>
        <span class="hint">浏览 + 点赞×3 + 收藏×4</span>
      </div>
      <div class="dash-hot-grid">
        <div
          v-for="(g, i) in hotGuides"
          :key="g.id"
          class="adm-rank-item"
          @click="openGuide(g.id)"
        >
          <span class="adm-rank-no">{{ i + 1 }}</span>
          <div class="adm-rank-main">
            <div class="t">{{ g.title }}</div>
            <div class="m">{{ g.author }} · 浏览 {{ g.viewCount }} · 赞 {{ g.likeCount }}</div>
          </div>
          <span class="adm-rank-val">{{ g.viewCount }}</span>
        </div>
        <el-empty v-if="!hotGuides.length" description="还没有已通过的攻略" :image-size="60" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import ChartBox from './ChartBox.vue'
import { adminApi } from '../../api'

const router = useRouter()
const c = ref({})
const trend = ref({ labels: [], orders: [], revenue: [], users: [] })
const guideStatus = ref([])
const orderStatus = ref([])
const payType = ref([])
const topSpots = ref([])
const hotGuides = ref([])
const updatedAt = ref('--:--')

const fmtMoney = v => Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 2 })

const orderDelta = computed(() => {
  const cur = c.value.weekOrders || 0
  const prev = c.value.prevWeekOrders || 0
  if (!prev) return null
  return Math.round(((cur - prev) / prev) * 100)
})

// 上周样本太小（<3 单）时百分比没有意义，干脆不显示，避免出现「↑600%」这种噪声
const delta = computed(() => {
  const prev = c.value.prevWeekOrders || 0
  const cur = c.value.weekOrders || 0
  if (!prev) return cur > 0 ? { text: '新增', cls: 'up' } : null
  if (prev < 3) return null
  return {
    text: `${orderDelta.value >= 0 ? '↑' : '↓'} ${Math.abs(orderDelta.value)}%`,
    cls: orderDelta.value >= 0 ? 'up' : 'down'
  }
})

const hasPay = computed(() => payType.value.some(p => p.value > 0))

async function load() {
  const data = await adminApi.overview()
  c.value = data.cards || {}
  trend.value = data.trend || { labels: [], orders: [], revenue: [] }
  guideStatus.value = data.guideStatus || []
  orderStatus.value = data.orderStatus || []
  payType.value = data.payType || []
  topSpots.value = data.topSpots || []
  hotGuides.value = data.hotGuides || []
  updatedAt.value = new Date().toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const AXIS_LABEL = { color: '#8AA099', fontSize: 11 }
const SPLIT_LINE = { lineStyle: { color: '#EDF5F2' } }

const trendOpt = computed(() => ({
  tooltip: {
    trigger: 'axis',
    axisPointer: { type: 'shadow' },
    backgroundColor: 'rgba(8,60,54,.92)',
    borderWidth: 0,
    textStyle: { color: '#fff', fontSize: 12 },
    formatter: p => {
      const i = p[0].dataIndex
      const rev = Number(trend.value.revenue[i] || 0)
      return `${trend.value.labels[i]}<br/>订单 ${p[0].value} 笔<br/>成交 ¥${rev.toFixed(2)}<br/>新增用户 ${trend.value.users?.[i] ?? 0} 人`
    }
  },
  legend: {
    right: 0, top: 0, itemWidth: 10, itemHeight: 10, icon: 'roundRect',
    textStyle: { color: '#5C746E', fontSize: 12 }
  },
  grid: { left: 6, right: 6, top: 46, bottom: 2, containLabel: true },
  xAxis: {
    type: 'category', data: trend.value.labels, boundaryGap: true,
    axisLine: { lineStyle: { color: '#DCEAE5' } },
    axisTick: { show: false },
    axisLabel: AXIS_LABEL
  },
  yAxis: [
    { type: 'value', minInterval: 1, axisLabel: AXIS_LABEL, splitLine: SPLIT_LINE, axisLine: { show: false } },
    { type: 'value', axisLabel: AXIS_LABEL, splitLine: { show: false }, axisLine: { show: false } }
  ],
  series: [
    {
      name: '订单量', type: 'bar', data: trend.value.orders,
      barWidth: 11,
      itemStyle: {
        borderRadius: [5, 5, 0, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: '#16B299' }, { offset: 1, color: '#B5ECDF' }]
        }
      }
    },
    {
      name: '成交额', type: 'line', yAxisIndex: 1, data: trend.value.revenue,
      smooth: true, symbol: 'circle', symbolSize: 6, showSymbol: false,
      lineStyle: { width: 2.4, color: '#12B79C' },
      itemStyle: { color: '#12B79C', borderColor: '#fff', borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear', x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [{ offset: 0, color: 'rgba(18,183,156,.18)' }, { offset: 1, color: 'rgba(18,183,156,0)' }]
        }
      }
    }
  ]
}))

const guidePieOpt = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 篇（{d}%）' },
  legend: {
    bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, itemGap: 14,
    textStyle: { color: '#5C746C', fontSize: 12 }
  },
  color: ['#12B79C', '#149A82', '#D96A5B', '#8AA199'],
  series: [{
    type: 'pie',
    radius: ['50%', '71%'],
    center: ['50%', '44%'],
    avoidLabelOverlap: true,
    itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
    label: { show: false },
    labelLine: { show: false },
    emphasis: { scale: true, scaleSize: 6, label: { show: true, fontSize: 14, fontWeight: 700, color: '#16332D', formatter: '{b}\n{c} 篇' } },
    data: guideStatus.value.filter(d => d.value > 0)
  }]
}))

const payOpt = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c} 笔（{d}%）' },
  legend: {
    bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8,
    textStyle: { color: '#5C746C', fontSize: 12 }
  },
  color: ['#149A82', '#3FD0B3', '#0F7A68', '#8AA199'],
  series: [{
    type: 'pie',
    radius: ['46%', '68%'],
    center: ['50%', '42%'],
    itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
    label: { show: false },
    labelLine: { show: false },
    emphasis: { scale: true, scaleSize: 6 },
    data: payType.value.filter(d => d.value > 0)
  }]
}))

const spotOpt = computed(() => {
  const rows = [...topSpots.value].reverse()
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, formatter: p => `${p[0].name}<br/>售出 ${p[0].value} 张` },
    grid: { left: 4, right: 44, top: 8, bottom: 2, containLabel: true },
    xAxis: { type: 'value', minInterval: 1, axisLabel: AXIS_LABEL, splitLine: SPLIT_LINE, axisLine: { show: false } },
    yAxis: {
      type: 'category', data: rows.map(r => r.name),
      axisLine: { show: false }, axisTick: { show: false },
      axisLabel: { color: '#335047', fontSize: 12 }
    },
    series: [{
      type: 'bar', data: rows.map(r => r.qty), barWidth: 13,
      itemStyle: {
        borderRadius: [0, 7, 7, 0],
        color: {
          type: 'linear', x: 0, y: 0, x2: 1, y2: 0,
          colorStops: [{ offset: 0, color: '#82DDC7' }, { offset: 1, color: '#149A82' }]
        }
      },
      label: { show: true, position: 'right', color: '#5C746C', fontSize: 11, formatter: '{c} 张' }
    }]
  }
})

function openGuide(id) {
  window.open(`/guide/${id}`, '_blank')
}

function onRefresh() { load() }

onMounted(() => {
  load()
  window.addEventListener('admin:refresh', onRefresh)
})
onBeforeUnmount(() => window.removeEventListener('admin:refresh', onRefresh))
</script>
