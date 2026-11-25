<template>
  <div>
    <div class="kpi-row" style="grid-template-columns:repeat(4,1fr)">
      <div v-for="s in stages" :key="s.value" class="stat" :class="cls(s.value)">
        <div class="k">{{ s.label }}</div>
        <div class="v mono">{{ monthCount[s.value] || 0 }}</div>
        <div class="d">本月作业条数</div>
      </div>
    </div>

    <div class="hgrid">
      <div class="card">
        <div class="card-h">
          <h2>我的地块</h2>
          <div class="sp"></div>
          <span class="muted tiny">四点即四季节点</span>
        </div>
        <div class="plist">
          <div v-for="p in plots" :key="p.id" class="pitem" :class="{ on: cur && cur.id === p.id }" @click="pick(p)">
            <div class="pl">
              <b class="mono">{{ p.plotNo }}</b>
              <span class="muted tiny">{{ p.variety }} · {{ p.location }}</span>
            </div>
            <i class="dots">
              <em v-for="s in 4" :key="s" :class="{ on: hasStage(p.id, s) }" :title="stageText(s)"></em>
            </i>
          </div>
          <div v-if="!plots.length && !loading" class="empty">尚未分配地块</div>
        </div>
      </div>

      <div class="card">
        <div class="card-h">
          <h2>{{ cur ? cur.plotNo + ' 采制进度' : '采制进度' }}</h2>
          <div class="sp"></div>
          <span v-if="cur" class="chip">{{ cur.variety }} · {{ cur.area }} 亩</span>
        </div>

        <div v-if="cur">
          <!-- 四个节点按「本月是否有该类作业」点亮，不用 el-steps 的 active：
               它只能按顺序推进，会误导成「施肥没做但显示已完成」 -->
          <div class="steps">
            <div v-for="(s, i) in stages" :key="s.value" class="step" :class="{ done: hasStage(cur.id, s.value) }">
              <i v-if="i < stages.length - 1" class="sl"></i>
              <div class="sc"><Icon :name="hasStage(cur.id, s.value) ? 'check' : 'clock'" :size="14" /></div>
              <div class="st">{{ s.label }}</div>
              <div class="sd tiny">{{ hasStage(cur.id, s.value) ? '本月已记录' : '待记录' }}</div>
            </div>
          </div>

          <div class="hint">
            <Icon name="clock" :size="14" />
            <span v-if="doneCount === 4">四个节点本月均有记录，采制链条完整。</span>
            <span v-else-if="doneCount === 0">本月还没有作业记录，建议先补一条施肥或修剪记录。</span>
            <span v-else>已完成 {{ doneCount }} / 4 个节点，下一步：{{ stageText(nextStage) }}。</span>
          </div>

          <div class="card-h" style="margin:20px 0 12px">
            <h2 style="font-size:15px">该地块作业记录</h2>
            <div class="sp"></div>
            <el-button type="primary" size="small" @click="goLogs">+ 上传记录</el-button>
          </div>

          <div class="tl">
            <div v-for="l in myLogs" :key="l.id" class="tli">
              <div class="tld">
                <span class="mono">{{ fmtDate(l.logDate) }}</span>
                <span class="chip" :class="stageClass(l.stage)">{{ l.stageText }}</span>
                <span v-if="recentAgo(l.logDate)" class="muted tiny">{{ recentAgo(l.logDate) }}</span>
              </div>
              <div class="tlc">{{ l.content }}</div>
              <el-image v-if="l.images" class="tlimg" :src="firstImage(l.images)" :preview-src-list="imgList(l.images)" fit="cover" />
            </div>
            <div v-if="!myLogs.length && !loading" class="empty">这块地还没有作业记录</div>
          </div>
        </div>
        <div v-else class="empty">左侧选择一块地查看采制进度</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { plotApi, farmLogApi, dictApi } from '@/api'
import { firstImage, fmtDate, fromNow, stageText } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const plots = ref([])
const logs = ref([])
const stages = ref([])
const cur = ref(null)

const stageClass = s => ({ 1: 'o', 2: '', 3: 'g', 4: 'p' }[s] || '')
const cls = s => ({ 1: 'o', 2: '', 3: 'g', 4: 'p' }[s] || '')

function imgList(v) {
  return v ? String(v).split(',') : []
}

