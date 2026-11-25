<template>
  <div class="wrap">
    <!-- 首屏：茶山大图 + 认养主张 -->
    <section class="hero">
      <img :src="'/brand/hero.jpg'" alt="茶山">
      <div class="mask"></div>
      <div class="in">
        <h1>一片茶山，认养一年</h1>
        <p>从春分到霜降，每月收到农事记录与现场照片；明前、雨前两季茶叶寄到家，随时可到园采茶。</p>
        <router-link class="btn action" to="/portal/packages">选择认养套餐</router-link>
        <router-link class="btn ghost" to="/portal/courses">预约采茶体验</router-link>
      </div>
      <div class="hero-stats">
        <div><b class="mono">{{ data.adoptedPlots || 0 }}</b><span>块地已认养</span></div>
        <div><b class="mono">{{ data.freePlots || 0 }}</b><span>块地可认养</span></div>
        <div><b class="mono">{{ data.packages?.length || 0 }}</b><span>个认养套餐</span></div>
      </div>
    </section>

    <!-- 当季可认养 -->
    <div class="sec-h">
      <h2>当季可认养</h2>
      <span class="muted" style="font-size:12.5px">2026 明前批次 · 剩余 {{ data.freePlots || 0 }} 块</span>
      <div class="sp"></div>
      <router-link to="/portal/packages" style="font-size:13px;color:var(--brand)">全部套餐 ›</router-link>
    </div>
    <div class="grid4">
      <div v-for="p in (data.packages || []).slice(0, 4)" :key="p.id" class="pcard" @click="goPackage(p)">
        <img :src="p.cover" :alt="p.name">
        <div class="b">
          <b>{{ p.name }}</b>
          <div class="muted" style="font-size:12.5px">{{ p.plotCount }} 块地 · 年产 {{ p.yearOutput }}</div>
          <div style="margin-top:8px">
            <span class="price mono">{{ money(p.price) }}</span>
            <span class="muted" style="font-size:12px"> / 年</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 最近生长记录 -->
    <div class="sec-h">
      <h2>最近的生长记录</h2>
      <div class="sp"></div>
      <router-link to="/portal/growth" style="font-size:13px;color:var(--brand)">全部动态 ›</router-link>
    </div>
    <div class="grid3">
      <div v-for="l in (data.logs || []).slice(0, 3)" :key="l.id" class="card logcard">
        <img :src="firstImage(l.images)" :alt="l.plotNo">
        <div class="lb">
          <span class="chip">{{ l.stageText }} · {{ l.plotNo }}</span>
          <div class="t">{{ l.content }}</div>
          <div class="muted" style="font-size:12.5px">{{ fmtDate(l.logDate) }} · {{ l.operatorName }}</div>
        </div>
      </div>
    </div>

    <!-- 采茶体验 -->
    <div class="sec-h">
      <h2>采茶体验 · 本周可约</h2>
      <div class="sp"></div>
      <router-link to="/portal/courses" style="font-size:13px;color:var(--brand)">课程日历 ›</router-link>
    </div>
    <div class="grid4">
      <div v-for="c in (data.courses || []).slice(0, 4)" :key="c.id" class="pcard" @click="$router.push('/portal/course/' + c.id)">
        <img :src="c.cover" :alt="c.name">
        <div class="b">
          <b>{{ c.name }}</b>
          <div class="muted" style="font-size:12.5px">
            {{ c.nextDate ? '最近可约 ' + fmtDate(c.nextDate) : '近期已约满' }} · {{ c.duration }} 分钟
          </div>
          <div style="margin-top:8px">
            <span class="price mono">{{ money(c.price) }}</span>
            <span class="muted" style="font-size:12px"> / 人</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 公告 -->
    <div class="sec-h"><h2>茶山公告</h2><div class="sp"></div>
      <router-link to="/portal/notices" style="font-size:13px;color:var(--brand)">更多 ›</router-link></div>
    <div class="card">
      <div v-for="(n, i) in (data.notices || [])" :key="n.id" class="notice-line" :class="{ first: i === 0 }">
        <span class="dot" style="background:var(--accent)"></span>
        <span class="nt">{{ n.title }}</span>
        <span class="sp"></span>
        <span class="muted" style="font-size:12.5px">{{ fmtDate(n.publishAt || n.createTime) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { publicApi } from '@/api'
import { money, fmtDate, firstImage } from '@/utils/format'

const router = useRouter()
const data = ref({})

function goPackage(p) {
  router.push('/portal/packages')
}

onMounted(async () => {
  data.value = (await publicApi.home()) || {}
})
</script>

<style scoped>
.hero { position: relative; height: 340px; border-radius: 18px; overflow: hidden; background: var(--brand); }
.hero > img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.hero .mask { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(18, 40, 24, .88), rgba(18, 40, 24, .25)); }
.hero .in { position: relative; padding: 52px 48px; color: #fff; max-width: 640px; }
.hero h1 { font-size: 40px; line-height: 1.25; font-weight: 600; letter-spacing: .5px; }
.hero p { color: rgba(255, 255, 255, .82); margin: 14px 0 24px; font-size: 14px; }
.btn { display: inline-flex; align-items: center; justify-content: center; height: 40px; padding: 0 22px; border-radius: 10px; font-size: 14px; }
.btn.action { background: var(--accent); color: #fff; }
.btn.ghost { background: rgba(255, 255, 255, .14); border: 1px solid rgba(255, 255, 255, .3); color: #fff; margin-left: 10px; }
.hero-stats { position: absolute; right: 40px; bottom: 34px; display: flex; gap: 34px; color: #fff; }
.hero-stats div { text-align: center; }
.hero-stats b { font-size: 26px; display: block; font-weight: 600; }
.hero-stats span { font-size: 12px; color: rgba(255, 255, 255, .72); }
.grid4 { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px; }
.grid3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; }
.logcard { padding: 0; overflow: hidden; }
.logcard img { width: 100%; aspect-ratio: 16/9; object-fit: cover; display: block; background: var(--brand-l); }
.logcard .lb { padding: 14px 16px; }
.logcard .t { margin: 8px 0 4px; font-size: 14.5px; }
.notice-line { display: flex; align-items: center; gap: 8px; padding: 10px 0; border-top: 1px dashed var(--line); font-size: 13.5px; }
.notice-line.first { border-top: 0; padding-top: 0; }
.notice-line .nt { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.notice-line .sp { flex: 1; }
</style>
