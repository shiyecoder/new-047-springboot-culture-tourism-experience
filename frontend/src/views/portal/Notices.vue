<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">茶山公告</div>
    <div class="muted" style="margin-bottom:16px">寄送安排、采茶季开放、山路提醒都会在这里发布。</div>

    <div class="card">
      <div v-for="(n, i) in list" :key="n.id" class="row" :class="{ first: i === 0 }" @click="open(n)">
        <div class="dot" style="background:var(--accent)"></div>
        <div class="t">{{ n.title }}</div>
        <div class="sp"></div>
        <div class="muted" style="font-size:12.5px">{{ fmtDate(n.publishAt || n.createTime) }}</div>
      </div>
      <div v-if="!list.length" class="empty">暂无公告</div>
      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination v-model:current-page="page" :page-size="size" :total="total"
                       layout="prev, pager, next" @current-change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="cur.title" width="640px">
      <div class="muted" style="font-size:12.5px;margin-bottom:12px">{{ fmt(cur.publishAt || cur.createTime) }}</div>
      <div class="content" v-html="cur.content"></div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { publicApi } from '@/api'
import { fmt, fmtDate } from '@/utils/format'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const dlg = ref(false)
const cur = ref({})

async function load() {
  const d = await publicApi.notices({ page: page.value, size })
  list.value = d.records || []
  total.value = d.total || 0
}

function open(n) {
  cur.value = n
  dlg.value = true
}

onMounted(load)
</script>

<style scoped>
.row { display: flex; align-items: center; gap: 10px; padding: 12px 0; border-top: 1px dashed var(--line); cursor: pointer; }
.row.first { border-top: 0; }
.row:hover .t { color: var(--brand); }
.row .t { font-size: 14px; }
.row .sp { flex: 1; }
.content { font-size: 14px; line-height: 1.9; color: var(--t1); white-space: pre-wrap; }
</style>
