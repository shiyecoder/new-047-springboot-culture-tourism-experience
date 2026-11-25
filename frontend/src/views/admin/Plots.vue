<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="地块编号 / 品种" clearable @keyup.enter="load" />
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option v-for="s in statusOpts" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-select v-model="q.location" placeholder="全部片区" clearable>
          <el-option v-for="l in locations" :key="l" :label="l" :value="l" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button type="primary" @click="openAdd">新增地块</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="地块图" width="70">
          <template #default="{ row }"><img class="thumb" :src="row.image" alt=""></template>
        </el-table-column>
        <el-table-column prop="plotNo" label="地块编号" min-width="120">
          <template #default="{ row }"><span class="mono">{{ row.plotNo }}</span></template>
        </el-table-column>
        <el-table-column prop="location" label="片区" min-width="110" />
        <el-table-column prop="area" label="面积" width="100">
          <template #default="{ row }">{{ row.area }} ㎡</template>
        </el-table-column>
        <el-table-column prop="variety" label="茶树品种" min-width="110" />
        <el-table-column prop="altitude" label="海拔" width="90">
          <template #default="{ row }">{{ row.altitude }} m</template>
        </el-table-column>
        <el-table-column prop="farmerName" label="负责茶农" min-width="100" />
        <el-table-column prop="statusText" label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'o' : (row.status === 2 ? 'm' : 'g')">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="detail(row)">记录</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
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

    <!-- 新增/编辑 -->
    <el-dialog v-model="dlg" :title="form.id ? '编辑地块' : '新增地块'" width="640px">
      <el-form :model="form" label-position="top">
        <div class="g2">
          <el-form-item label="地块编号" required>
            <el-input v-model="form.plotNo" placeholder="如 TC-A-013" />
          </el-form-item>
          <el-form-item label="所属片区">
            <el-select v-model="form.location" style="width:100%" allow-create filterable placeholder="选择或输入片区">
              <el-option v-for="l in locations" :key="l" :label="l" :value="l" />
            </el-select>
          </el-form-item>
          <el-form-item label="面积（㎡）" required>
            <el-input-number v-model="form.area" :min="10" :max="9999" style="width:100%" />
          </el-form-item>
          <el-form-item label="茶树品种" required>
            <el-select v-model="form.variety" style="width:100%" allow-create filterable>
              <el-option v-for="v in varieties" :key="v" :label="v" :value="v" />
            </el-select>
          </el-form-item>
          <el-form-item label="海拔（米）">
            <el-input-number v-model="form.altitude" :min="0" :max="3000" style="width:100%" />
          </el-form-item>
          <el-form-item label="负责茶农">
            <el-select v-model="form.farmerId" style="width:100%" placeholder="选择茶农">
              <el-option v-for="f in farmers" :key="f.id" :label="f.realName + ' · ' + f.phone" :value="f.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%">
              <el-option v-for="s in statusOpts" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="地块照片">
            <el-upload :action="UPLOAD_URL" :headers="headers" :data="{ bizType: 'plot' }"
                       :show-file-list="false" :on-success="onUpload">
              <img v-if="form.image" :src="form.image" class="upimg" alt="">
              <div v-else class="upbtn">上传照片</div>
            </el-upload>
          </el-form-item>
        </div>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 地块记录 -->
    <el-dialog v-model="ddlg" :title="'地块记录 · ' + (cur.plotNo || '')" width="720px">
      <div class="dh">
        <img :src="cur.image" class="bigthumb" alt="">
        <div>
          <div>{{ cur.location }} · {{ cur.variety }} · {{ cur.area }} ㎡ · {{ cur.altitude }} m</div>
          <div class="muted" style="font-size:12.5px">负责茶农 {{ cur.farmerName }} · 本月 {{ cur.monthLogs }} 条记录</div>
        </div>
      </div>
      <el-table :data="cur.logs || []" size="small">
        <el-table-column label="节点" width="90">
          <template #default="{ row }"><span class="chip">{{ row.stageText || stageName(row.stage) }}</span></template>
        </el-table-column>
        <el-table-column prop="content" label="作业内容" min-width="240" />
        <el-table-column prop="logDate" label="日期" width="110" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { plotApi, userApi, dictApi, UPLOAD_URL } from '@/api'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const ddlg = ref(false)
const saving = ref(false)
const cur = ref({})
const farmers = ref([])
const locations = ref([])
const statusOpts = ref([])
const varieties = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', status: null, location: '' })
const form = reactive({})

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

function stageName(s) { return { 1: '施肥', 2: '修剪', 3: '采摘', 4: '制茶' }[s] || '农事' }

async function load() {
  loading.value = true
  try {
    const d = await plotApi.page(q)
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.status = null
  q.location = ''
  q.page = 1
  load()
}

function fill(src) {
  for (const k of Object.keys(form)) delete form[k]
  Object.assign(form, src)
}

function openAdd() {
  fill({ plotNo: '', area: 120, variety: '龙井 43', altitude: 420, location: '东坡一垄', farmerId: null, status: 0, image: '/uploads/seed/plot/01.jpg', remark: '' })
  dlg.value = true
}

function openEdit(row) {
  fill({ ...row })
  dlg.value = true
}

async function detail(row) {
  cur.value = await plotApi.detail(row.id)
  ddlg.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) await plotApi.update(form.id, form)
    else await plotApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除地块 ${row.plotNo}？已认养的地块不建议删除。`, '删除确认', { type: 'warning' })
  await plotApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

function onUpload(res) {
  if (res.code === 200) form.image = res.data.url
}

onMounted(async () => {
  load()
  farmers.value = (await userApi.farmers()) || []
  locations.value = (await plotApi.locations()) || []
  statusOpts.value = (await dictApi.one('plotStatus')) || []
  varieties.value = (await dictApi.one('variety'))?.map(x => x.label) || []
})
</script>

<style scoped>
.g2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.upimg { width: 120px; height: 90px; border-radius: 10px; object-fit: cover; border: 1px solid var(--line); }
.upbtn { width: 120px; height: 90px; border: 1px dashed var(--line); border-radius: 10px; display: grid; place-items: center; color: var(--t3); font-size: 12.5px; }
.bigthumb { width: 132px; height: 99px; border-radius: 10px; object-fit: cover; }
.dh { display: flex; gap: 14px; align-items: center; margin-bottom: 12px; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.o { background: var(--accent-l); color: var(--accent); }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
</style>
