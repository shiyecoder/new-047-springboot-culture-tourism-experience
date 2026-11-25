<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">我的认养</div>
    <div class="muted" style="margin-bottom:16px">认养关系、地块档案、生长记录与按季寄送都在这里。</div>

    <div v-if="!list.length" class="card empty">
      还没有认养记录，
      <router-link to="/portal/packages" style="color:var(--brand)">去看看套餐 ›</router-link>
    </div>

    <template v-else>
      <div class="tabs">
        <div v-for="a in list" :key="a.id" class="tab" :class="{ on: a.id === curId }" @click="select(a)">
          <b>{{ a.packageName }}</b>
          <span class="mono">{{ a.adoptNo }}</span>
          <span class="tag" :class="a.status === 1 ? 'g' : 'c'">{{ a.statusText }}</span>
        </div>
      </div>

      <div v-if="detail" class="layout">
        <div class="left">
          <div class="card head">
            <div class="badge"><Icon name="adopt" :size="30" /></div>
            <div class="hi">
              <div class="hrow">
                <b>{{ detail.packageName }}</b>
                <span class="chip">{{ detail.plots?.length || 0 }} 块地</span>
                <span class="chip" :class="detail.status === 1 ? '' : 'o'">{{ detail.statusText }}</span>
              </div>
              <div class="muted" style="font-size:13px;margin-top:6px">
                认养期 {{ fmtDate(detail.startDate) }} ~ {{ fmtDate(detail.endDate) }} ·
                剩余 {{ detail.daysLeft }} 天 · 地块 {{ detail.plotIds }}
              </div>
            </div>
            <div class="amount">
              <div class="muted" style="font-size:12px">年度金额</div>
              <div class="price mono">{{ money(detail.amount) }}</div>
            </div>
            <el-button @click="certDlg = true">查看证书</el-button>
            <el-button type="primary" @click="$router.push('/portal/courses')">预约到园采茶</el-button>
          </div>

          <div class="card" style="margin-top:16px">
            <div class="card-h">
              <h2>生长记录</h2><div class="sp"></div>
              <span class="muted" style="font-size:12px">
                本月 {{ detail.monthLogTotal }} 条 · 累计 {{ detail.logs?.length || 0 }} 条
              </span>
            </div>
            <el-alert v-if="!detail.logEnough" type="warning" :closable="false" show-icon
                      style="margin-bottom:12px"
                      title="本月部分地块的农事记录不足 2 条，已提醒茶农补传。" />
            <div v-for="l in detail.logs" :key="l.id" class="logrow">
              <img :src="firstImage(l.images)" :alt="l.plotNo">
              <div class="li">
                <div class="lhead">
                  <span class="chip">{{ l.stageText }}</span>
                  <span class="muted" style="font-size:12px">{{ fmtDate(l.logDate) }} · {{ l.plotNo }}</span>
                </div>
                <div class="lt">{{ l.content }}</div>
                <div class="muted" style="font-size:12px">记录人 {{ l.operatorName }}</div>
              </div>
            </div>
            <div v-if="!detail.logs || !detail.logs.length" class="empty">暂无生长记录</div>
          </div>
        </div>

        <aside class="right">
          <div class="card">
            <div class="card-h"><h2>今年的寄送</h2><div class="sp"></div>
              <span class="muted" style="font-size:12px">共 {{ detail.deliveries?.length || 0 }} 季</span></div>
            <div v-for="d in detail.deliveries" :key="d.id" class="drow">
              <div>
                <b>{{ d.season }} · {{ d.weight }} 斤</b>
                <div class="muted" style="font-size:12px">
                  {{ d.trackingNo || '尚未寄出' }}
                </div>
              </div>
              <span class="tag" :class="d.status === 2 ? 'g' : (d.status === 1 ? 'b' : 'o')">{{ d.statusText }}</span>
            </div>
            <div v-if="!detail.deliveries || !detail.deliveries.length" class="empty">暂无寄送</div>
          </div>

          <div class="card" style="margin-top:16px">
            <div class="card-h"><h2>我的地块</h2></div>
            <div v-for="p in detail.plots" :key="p.plotNo" class="prow">
              <img :src="p.image" :alt="p.plotNo">
              <div style="flex:1">
                <b class="mono">{{ p.plotNo }}</b>
                <div class="muted" style="font-size:12px">{{ p.area }} ㎡ · {{ p.variety }} · {{ p.altitude }}m</div>
              </div>
              <span class="tag" :class="p.monthLogs >= 2 ? 'g' : 'o'">本月 {{ p.monthLogs }} 条</span>
            </div>
          </div>

          <div class="card renew" v-if="detail.daysLeft <= 30 && detail.status === 1">
            <b>续费提醒</b>
            <div>你的认养将在 {{ detail.daysLeft }} 天后到期，原地块优先保留 15 天，可提前续认。</div>
            <el-button type="primary" size="small" style="margin-top:10px"
                       @click="$router.push('/portal/packages')">去续认</el-button>
          </div>
        </aside>
      </div>
    </template>

    <!-- 电子证书 -->
    <el-dialog v-model="certDlg" title="电子认养证书" width="560px">
      <div class="cert" v-if="detail">
        <div class="cert-t">茶 山 认 养 证 书</div>
        <div class="cert-s">CERTIFICATE OF TEA GARDEN ADOPTION</div>
        <div class="cert-body">
          <p>兹证明 <b>{{ user.realName }}</b> 于 {{ fmtDate(detail.startDate) }} 认养
            <b>{{ detail.packageName }}</b>，地块编号 <b class="mono">{{ detail.plotIds }}</b>，
            认养期至 {{ fmtDate(detail.endDate) }}。</p>
          <p class="muted">证书编号 {{ detail.certificateNo }} · 茶山纪茶园</p>
        </div>
        <div class="cert-foot">茶山纪 · 茶园认养与采茶体验</div>
      </div>
      <template #footer>
        <el-button @click="certDlg = false">关闭</el-button>
        <el-button type="primary" @click="printCert">打印证书</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import Icon from '@/components/Icon.vue'
