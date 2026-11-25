<template>
  <div class="dash" v-loading="loading">
    <div class="kpi-row">
      <div class="stat"><div class="k">在认养地块</div><div class="v mono">{{ k.adoptedPlots || 0 }}</div>
        <div class="d">共 {{ (k.adoptedPlots || 0) + (k.freePlots || 0) }} 块 · 利用率 {{ k.plotUseRate || 0 }}%</div></div>
      <div class="stat g"><div class="k">近 6 月认养收入</div><div class="v mono">{{ money(k.seasonAmount) }}</div>
        <div class="d">生效认养 {{ k.activeAdoptions || 0 }} 单</div></div>
      <div class="stat o"><div class="k">待寄茶叶</div><div class="v mono">{{ k.pendingDeliver || 0 }}</div>
        <div class="d">按季寄送批次</div></div>
      <div class="stat b"><div class="k">今日预约</div><div class="v mono">{{ k.todayBookings || 0 }} 场 / {{ k.todayPeople || 0 }} 人</div>
        <div class="d">待核销 {{ k.pendingVerify || 0 }} 单</div></div>
      <div class="stat p"><div class="k">30 天内到期</div><div class="v mono">{{ k.endingSoon || 0 }}</div>
        <div class="d">需推送续费</div></div>
      <div class="stat"><div class="k">农事记录覆盖</div><div class="v mono">{{ k.coverage || 0 }}%</div>
        <div class="d">本月 {{ k.weakPlots || 0 }} 块不足 2 条</div></div>
    </div>

    <div class="charts">
      <div class="card ch"><div class="card-h"><h2>近 6 月认养金额</h2><div class="sp"></div><span class="muted">元</span></div>
        <div class="cv"><EChart :option="optAmount" /></div></div>
      <div class="card ch"><div class="card-h"><h2>套餐认养占比</h2></div>
        <div class="cv"><EChart :option="optPackage" /></div></div>
      <div class="card ch"><div class="card-h"><h2>农事节点分布</h2></div>
        <div class="cv"><EChart :option="optStage" /></div></div>
      <div class="card ch"><div class="card-h"><h2>近 14 天到园人数</h2></div>
        <div class="cv"><EChart :option="optPeople" /></div></div>
      <div class="card ch"><div class="card-h"><h2>寄送批次状态</h2></div>
        <div class="cv"><EChart :option="optDelivery" /></div></div>
      <div class="card ch"><div class="card-h"><h2>各片区认养状态</h2></div>
        <div class="cv"><EChart :option="optLoc" /></div></div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EChart from '@/components/EChart.vue'
import { statApi } from '@/api'
import { money } from '@/utils/format'

const loading = ref(false)
const k = ref({})
const ch = ref({})
const C = ['#2F5D3A', '#B4763A', '#4A6E7E', '#8C5A4A', '#7C9A6B', '#C9A66B']

const base = computed(() => ({
  grid: { left: 42, right: 12, top: 14, bottom: 24 },
  tooltip: { trigger: 'axis' },
  textStyle: { fontSize: 11.5, color: '#92998D' }
}))

const optAmount = computed(() => ({
  ...base.value,
  xAxis: { type: 'category', data: ch.value.months || [], axisLine: { lineStyle: { color: '#EDEAE1' } }, axisTick: { show: false } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDEAE1' } } },
  series: [{ type: 'bar', barWidth: 22, data: (ch.value.monthAmount || []).map(Number), itemStyle: { color: C[0], borderRadius: [4, 4, 0, 0] } }]
}))

const optPackage = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { orient: 'vertical', right: 6, top: 'center', itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11.5 } },
  color: C,
  series: [{
    type: 'pie', radius: ['52%', '72%'], center: ['36%', '50%'],
    data: ch.value.packagePie || [],
    label: { show: false },
    itemStyle: { borderColor: '#fff', borderWidth: 2 }
  }]
}))

const optStage = computed(() => ({
  ...base.value,
  xAxis: { type: 'category', data: (ch.value.stageBar || []).map(x => x.name), axisLine: { lineStyle: { color: '#EDEAE1' } }, axisTick: { show: false } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDEAE1' } } },
  series: [{ type: 'bar', barWidth: 26, data: (ch.value.stageBar || []).map(x => x.value), itemStyle: { color: C[1], borderRadius: [4, 4, 0, 0] } }]
}))

const optPeople = computed(() => ({
  ...base.value,
  xAxis: { type: 'category', data: ch.value.days || [], axisLine: { lineStyle: { color: '#EDEAE1' } }, axisTick: { show: false } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDEAE1' } } },
  series: [{ type: 'line', smooth: true, symbolSize: 5, data: ch.value.dayPeople || [], itemStyle: { color: C[0] }, areaStyle: { color: 'rgba(47,93,58,.10)' } }]
}))

const optDelivery = computed(() => ({
  ...base.value,
  xAxis: { type: 'category', data: (ch.value.deliveryBar || []).map(x => x.name), axisLine: { lineStyle: { color: '#EDEAE1' } }, axisTick: { show: false } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDEAE1' } } },
  series: [{ type: 'bar', barWidth: 30, data: (ch.value.deliveryBar || []).map((x, i) => ({ value: x.value, itemStyle: { color: C[i % 6], borderRadius: [4, 4, 0, 0] } })) }]
}))

const optLoc = computed(() => ({
  ...base.value,
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  legend: { top: 0, right: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11 } },
  grid: { left: 42, right: 12, top: 26, bottom: 24 },
  xAxis: { type: 'category', data: ch.value.locations || [], axisLine: { lineStyle: { color: '#EDEAE1' } }, axisTick: { show: false } },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EDEAE1' } } },
  series: [
    { name: '已认养', type: 'bar', stack: 'p', barWidth: 24, data: ch.value.locAdopted || [], itemStyle: { color: C[0] } },
    { name: '可认养', type: 'bar', stack: 'p', data: ch.value.locFree || [], itemStyle: { color: '#D8DCD1', borderRadius: [4, 4, 0, 0] } }
  ]
}))

onMounted(async () => {
  loading.value = true
  try {
    const d = await statApi.dashboard()
    k.value = d.kpi || {}
    ch.value = d.charts || {}
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.dash { height: calc(100vh - 90px); display: flex; flex-direction: column; }
.charts { flex: 1; min-height: 0; display: grid; grid-template-columns: repeat(3, 1fr); grid-template-rows: 1fr 1fr; gap: 12px; }
.ch { padding: 12px 16px; display: flex; flex-direction: column; min-height: 0; }
.ch .card-h { margin-bottom: 4px; }
.ch .card-h h2 { font-size: 14.5px; }
.ch .card-h .muted { font-size: 11.5px; }
.cv { flex: 1; min-height: 0; }
</style>
