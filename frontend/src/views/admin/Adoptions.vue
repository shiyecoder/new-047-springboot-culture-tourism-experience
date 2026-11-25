<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="认养号 / 认养人" clearable @keyup.enter="load" />
        <el-select v-model="q.packageId" placeholder="全部套餐" clearable>
          <el-option v-for="p in packages" :key="p.id" :label="p.name" :value="p.id" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="生效中" :value="1" /><el-option label="已到期" :value="2" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button :type="onlyEnding ? 'warning' : 'default'" @click="toggleEnding">
          30 天内到期{{ kpi.endingSoon ? '（' + kpi.endingSoon + '）' : '' }}
        </el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="adoptNo" label="认养号" min-width="160">
          <template #default="{ row }"><span class="mono">{{ row.adoptNo }}</span></template>
        </el-table-column>
        <el-table-column prop="userName" label="认养人" min-width="100" />
        <el-table-column prop="packageName" label="套餐" min-width="110" />
        <el-table-column prop="plotIds" label="地块" min-width="190">
          <template #default="{ row }"><span class="mono" style="font-size:12.5px">{{ row.plotIds }}</span></template>
        </el-table-column>
        <el-table-column label="期限" min-width="190">
          <template #default="{ row }">
            <span class="mono" style="font-size:12.5px">{{ row.startDate }} ~ {{ row.endDate }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="110">
          <template #default="{ row }"><span class="price mono">{{ money(row.amount) }}</span></template>
        </el-table-column>
        <el-table-column label="本月农事" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.logEnough ? 'g' : 'c'">{{ row.monthLogTotal || 0 }} 条</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'g' : 'm'">{{ row.statusText }}</span>
            <div v-if="row.status === 1 && row.daysLeft <= 30" class="muted" style="font-size:11px">{{ row.daysLeft }} 天后到期</div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="detail(row)">详情</el-button>
              <el-button link type="primary" @click="openShip(row)">寄送</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>

    <!-- 认养详情 -->
    <el-drawer v-model="drawer" title="认养详情" size="620px">
      <div v-if="cur.id" class="dwrap">
        <div class="dhead">
          <div>
            <div class="dno mono">{{ cur.adoptNo }}</div>
            <div style="margin-top:4px">
              <span class="tag g">{{ cur.packageName }}</span>
              <span class="tag" :class="cur.status === 1 ? 'g' : 'm'">{{ cur.statusText }}</span>
            </div>
          </div>
          <div class="dright">
            <div class="muted" style="font-size:12px">金额</div>
            <div class="price mono">{{ money(cur.amount) }}</div>
          </div>
        </div>
        <div class="dinfo">
          <div><span>认养人</span><b>{{ cur.userName }} · {{ cur.userPhone }}</b></div>
          <div><span>认养期</span><b class="mono">{{ cur.startDate }} ~ {{ cur.endDate }}（剩 {{ cur.daysLeft }} 天）</b></div>
          <div><span>地块</span><b class="mono">{{ cur.plotIds }}</b></div>
          <div><span>证书编号</span><b class="mono">{{ cur.certificateNo }}</b></div>
        </div>

        <div class="sec">地块与本月记录</div>
        <div v-for="p in cur.plots" :key="p.plotNo" class="prow">
          <img :src="p.image" alt="">
          <div style="flex:1">
            <b class="mono">{{ p.plotNo }}</b>
            <div class="muted" style="font-size:12px">{{ p.location }} · {{ p.variety }} · {{ p.area }} ㎡</div>
          </div>
          <span class="tag" :class="p.monthLogs >= 2 ? 'g' : 'c'">本月 {{ p.monthLogs }} 条</span>
        </div>

        <div class="sec">生长记录</div>
        <el-timeline v-if="cur.logs && cur.logs.length">
          <el-timeline-item v-for="l in cur.logs.slice(0, 8)" :key="l.id" :timestamp="l.logDate" placement="top">
            <div><span class="chip">{{ l.stageText }}</span> <span class="mono muted" style="font-size:12px">{{ l.plotNo }}</span></div>
            <div style="font-size:13px;margin-top:4px">{{ l.content }}</div>
            <div class="muted" style="font-size:12px">{{ l.operatorName }}</div>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="empty">暂无记录</div>

        <div class="sec">寄送批次</div>
        <el-table :data="cur.deliveries || []" size="small">
          <el-table-column prop="season" label="季节" width="80" />
          <el-table-column prop="weight" label="重量" width="80">
            <template #default="{ row }">{{ row.weight }} 斤</template>
          </el-table-column>
          <el-table-column prop="trackingNo" label="单号" min-width="150">
            <template #default="{ row }"><span class="mono">{{ row.trackingNo || '—' }}</span></template>
          </el-table-column>
          <el-table-column prop="statusText" label="状态" width="90" />
        </el-table>
      </div>
    </el-drawer>

    <!-- 寄送 -->
    <el-dialog v-model="shipDlg" title="回填快递单号" width="520px">
      <el-form :model="ship" label-position="top">
        <el-form-item label="认养号">
          <el-input :model-value="shipAdopt" readonly />
        </el-form-item>
        <el-form-item label="待寄批次">
          <el-select v-model="ship.id" style="width:100%" placeholder="选择批次">
            <el-option v-for="d in shipList" :key="d.id" :value="d.id"
                       :label="d.season + ' · ' + d.weight + ' 斤 · ' + d.statusText" />
          </el-select>
        </el-form-item>
        <el-form-item label="快递公司">
          <el-select v-model="ship.expressCompany" style="width:100%">
            <el-option label="顺丰速运" value="顺丰速运" /><el-option label="圆通速递" value="圆通速递" />
            <el-option label="中通快递" value="中通快递" />
          </el-select>
        </el-form-item>
        <el-form-item label="快递单号" required><el-input v-model="ship.trackingNo" placeholder="如 SF1234567890123" /></el-form-item>
        <el-form-item label="收件地址"><el-input v-model="ship.address" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doShip">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adoptionApi, packageApi, deliveryApi, statApi } from '@/api'
import { money } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const drawer = ref(false)
const shipDlg = ref(false)
const saving = ref(false)
const cur = ref({})
const packages = ref([])
const onlyEnding = ref(false)
const kpi = ref({})
const shipList = ref([])
const shipAdopt = ref('')
const ship = reactive({ id: null, trackingNo: '', expressCompany: '顺丰速运', address: '' })
const q = reactive({ page: 1, size: 10, keyword: '', packageId: null, status: null })

async function load() {
  loading.value = true
  try {
    const d = await adoptionApi.page({ ...q, endingSoon: onlyEnding.value })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.packageId = null
  q.status = null
  q.page = 1
  onlyEnding.value = false
  load()
}

function toggleEnding() {
  onlyEnding.value = !onlyEnding.value
  q.page = 1
  load()
}

async function detail(row) {
  cur.value = await adoptionApi.detail(row.id)
  drawer.value = true
}

async function openShip(row) {
  const d = await adoptionApi.detail(row.id)
  cur.value = d
  shipAdopt.value = d.adoptNo
  shipList.value = (d.deliveries || []).filter(x => x.status === 0)
  ship.id = shipList.value.length ? shipList.value[0].id : null
  ship.trackingNo = ''
  ship.address = shipList.value.length ? (shipList.value[0].address || '') : ''
  if (!shipList.value.length) return ElMessage.warning('该认养暂无待寄批次')
  shipDlg.value = true
}

async function doShip() {
  if (!ship.id) return ElMessage.warning('请选择待寄批次')
  if (!ship.trackingNo) return ElMessage.warning('请填写快递单号')
  saving.value = true
  try {
    await deliveryApi.ship(ship.id, { ...ship })
    ElMessage.success('已发货')
    shipDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  load()
  packages.value = (await packageApi.list()) || []
  try {
    const d = await statApi.workbench()
    kpi.value = d || {}
  } catch (e) { kpi.value = {} }
})
</script>

<style scoped>
.price { color: var(--accent); font-weight: 600; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.c { background: #F6E9E4; color: var(--clay); }
.tag.m { background: #F1F0EB; color: var(--t3); }
.dwrap { padding-bottom: 20px; }
.dhead { display: flex; justify-content: space-between; align-items: flex-start; padding-bottom: 12px; border-bottom: 1px solid var(--line); }
.dno { font-size: 17px; font-weight: 600; }
.dinfo { margin: 14px 0 4px; font-size: 13px; }
.dinfo > div { display: flex; justify-content: space-between; padding: 5px 0; }
.dinfo span { color: var(--t3); }
.sec { font-size: 14px; font-weight: 600; margin: 18px 0 10px; padding-left: 8px; border-left: 3px solid var(--brand); }
.prow { display: flex; gap: 10px; align-items: center; padding: 8px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.prow img { width: 46px; height: 36px; border-radius: 6px; object-fit: cover; }
</style>