import { adoptionApi } from '@/api'
import { userState } from '@/store/user'
import { money, fmtDate, firstImage } from '@/utils/format'

const list = ref([])
const detail = ref(null)
const curId = ref(null)
const certDlg = ref(false)
const user = computed(() => userState.user || {})

async function load() {
  const d = await adoptionApi.my({ page: 1, size: 20 })
  list.value = d.records || []
  if (list.value.length) {
    curId.value = list.value[0].id
    detail.value = await adoptionApi.detail(curId.value)
  }
}

async function select(a) {
  curId.value = a.id
  detail.value = await adoptionApi.detail(a.id)
}

function printCert() {
  window.print()
}

onMounted(load)
</script>

<style scoped>
.tabs { display: flex; gap: 10px; margin-bottom: 16px; flex-wrap: wrap; }
.tab { background: #fff; border: 1px solid var(--line); border-radius: 12px; padding: 9px 14px; cursor: pointer; display: flex; align-items: center; gap: 8px; font-size: 13px; }
.tab.on { border-color: var(--brand); box-shadow: var(--sh); }
.tab b { font-weight: 600; }
.tab .mono { color: var(--t3); font-size: 12px; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.c { background: #F6E9E4; color: var(--clay); }
.tag.b { background: #E8EFF2; color: var(--info); }
.tag.o { background: var(--accent-l); color: var(--accent); }
.layout { display: grid; grid-template-columns: 1fr 320px; gap: 16px; align-items: start; }
.head { display: flex; gap: 20px; align-items: center; padding: 20px 22px; }
.badge { width: 68px; height: 68px; border-radius: 18px; background: var(--brand-l); color: var(--brand); display: grid; place-items: center; flex: none; }
.hi { flex: 1; }
.hrow { display: flex; align-items: center; gap: 10px; }
.hrow b { font-size: 18px; }
.amount { text-align: right; margin-right: 6px; }
.price { color: var(--accent); font-weight: 600; font-size: 22px; }
.logrow { display: flex; gap: 14px; padding: 12px 0; border-top: 1px dashed var(--line); }
.logrow:first-of-type { border-top: 0; }
.logrow img { width: 132px; height: 99px; border-radius: 10px; object-fit: cover; background: var(--brand-l); }
.lhead { display: flex; align-items: center; gap: 8px; }
.lt { margin: 5px 0 3px; font-size: 14px; }
.drow { display: flex; justify-content: space-between; align-items: center; padding: 9px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.drow:last-child { border-bottom: 0; }
.prow { display: flex; gap: 10px; align-items: center; padding: 8px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.prow:last-child { border-bottom: 0; }
.prow img { width: 46px; height: 36px; border-radius: 6px; object-fit: cover; }
.renew { background: var(--accent-l); border: 1px solid #EFDFC8; margin-top: 16px; font-size: 13px; color: #7A5A32; }
.renew b { display: block; margin-bottom: 4px; color: #6A4A24; }
.cert { border: 1px solid var(--line); border-radius: 12px; padding: 30px 34px; background: #FCFBF6; text-align: center; }
.cert-t { font-size: 22px; letter-spacing: 6px; font-weight: 600; color: var(--brand-d); }
.cert-s { font-size: 10.5px; letter-spacing: 2px; color: var(--t3); margin-top: 4px; }
.cert-body { margin: 22px 0 18px; text-align: left; font-size: 14px; line-height: 2; }
.cert-body b { color: var(--brand-d); }
.cert-foot { font-size: 12px; color: var(--t3); border-top: 1px dashed var(--line); padding-top: 12px; }
</style>
