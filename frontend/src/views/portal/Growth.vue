<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">生长动态</div>
    <div class="muted" style="margin-bottom:16px">茶农按施肥、修剪、采摘、制茶四个节点上传，公开动态不显示具体认养人信息。</div>

    <div class="card">
      <div v-for="(l, i) in list" :key="l.id" class="item" :class="{ first: i === 0 }">
        <img :src="firstImage(l.images)" :alt="l.plotNo">
        <div class="body">
          <div class="h">
            <span class="chip">{{ l.stageText }}</span>
            <span class="mono muted" style="font-size:12px">{{ l.plotNo }} · {{ l.location }}</span>
            <div class="sp"></div>
            <span class="muted" style="font-size:12px">{{ fmtDate(l.logDate) }}</span>
          </div>
          <div class="t">{{ l.content }}</div>
          <div class="muted" style="font-size:12px">{{ l.operatorName }} · {{ l.variety }}</div>
        </div>
      </div>
      <div v-if="!list.length" class="empty">暂无动态</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { publicApi } from '@/api'
import { fmtDate, firstImage } from '@/utils/format'

const list = ref([])

onMounted(async () => {
  list.value = (await publicApi.logs(20)) || []
})
</script>

<style scoped>
.item { display: flex; gap: 16px; padding: 16px 0; border-top: 1px dashed var(--line); }
.item.first { border-top: 0; padding-top: 0; }
.item img { width: 172px; height: 129px; border-radius: 10px; object-fit: cover; background: var(--brand-l); }
.body { flex: 1; }
.h { display: flex; align-items: center; gap: 8px; }
.h .sp { flex: 1; }
.t { margin: 8px 0 6px; font-size: 15px; }
</style>
