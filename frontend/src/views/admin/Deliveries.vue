<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="快递单号 / 地址" clearable @keyup.enter="load" />
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="待寄" :value="0" /><el-option label="已寄出" :value="1" /><el-option label="已签收" :value="2" />
        </el-select>
        <el-select v-model="q.season" placeholder="全部季节" clearable>
          <el-option label="明前" value="明前" /><el-option label="雨前" value="雨前" /><el-option label="谷雨" value="谷雨" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="season" label="季节" width="90">
          <template #default="{ row }"><span class="chip">{{ row.season }}</span></template>
        </el-table-column>
        <el-table-column prop="weight" label="重量" width="90">
          <template #default="{ row }">{{ row.weight }} 斤</template>
        </el-table-column>
        <el-table-column prop="adoptNo" label="认养号" min-width="150">
          <template #default="{ row }"><span class="mono">{{ row.adoptNo }}</span></template>
        </el-table-column>
        <el-table-column prop="userName" label="认养人" min-width="100" />
        <el-table-column prop="trackingNo" label="快递单号" min-width="160">
          <template #default="{ row }"><span class="mono">{{ row.trackingNo || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="address" label="收件地址" min-width="220" show-overflow-tooltip />
        <el-table-column prop="sendTime" label="寄出时间" min-width="150">
          <template #default="{ row }">{{ row.sendTime ? fmt(row.sendTime) : '—' }}</template>
        </el-table-column>
        <el-table-column prop="statusText" label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 2 ? 'g' : (row.status === 1 ? 'b' : 'o')">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="openShip(row)">发货</el-button>
            <span v-else class="muted" style="font-size:12px">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" title="回填快递单号发货" width="520px">
      <el-form :model="form" label-position="top">
        <el-form-item label="认养号"><el-input :model-value="form.adoptNo" readonly /></el-form-item>
        <el-form-item label="批次">
          <el-input :model-value="form.season + ' · ' + form.weight + ' 斤'" readonly />
        </el-form-item>
        <el-form-item label="快递公司">
          <el-select v-model="form.expressCompany" style="width:100%">
            <el-option label="顺丰速运" value="顺丰速运" /><el-option label="圆通速递" value="圆通速递" />
            <el-option label="中通快递" value="中通快递" />
          </el-select>
        </el-form-item>
        <el-form-item label="快递单号" required><el-input v-model="form.trackingNo" /></el-form-item>
        <el-form-item label="收件地址"><el-input v-model="form.address" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="ship">确认发货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { deliveryApi } from '@/api'
import { fmt } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const saving = ref(false)
const form = reactive({})
const q = reactive({ page: 1, size: 10, keyword: '', status: null, season: '' })

async function load() {
  loading.value = true
  try {
    const d = await deliveryApi.page(q)
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.status = null
  q.season = ''
  q.page = 1
  load()
}

function openShip(row) {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { ...row, trackingNo: '' })
  dlg.value = true
}

async function ship() {
  if (!form.trackingNo) return ElMessage.warning('请填写快递单号')
  saving.value = true
  try {
    await deliveryApi.ship(form.id, {
      trackingNo: form.trackingNo, expressCompany: form.expressCompany, address: form.address
    })
    ElMessage.success('已发货')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.b { background: #E8EFF2; color: var(--info); }
.tag.o { background: var(--accent-l); color: var(--accent); }
</style>
