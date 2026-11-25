<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.plotNo" placeholder="地块编号" clearable @keyup.enter="load" />
        <el-select v-model="q.stage" placeholder="全部节点" clearable>
          <el-option v-for="s in stages" :key="s.value" :label="s.label" :value="s.value" />
        </el-select>
        <el-date-picker v-model="q.month" type="month" placeholder="选择月份" value-format="YYYY-MM" style="width:200px" />
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-tag type="warning" effect="plain">本月 {{ weakCount }} 块地记录不足 2 条</el-tag>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="照片" width="76">
          <template #default="{ row }">
            <el-image class="thumb" :src="firstImage(row.images)" :preview-src-list="imgList(row.images)" fit="cover" />
          </template>
        </el-table-column>
        <el-table-column prop="plotNo" label="地块" min-width="110">
          <template #default="{ row }"><span class="mono">{{ row.plotNo }}</span></template>
        </el-table-column>
        <el-table-column prop="location" label="片区" min-width="100" />
        <el-table-column prop="stageText" label="节点" width="90">
          <template #default="{ row }"><span class="chip">{{ row.stageText }}</span></template>
        </el-table-column>
        <el-table-column prop="content" label="作业内容" min-width="320" show-overflow-tooltip />
        <el-table-column prop="operatorName" label="记录人" width="100" />
        <el-table-column prop="logDate" label="作业日期" width="120" />
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { farmLogApi, dictApi } from '@/api'
import { firstImage } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const stages = ref([])
const weakCount = ref(0)
const q = reactive({ page: 1, size: 10, plotId: null, stage: null, month: '', plotNo: '' })

function imgList(v) {
  return v ? String(v).split(',') : []
}

async function load() {
  loading.value = true
  try {
    const d = await farmLogApi.page({ page: q.page, size: q.size, stage: q.stage || undefined, month: q.month || undefined })
    rows.value = d.records || []
    total.value = d.total || 0
    // 前端再按地块编号过滤，避免为这个演示字段单开接口参数
    if (q.plotNo) rows.value = rows.value.filter(r => (r.plotNo || '').includes(q.plotNo))
  } finally {
    loading.value = false
  }
}

function reset() {
  q.plotNo = ''
  q.stage = null
  q.month = ''
  q.page = 1
  load()
}

onMounted(async () => {
  load()
  stages.value = (await dictApi.one('farmStage')) || []
  const weak = (await farmLogApi.insufficient()) || []
  weakCount.value = weak.length
})
</script>

<style scoped>
.thumb { width: 44px; height: 34px; border-radius: 6px; }
</style>