const monthLogs = computed(() => {
  const ym = new Date().toISOString().slice(0, 7)
  return logs.value.filter(l => String(l.logDate).slice(0, 7) === ym)
})

const monthCount = computed(() => {
  const m = {}
  for (const l of monthLogs.value) m[l.stage] = (m[l.stage] || 0) + 1
  return m
})

function hasStage(plotId, s) {
  return monthLogs.value.some(l => l.plotId === plotId && l.stage === s)
}

const doneCount = computed(() => (cur.value ? stages.value.filter(s => hasStage(cur.value.id, s.value)).length : 0))
const nextStage = computed(() => {
  const miss = stages.value.find(s => cur.value && !hasStage(cur.value.id, s.value))
  return miss ? miss.value : 4
})

const myLogs = computed(() => (cur.value ? logs.value.filter(l => l.plotId === cur.value.id).slice(0, 8) : []))

/** 相对时间只在两天内显示，更早的直接看日期，避免日期后重复一个同样的日期 */
function recentAgo(v) {
  const ago = fromNow(v)
  return /^\d{4}-/.test(ago) ? '' : ago
}

function pick(p) {
  cur.value = p
}

function goLogs() {
  router.push({ path: '/my-logs', query: { plotId: cur.value && cur.value.id, add: 1 } })
}

onMounted(async () => {
  loading.value = true
  try {
    const [ps, lg, st] = await Promise.all([
      plotApi.mine(),
      farmLogApi.mine({ page: 1, size: 200 }),
      dictApi.one('farmStage')
    ])
    plots.value = ps || []
    logs.value = (lg && lg.records) || []
    stages.value = st || []
    cur.value = plots.value[0] || null
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.tiny { font-size: 12px; }
.hgrid { display: grid; grid-template-columns: 330px 1fr; gap: 12px; margin-top: 12px; align-items: start; }
.plist { display: flex; flex-direction: column; gap: 2px; max-height: 560px; overflow: auto; }
.pitem { display: flex; align-items: center; gap: 10px; padding: 9px 10px; border-radius: 10px; cursor: pointer; border: 1px solid transparent; }
.pitem:hover { background: #FBFAF6; }
.pitem.on { background: var(--brand-l); border-color: #CFDECB; }
.pl { flex: 1; min-width: 0; }
.pl b { font-size: 13px; display: block; font-weight: 600; }
.pl .tiny { display: block; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.dots { display: flex; gap: 4px; font-style: normal; flex: none; }
.dots em { width: 8px; height: 8px; border-radius: 50%; background: #E4E1D6; display: block; }
.dots em.on { background: var(--brand); }
.steps { display: flex; margin: 6px 0 4px; }
.step { flex: 1; position: relative; text-align: center; padding-top: 4px; }
.step .sc { width: 28px; height: 28px; margin: 0 auto 7px; border-radius: 50%; display: grid; place-items: center;
  background: #F0EDE4; color: var(--t3); border: 1px solid #E4E1D6; position: relative; z-index: 1; }
.step.done .sc { background: var(--brand); border-color: var(--brand); color: #fff; }
.step .st { font-size: 13.5px; font-weight: 600; }
.step .sd { font-size: 11.5px; }
.step.done .sd { color: var(--ok); }
.step .sl { position: absolute; top: 18px; left: 50%; width: 100%; height: 2px; background: #E4E1D6; z-index: 0; }
.step.done .sl { background: #CFDECB; }
.hint { display: flex; align-items: center; gap: 7px; margin-top: 18px; padding: 9px 12px; border-radius: 10px;
  background: var(--accent-l); color: var(--accent); font-size: 12.5px; }
.chip.g { background: #E6F0E7; color: var(--ok); }
.chip.p { background: #F0E7E4; color: var(--clay); }
.tl { border-left: 2px solid var(--line); padding-left: 14px; }
.tli { position: relative; padding-bottom: 15px; }
.tli::before { content: ''; position: absolute; left: -21px; top: 5px; width: 8px; height: 8px; border-radius: 50%; background: var(--brand); }
.tld { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--t2); }
.tlc { font-size: 13px; margin-top: 3px; }
.tlimg { width: 116px; aspect-ratio: 4 / 3; border-radius: 8px; margin-top: 6px; display: block; }
</style>
