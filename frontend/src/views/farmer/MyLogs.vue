<template>
  <div>
    <div class="card">
      <div class="card-h">
        <h2>我的农事记录</h2>
        <div class="sp"></div>
        <el-tag v-if="weakCount" type="warning" effect="plain">本月 {{ weakCount }} 块地记录不足 2 条</el-tag>
        <el-button type="primary" @click="openAdd()"><Icon name="plus" :size="15" /> 上传农事记录</el-button>
      </div>
      <div class="filters">
        <el-select v-model="q.plotId" placeholder="全部地块" clearable>
          <el-option v-for="p in plots" :key="p.id" :label="p.plotNo + ' · ' + p.variety" :value="p.id" />
        </el-select>
        <el-select v-model="q.stage" placeholder="全部节点" clearable>
          <el-option v-for="s in stages" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-date-picker v-model="q.month" type="month" placeholder="按月份筛选" value-format="YYYY-MM" />
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="现场照片" width="82">
          <template #default="{ row }">
            <el-image class="thumb" :src="firstImage(row.images)" :preview-src-list="imgList(row.images)" fit="cover" />
          </template>
        </el-table-column>
        <el-table-column label="地块" width="112">
          <template #default="{ row }"><span class="mono strong">{{ row.plotNo }}</span></template>
        </el-table-column>
        <el-table-column prop="location" label="片区" width="102" />
        <el-table-column label="农事节点" width="98">
          <template #default="{ row }"><span class="chip" :class="stageClass(row.stage)">{{ row.stageText }}</span></template>
        </el-table-column>
        <el-table-column prop="content" label="作业内容" min-width="300" show-overflow-tooltip />
        <el-table-column label="作业日期" width="112">
          <template #default="{ row }"><span class="mono">{{ fmtDate(row.logDate) }}</span></template>
        </el-table-column>
        <el-table-column label="操作" width="76" align="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <span class="muted">共 {{ total }} 条记录</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" title="上传农事记录" width="560px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="地块" required>
          <el-select v-model="form.plotId" placeholder="选择地块" style="width:100%">
            <el-option v-for="p in plots" :key="p.id" :label="p.plotNo + ' · ' + p.variety + ' · ' + p.location" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="农事节点" required>
          <el-radio-group v-model="form.stage">
            <el-radio-button v-for="s in stages" :key="s.value" :label="s.value">{{ s.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="作业日期">
          <el-date-picker v-model="form.logDate" type="date" value-format="YYYY-MM-DD" style="width:200px" />
        </el-form-item>
        <el-form-item label="作业内容" required>
          <el-input v-model="form.content" type="textarea" :rows="3" maxlength="500" show-word-limit
                    placeholder="例：一芽一叶开采，露水干后上山，今日采 12 斤" />
        </el-form-item>
        <el-form-item label="现场照片">
          <div class="ups">
            <div v-for="(u, i) in form.images" :key="u" class="up">
              <img :src="u" alt="">
              <i class="del" @click="form.images.splice(i, 1)">×</i>
            </div>
            <el-upload v-if="form.images.length < 3" :action="UPLOAD_URL" :headers="headers"
                       :data="{ bizType: 'farmlog' }" :show-file-list="false" :on-success="onUpload">
              <div class="upbtn">+ 照片</div>
            </el-upload>
          </div>
          <div class="muted tiny" style="width:100%">最多 3 张，jpg/png，单张 ≤ 20MB</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交记录</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { farmLogApi, plotApi, dictApi, UPLOAD_URL } from '@/api'
import { firstImage, fmtDate, today } from '@/utils/format'

const route = useRoute()
const rows = ref([])
const total = ref(0)
// 初值为 true：首帧先显示 loading 遮罩，避免数据没回来时先闪一下「暂无数据」
const loading = ref(true)
const saving = ref(false)
const dlg = ref(false)
const plots = ref([])
const stages = ref([])
const weakCount = ref(0)
const q = reactive({ page: 1, size: 10, plotId: null, stage: null, month: '' })
const form = reactive({ plotId: null, stage: 1, logDate: today(), content: '', images: [] })

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

function imgList(v) {
  return v ? String(v).split(',') : []
}

function stageClass(s) {
  return { 1: 'o', 2: '', 3: 'g', 4: 'p' }[s] || ''
}

async function load() {
  loading.value = true
  try {
    const d = await farmLogApi.mine({
      page: q.page, size: q.size,
      stage: q.stage || undefined,
      plotId: q.plotId || undefined
    })
    let list = d.records || []
    // 月份在本地过滤：/api/farm-log/mine 只按节点筛选，避免为演示再加参数
    if (q.month) list = list.filter(r => String(r.logDate).slice(0, 7) === q.month)
    rows.value = list
    total.value = q.month ? list.length : (d.total || 0)
  } finally {
    loading.value = false
  }
}

function reset() {
  q.plotId = null
  q.stage = null
  q.month = ''
  q.page = 1
  load()
}

function openAdd(plotId) {
  form.plotId = plotId || q.plotId || (plots.value[0] && plots.value[0].id) || null
  form.stage = 1
  form.logDate = today()
  form.content = ''
  form.images = []
  dlg.value = true
}

function onUpload(res) {
  if (res.code === 200) form.images.push(res.data.url)
  else ElMessage.error(res.message || '上传失败')
}

async function save() {
  if (!form.plotId) return ElMessage.warning('请选择地块')
  if (!form.content.trim()) return ElMessage.warning('请填写本次作业内容')
  saving.value = true
  try {
    await farmLogApi.add({ ...form })
    ElMessage.success('已提交，认养人可在生长动态中看到')
    dlg.value = false
    q.page = 1
    await load()
    weakCount.value = ((await farmLogApi.insufficient()) || []).length
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除 ${row.plotNo} 在 ${fmtDate(row.logDate)} 的记录？`, '删除确认', { type: 'warning' })
  await farmLogApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  const [ps, st, weak] = await Promise.all([
    plotApi.mine(),
    dictApi.one('farmStage'),
    farmLogApi.insufficient()
  ])
  plots.value = ps || []
  stages.value = st || []
  weakCount.value = (weak || []).length
  if (route.query.plotId) q.plotId = Number(route.query.plotId)
  await load()
  if (route.query.add) openAdd(route.query.plotId ? Number(route.query.plotId) : null)
})
</script>

<style scoped>
.tiny { font-size: 12px; }
.strong { font-weight: 600; }
.chip.g { background: #E6F0E7; color: var(--ok); }
.chip.p { background: #F0E7E4; color: var(--clay); }
.ups { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.up { position: relative; width: 84px; height: 64px; border-radius: 10px; overflow: hidden; border: 1px solid var(--line); }
.up img { width: 100%; height: 100%; object-fit: cover; display: block; }
.up .del { position: absolute; right: 2px; top: 2px; width: 17px; height: 17px; line-height: 15px; text-align: center;
  background: rgba(0, 0, 0, .55); color: #fff; border-radius: 50%; font-style: normal; font-size: 13px; cursor: pointer; }
.upbtn { width: 84px; height: 64px; border: 1px dashed var(--line); border-radius: 10px; display: grid; place-items: center;
  color: var(--t3); font-size: 12.5px; cursor: pointer; background: #FBFAF6; }
.upbtn:hover { border-color: var(--brand); color: var(--brand); }
</style>
