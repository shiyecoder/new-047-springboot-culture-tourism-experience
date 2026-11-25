<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="操作描述 / 操作人 / 接口" clearable @keyup.enter="load" />
        <el-select v-model="q.module" placeholder="全部模块" clearable>
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="createTime" label="时间" min-width="160">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column prop="module" label="模块" width="120">
          <template #default="{ row }"><span class="chip">{{ row.module }}</span></template>
        </el-table-column>
        <el-table-column prop="action" label="操作" min-width="150" />
        <el-table-column prop="requestMethod" label="方法" width="90" />
        <el-table-column prop="requestUri" label="接口" min-width="240">
          <template #default="{ row }"><span class="mono" style="font-size:12.5px">{{ row.requestUri }}</span></template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column prop="costMs" label="耗时" width="90">
          <template #default="{ row }">{{ row.costMs }} ms</template>
        </el-table-column>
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
import { logApi, menuApi } from '@/api'
import { fmt } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const modules = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', module: '' })

async function load() {
  loading.value = true
  try {
    const d = await logApi.list(q)
    rows.value = d.records || []
    total.value = d.total || 0
    modules.value = [...new Set(rows.value.map(r => r.module))]
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.module = ''
  q.page = 1
  load()
}

onMounted(load)
</script>
