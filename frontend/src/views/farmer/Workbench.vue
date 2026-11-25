<template>
  <div>
    <div class="kpi-row" style="grid-template-columns:repeat(4,1fr)">
      <div class="stat">
        <div class="k">我负责地块</div>
        <div class="v mono">{{ wb.myPlots || 0 }}</div>
        <div class="d">{{ locText || '尚未分配地块' }}</div>
      </div>
      <div class="stat o">
        <div class="k">待上传农事</div>
        <div class="v mono">{{ weak.length }}</div>
        <div class="d">本月不足 2 条</div>
      </div>
      <div class="stat b">
        <div class="k">本月已记录</div>
        <div class="v mono">{{ wb.monthLogs || 0 }}</div>
        <div class="d">其中 {{ photoCount }} 条带现场照片</div>
      </div>
      <div class="stat g">
        <div class="k">待采摘地块</div>
        <div class="v mono">{{ picking.length }}</div>
        <div class="d">最近记录为施肥或修剪</div>
      </div>
    </div>

    <div class="grid2">
      <div class="card">
        <div class="card-h">
          <h2>待补记录的地块</h2>
          <div class="sp"></div>
          <span class="muted tiny">规则：每块每月 ≥ 2 条</span>
        </div>
        <el-table :data="weak" v-loading="loading" size="small" style="width:100%">
          <el-table-column label="地块" width="110">
            <template #default="{ row }"><span class="mono strong">{{ row.plotNo }}</span></template>
          </el-table-column>
          <el-table-column prop="variety" label="品种" min-width="88" />
          <el-table-column label="本月记录" width="86">
            <template #default="{ row }">
              <span class="chip warn">{{ row.monthLogs }} 条</span>
            </template>
          </el-table-column>
          <el-table-column label="最近一条" min-width="126">
            <template #default="{ row }">
              <span class="muted tiny">
                {{ row.lastDate ? fmtDate(row.lastDate) + ' · ' + (row.lastStage || '农事') : '本月尚无记录' }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="78" align="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="goUpload(row.plotId)">上传</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-if="!weak.length && !loading" class="empty">本月每块地都已完成记录</div>

        <div class="divider"></div>
        <div class="bars">
          <div class="bh">
            <h3>本月作业节点</h3>
            <span class="muted tiny">共 {{ wb.monthLogs || 0 }} 条</span>
          </div>
          <div v-for="s in stageBars" :key="s.value" class="bar">
            <span class="bl">{{ s.label }}</span>
            <i class="bt"><em :style="{ width: s.pct + '%' }"></em></i>
            <span class="bv mono">{{ s.count }}</span>
          </div>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <h2>最近上传</h2>
          <div class="sp"></div>
          <el-button type="primary" size="small" @click="goUpload(null)">+ 上传农事记录</el-button>
        </div>
        <div class="recent">
          <div v-for="r in recent" :key="r.id" class="rc" @click="goUpload(null)">
            <el-image class="rcimg" :src="firstImage(r.images)" :preview-src-list="imgs(r)" fit="cover" />
            <div class="rt">
              <b class="mono">{{ r.plotNo }}</b>
              <span class="chip">{{ r.stageText }}</span>
            </div>
            <div class="rd">{{ fmtDate(r.logDate) }} · {{ r.content }}</div>
          </div>
        </div>
        <div v-if="!recent.length && !loading" class="empty">还没有上传过农事记录</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { statApi, farmLogApi, plotApi } from '@/api'
import { firstImage, fmtDate, thisMonth } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const wb = ref({})
const weak = ref([])
const plots = ref([])
const logs = ref([])

/** 「东坡一垄 8 · 南坡梯田 4」 */
const locText = computed(() => {
  const m = new Map()
  for (const p of plots.value) m.set(p.location, (m.get(p.location) || 0) + 1)
  return [...m.entries()].map(([k, v]) => `${k} ${v}`).join(' · ')
})

const photoCount = computed(() => {
  const ym = thisMonth()
  return logs.value.filter(l => l.images && String(l.logDate).slice(0, 7) === ym).length
})

const recent = computed(() => logs.value.slice(0, 4))

/** 本月四个节点的作业条数，用于左卡的迷你条形图（最快看出哪个环节落下了） */
const stageBars = computed(() => {
  const ym = thisMonth()
  const m = {}
  for (const l of logs.value) {
    if (String(l.logDate).slice(0, 7) === ym) m[l.stage] = (m[l.stage] || 0) + 1
  }
  const defs = [{ value: 1, label: '施肥' }, { value: 2, label: '修剪' }, { value: 3, label: '采摘' }, { value: 4, label: '制茶' }]
  const max = Math.max(1, ...defs.map(d => m[d.value] || 0))
  return defs.map(d => ({ ...d, count: m[d.value] || 0, pct: Math.round(((m[d.value] || 0) * 100) / max) }))
})

/** 最近一条记录停在施肥 / 修剪，说明已进入采摘窗口 */
const picking = computed(() => {
  const seen = new Set()
  const out = []
  for (const l of logs.value) {
    if (seen.has(l.plotId)) continue
    seen.add(l.plotId)
    if (l.stage === 1 || l.stage === 2) out.push(l)
  }
  return out
})

function imgs(r) {
  return r.images ? String(r.images).split(',') : []
}

function goUpload(plotId) {
  router.push({ path: '/my-logs', query: plotId ? { plotId, add: 1 } : { add: 1 } })
}

onMounted(async () => {
  loading.value = true
  try {
    const [w, ins, ps, lg] = await Promise.all([
      statApi.workbench(),
      farmLogApi.insufficient(),
      plotApi.mine(),
      farmLogApi.mine({ page: 1, size: 200 })
    ])
    wb.value = w || {}
    weak.value = ins || []
    plots.value = ps || []
    logs.value = (lg && lg.records) || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.grid2 { display: grid; grid-template-columns: 1.12fr 1fr; gap: 12px; margin-top: 12px; align-items: start; }
.tiny { font-size: 12px; }
.strong { font-weight: 600; }
.chip.warn { background: var(--accent-l); color: var(--accent); }
.recent { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.rc { cursor: pointer; }
.rcimg { width: 100%; aspect-ratio: 4 / 3; border-radius: 10px; background: var(--brand-l); display: block; }
.rt { display: flex; align-items: center; gap: 6px; margin-top: 7px; font-size: 13px; }
.rd { font-size: 12px; color: var(--t3); overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.divider { height: 1px; background: var(--line); margin: 18px 0 14px; }
.bh { display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 10px; }
.bh h3 { font-size: 14px; font-weight: 600; }
.bar { display: flex; align-items: center; gap: 10px; margin-bottom: 9px; }
.bar .bl { width: 34px; font-size: 12.5px; color: var(--t2); flex: none; }
.bar .bt { flex: 1; height: 7px; border-radius: 99px; background: #F0EDE4; overflow: hidden; }
.bar .bt em { display: block; height: 100%; border-radius: 99px; background: linear-gradient(90deg, #4C7A4F, #2F5D3A); }
.bar .bv { width: 26px; text-align: right; font-size: 12.5px; color: var(--t2); flex: none; }
</style>
