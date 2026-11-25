<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">采茶体验</div>
    <div class="muted" style="margin-bottom:16px">按采茶季开放，选日期与人数后支付定金，到园扫码核销领取采茶工具。</div>

    <div class="filters">
      <el-select v-model="season" placeholder="全部采茶季" clearable @change="load">
        <el-option v-for="s in seasons" :key="s" :label="s" :value="s" />
      </el-select>
      <el-input v-model="keyword" placeholder="课程名称" clearable @keyup.enter="load" />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="grid3">
      <div v-for="c in list" :key="c.id" class="card course" @click="$router.push('/portal/course/' + c.id)">
        <img :src="c.cover" :alt="c.name">
        <div class="cb">
          <div class="crow">
            <b>{{ c.name }}</b>
            <span class="chip">{{ c.season }}</span>
          </div>
          <div class="muted" style="font-size:12.5px;margin:6px 0 8px">{{ c.intro }}</div>
          <div class="cmeta">
            <span>{{ c.duration }} 分钟</span><span>每日 {{ c.capacity }} 人</span>
            <span :class="c.nextDate ? 'ok' : 'muted'">{{ c.nextDate ? '最近可约 ' + fmtDate(c.nextDate) : '近期已满' }}</span>
          </div>
          <div class="cfoot">
            <span class="price mono">{{ money(c.price) }}</span><span class="muted" style="font-size:12px"> / 人</span>
            <div class="sp"></div>
            <el-button type="primary" size="small">预约</el-button>
          </div>
        </div>
      </div>
      <div v-if="!list.length" class="empty" style="grid-column:span 3">暂无开放中的课程</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { courseApi } from '@/api'
import { money, fmtDate } from '@/utils/format'

const list = ref([])
const season = ref('')
const keyword = ref('')
const seasons = ['明前', '雨前', '谷雨', '秋茶']

async function load() {
  list.value = (await courseApi.list({ season: season.value || undefined, keyword: keyword.value || undefined })) || []
}

function reset() {
  season.value = ''
  keyword.value = ''
  load()
}

onMounted(load)
</script>

<style scoped>
.grid3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.course { padding: 0; overflow: hidden; cursor: pointer; transition: .18s; }
.course:hover { transform: translateY(-3px); box-shadow: var(--sh2); }
.course img { width: 100%; aspect-ratio: 4/3; object-fit: cover; display: block; background: var(--brand-l); }
.cb { padding: 14px 16px 16px; }
.crow { display: flex; align-items: center; gap: 8px; }
.crow b { font-size: 15px; }
.cmeta { display: flex; gap: 12px; font-size: 12px; color: var(--t3); }
.cmeta .ok { color: var(--ok); }
.cfoot { display: flex; align-items: center; margin-top: 12px; }
.cfoot .sp { flex: 1; }
.price { color: var(--accent); font-weight: 600; font-size: 17px; }
</style>
