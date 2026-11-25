<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">我的预约</div>
    <div class="muted" style="margin-bottom:16px">到园时出示预约号，由茶园核销后领取采茶工具。</div>

    <div class="filters">
      <el-select v-model="status" placeholder="全部状态" clearable @change="load">
        <el-option label="待核销" :value="0" />
        <el-option label="已核销" :value="1" />
        <el-option label="已取消" :value="2" />
      </el-select>
      <el-button type="primary" @click="load">查询</el-button>
    </div>

    <div class="list">
      <div v-for="b in list" :key="b.id" class="card row">
        <img :src="b.cover" alt="">
        <div class="info">
          <div class="r1">
            <b>{{ b.courseName }}</b>
            <span class="tag" :class="b.status === 0 ? 'b' : (b.status === 1 ? 'g' : 'm')">{{ b.statusText }}</span>
            <span class="chip">{{ b.season }}</span>
          </div>
          <div class="muted" style="font-size:12.5px;margin-top:4px">
            预约号 <span class="mono">{{ b.bookingNo }}</span> · 到园 {{ fmtDate(b.visitDate) }} · {{ b.peopleCount }} 人
          </div>
          <div class="muted" style="font-size:12.5px">
            联系人 {{ b.contactName }} {{ b.contactPhone }} · 定金 {{ money(b.deposit) }}
            <span v-if="b.verifyTime"> · 核销于 {{ fmt(b.verifyTime) }}</span>
          </div>
        </div>
        <div class="act">
          <el-button v-if="b.status === 0" size="small" @click="cancel(b)">取消预约</el-button>
          <div v-if="b.status === 0" class="code mono">{{ b.bookingNo.slice(-4) }}</div>
        </div>
      </div>
      <div v-if="!list.length" class="card empty">还没有预约记录，去「采茶体验」看看 ›</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi } from '@/api'
import { money, fmt, fmtDate } from '@/utils/format'

const list = ref([])
const status = ref(null)

async function load() {
  const d = await bookingApi.mine({ page: 1, size: 20, status: status.value ?? undefined })
  list.value = d.records || []
}

async function cancel(b) {
  await ElMessageBox.confirm(`确认取消 ${fmtDate(b.visitDate)} 的「${b.courseName}」预约？`, '取消预约', {
    type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '再想想'
  })
  await bookingApi.cancel(b.id)
  ElMessage.success('已取消预约')
  load()
}

onMounted(load)
</script>

<style scoped>
.list { display: flex; flex-direction: column; gap: 12px; }
.row { display: flex; gap: 16px; align-items: center; padding: 14px 18px; }
.row img { width: 116px; height: 87px; border-radius: 10px; object-fit: cover; background: var(--brand-l); }
.info { flex: 1; }
.r1 { display: flex; align-items: center; gap: 8px; }
.r1 b { font-size: 15.5px; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.b { background: #E8EFF2; color: var(--info); }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
.act { text-align: center; }
.code { margin-top: 6px; font-size: 20px; letter-spacing: 3px; color: var(--brand); font-weight: 600; }
</style>
