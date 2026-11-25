<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">我的茶叶</div>
    <div class="muted" style="margin-bottom:16px">明前、雨前两季按认养套餐寄送，收到后可在这里确认签收。</div>

    <div class="card">
      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column label="季节" width="100">
          <template #default="{ row }"><span class="chip">{{ row.season }}</span></template>
        </el-table-column>
        <el-table-column prop="weight" label="重量" width="90">
          <template #default="{ row }">{{ row.weight }} 斤</template>
        </el-table-column>
        <el-table-column prop="adoptNo" label="认养号" min-width="150" />
        <el-table-column prop="trackingNo" label="快递单号" min-width="170">
          <template #default="{ row }">
            <span class="mono">{{ row.trackingNo || '—' }}</span>
            <span v-if="row.expressCompany" class="muted" style="font-size:12px"> · {{ row.expressCompany }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="sendTime" label="寄出时间" min-width="150">
          <template #default="{ row }">{{ row.sendTime ? fmt(row.sendTime) : '待寄' }}</template>
        </el-table-column>
        <el-table-column prop="statusText" label="状态" width="100">
          <template #default="{ row }">
            <span class="st" :class="row.status === 2 ? 'ok' : (row.status === 1 ? 'info' : 'warn')">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" link type="primary" @click="receive(row)">确认签收</el-button>
            <span v-else class="muted" style="font-size:12px">—</span>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="!loading && !list.length" class="empty">还没有寄送记录，认养后每季会自动生成寄送批次</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deliveryApi } from '@/api'
import { fmt } from '@/utils/format'

const list = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    list.value = (await deliveryApi.mine()) || []
  } finally {
    loading.value = false
  }
}

async function receive(row) {
  await ElMessageBox.confirm(`确认已收到「${row.season}」${row.weight} 斤茶叶？`, '确认签收', {
    confirmButtonText: '已收到', cancelButtonText: '还没有'
  })
  await deliveryApi.receive(row.id)
  ElMessage.success('已确认签收')
  load()
}

onMounted(load)
</script>

<style scoped>
.st { font-size: 12.5px; }
.st.ok { color: var(--ok); }
.st.info { color: var(--info); }
.st.warn { color: var(--accent); }
</style>
