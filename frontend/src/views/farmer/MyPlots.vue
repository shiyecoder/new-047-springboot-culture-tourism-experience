<template>
  <div>
    <div class="kpi-row" style="grid-template-columns:repeat(4,1fr)">
      <div class="stat">
        <div class="k">我负责地块</div>
        <div class="v mono">{{ plots.length }}</div>
        <div class="d">{{ locations.length }} 个片区</div>
      </div>
      <div class="stat g">
        <div class="k">已认养</div>
        <div class="v mono">{{ adopted }}</div>
        <div class="d">认养人正在跟踪生长</div>
      </div>
      <div class="stat b">
        <div class="k">本月记录</div>
        <div class="v mono">{{ monthLogs }}</div>
        <div class="d">全部地块合计</div>
      </div>
      <div class="stat o">
        <div class="k">待补记录</div>
        <div class="v mono">{{ weakCount }}</div>
        <div class="d">本月不足 2 条</div>
      </div>
    </div>

    <div class="card">
      <div class="filters">
        <el-input v-model="kw" placeholder="地块编号 / 品种" clearable @keyup.enter="apply" />
        <el-select v-model="loc" placeholder="全部片区" clearable>
          <el-option v-for="l in locations" :key="l" :label="l" :value="l" />
        </el-select>
        <el-radio-group v-model="mode" size="default">
          <el-radio-button label="card">卡片</el-radio-button>
          <el-radio-button label="table">表格</el-radio-button>
        </el-radio-group>
        <el-button type="primary" @click="apply">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <span class="muted tiny">点击任一地块查看作业详情</span>
      </div>

      <div v-if="mode === 'card'" class="cards" v-loading="loading">
        <div v-for="p in paged" :key="p.id" class="pcard" @click="open(p)">
          <img :src="p.image" :alt="p.plotNo">
          <div class="b">
            <div class="r1">
              <b class="mono">{{ p.plotNo }}</b>
              <span class="chip" :class="{ o: p.status !== 1, f: p.status === 1 }">{{ p.statusText }}</span>
            </div>
            <div class="r2 muted">{{ p.variety }} · {{ p.area }} 亩 · 海拔 {{ p.altitude }} m</div>
            <div class="r3">
              <i class="dm" :class="p.monthLogs >= 2 ? 'ok' : 'warn'"></i>
              本月 {{ p.monthLogs }} 条记录
            </div>
          </div>
        </div>
      </div>

      <el-table v-else :data="paged" v-loading="loading" style="width:100%">
        <el-table-column label="照片" width="74">
          <template #default="{ row }">
            <el-image class="thumb" :src="row.image" fit="cover" />
          </template>
        </el-table-column>
        <el-table-column label="地块" width="112">
          <template #default="{ row }"><span class="mono strong">{{ row.plotNo }}</span></template>
        </el-table-column>
        <el-table-column prop="variety" label="品种" min-width="90" />
        <el-table-column prop="location" label="片区" min-width="100" />
        <el-table-column prop="area" label="面积（亩）" width="106" />
        <el-table-column prop="altitude" label="海拔（m）" width="100" />
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <span class="chip" :class="{ o: row.status !== 1 }">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="本月记录" width="100">
          <template #default="{ row }">
            <span :class="row.monthLogs >= 2 ? 'st-ok' : 'st-warn'">{{ row.monthLogs }} 条</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="82" align="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="open(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="mode === 'card' && !paged.length && !loading" class="empty">没有符合条件的地块</div>

      <div class="pager">
        <span class="muted">共 {{ filtered.length }} 块地</span>
        <el-pagination v-model:current-page="page" v-model:page-size="size" :total="filtered.length"
                       :page-sizes="[8, 12, 24]" layout="sizes, prev, pager, next, jumper" />
      </div>
    </div>

    <el-drawer v-model="dlg" :title="cur.plotNo || '地块详情'" size="540px">
      <div v-if="cur.id" class="detail">
        <img class="dimg" :src="cur.image" :alt="cur.plotNo">
        <div class="dgrid">
          <div><span class="muted tiny">品种</span><b>{{ cur.variety }}</b></div>
          <div><span class="muted tiny">片区</span><b>{{ cur.location }}</b></div>
          <div><span class="muted tiny">面积</span><b>{{ cur.area }} 亩</b></div>
          <div><span class="muted tiny">海拔</span><b>{{ cur.altitude }} m</b></div>
          <div><span class="muted tiny">当前状态</span><b>{{ cur.statusText }}</b></div>
          <div><span class="muted tiny">本月记录</span><b :class="cur.monthLogs >= 2 ? 'st-ok' : 'st-warn'">{{ cur.monthLogs }} 条</b></div>
        </div>

        <div class="card-h" style="margin:22px 0 12px"><h2>最近作业</h2><div class="sp"></div>
          <el-button type="primary" size="small" @click="goLogs(cur.id)">上传记录</el-button>
        </div>
        <div class="tl">
          <div v-for="l in (cur.logs || [])" :key="l.id" class="tli">
            <div class="tld"><span class="mono">{{ fmtDate(l.logDate) }}</span><span class="chip">{{ stageText(l.stage) }}</span></div>
            <div class="tlc">{{ l.content }}</div>
            <el-image v-if="l.images" class="tlimg" :src="firstImage(l.images)" :preview-src-list="imgs(l)" fit="cover" />
          </div>
          <div v-if="!(cur.logs || []).length" class="empty">这块地还没有作业记录</div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { plotApi } from '@/api'
import { firstImage, fmtDate, stageText } from '@/utils/format'

const router = useRouter()
const plots = ref([])
const loading = ref(false)
const kw = ref('')
const loc = ref('')
const mode = ref('card')
const page = ref(1)
const size = ref(8)
const dlg = ref(false)
const cur = ref({})

const adopted = computed(() => plots.value.filter(p => p.status === 1).length)
const monthLogs = computed(() => plots.value.reduce((s, p) => s + (p.monthLogs || 0), 0))
const weakCount = computed(() => plots.value.filter(p => p.status !== 2 && (p.monthLogs || 0) < 2).length)

const locations = computed(() => [...new Set(plots.value.map(p => p.location).filter(Boolean))])

const filtered = computed(() => {
  const k = kw.value.trim()
  return plots.value.filter(p => {
    if (loc.value && p.location !== loc.value) return false
    if (!k) return true
    return (p.plotNo || '').includes(k) || (p.variety || '').includes(k)
  })
})

const paged = computed(() => {
  const s = (page.value - 1) * size.value
  return filtered.value.slice(s, s + size.value)
})

function apply() {
  page.value = 1
}

function reset() {
  kw.value = ''
  loc.value = ''
  page.value = 1
}

function imgs(l) {
  return l.images ? String(l.images).split(',') : []
}

async function open(row) {
  cur.value = await plotApi.detail(row.id)
  dlg.value = true
}

function goLogs(plotId) {
  router.push({ path: '/my-logs', query: { plotId, add: 1 } })
}

onMounted(async () => {
  loading.value = true
  try {
    plots.value = (await plotApi.mine()) || []
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.tiny { font-size: 12px; }
.strong { font-weight: 600; }
.chip.f { background: var(--brand-l); color: var(--brand-d); }
.cards { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.pcard { background: #fff; border: 1px solid var(--line); border-radius: 14px; overflow: hidden; cursor: pointer; transition: .18s; }
.pcard:hover { transform: translateY(-3px); box-shadow: var(--sh2); border-color: #D6D0BE; }
.pcard img { width: 100%; aspect-ratio: 4 / 3; object-fit: cover; display: block; background: var(--brand-l); }
.pcard .b { padding: 10px 12px 12px; }
.pcard .r1 { display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: 13.5px; }
.pcard .r2 { font-size: 12px; margin-top: 3px; }
.pcard .r3 { font-size: 12px; color: var(--t2); margin-top: 6px; display: flex; align-items: center; }
.dm { width: 6px; height: 6px; border-radius: 50%; margin-right: 6px; display: inline-block; }
.dm.ok { background: var(--ok); }
.dm.warn { background: var(--accent); }
.detail .dimg { width: 100%; aspect-ratio: 3 / 2; object-fit: cover; border-radius: 12px; background: var(--brand-l); }
.dgrid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 16px; margin-top: 16px; }
.dgrid b { display: block; font-weight: 600; font-size: 13.5px; }
.tl { border-left: 2px solid var(--line); padding-left: 14px; }
.tli { position: relative; padding-bottom: 16px; }
.tli::before { content: ''; position: absolute; left: -21px; top: 5px; width: 8px; height: 8px; border-radius: 50%; background: var(--brand); }
.tld { display: flex; align-items: center; gap: 8px; font-size: 12.5px; color: var(--t2); }
.tlc { font-size: 13px; margin-top: 3px; }
.tlimg { width: 108px; aspect-ratio: 4 / 3; border-radius: 8px; margin-top: 6px; display: block; }
</style>
