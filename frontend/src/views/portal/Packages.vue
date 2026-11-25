<template>
  <div class="wrap">
    <div class="page-title" style="font-size:22px;font-weight:600;margin-bottom:4px">认养一块茶山</div>
    <div class="muted" style="margin-bottom:18px">
      同一地块同一年度只认养给一位客户，认养后地块编号与电子证书立即生成。
    </div>

    <div class="layout">
      <div class="grid2">
        <div v-for="p in list" :key="p.id" class="card pk" style="padding:0;overflow:hidden">
          <img :src="p.cover" :alt="p.name">
          <div class="pkb">
            <div class="row1">
              <b>{{ p.name }}</b>
              <span class="chip">{{ p.plotCount }} 块地</span>
              <span v-if="p.id === 2" class="chip o">最受欢迎</span>
            </div>
            <div class="muted" style="font-size:12.5px;margin:6px 0 10px">
              约 {{ p.plotCount * 120 }} ㎡ · 年产 {{ p.yearOutput }}
            </div>
            <ul class="rights">
              <li v-for="(r, i) in (p.rightsList || [])" :key="i">{{ r }}</li>
            </ul>
            <div class="foot">
              <span class="price mono">{{ money(p.price) }}</span>
              <span class="muted" style="font-size:12px"> / 年</span>
              <div class="sp"></div>
              <el-button type="primary" @click="adopt(p)">立即认养</el-button>
            </div>
          </div>
        </div>
        <div v-if="!list.length" class="empty" style="grid-column:span 2">暂无在售套餐</div>
      </div>

      <aside class="card side">
        <div class="card-h"><h2>认养说明</h2></div>
        <div class="notes">
          <p><b>1. 认养周期</b><br>自支付日起 365 天，到期前 30 天推送续费提醒，原地块优先续认。</p>
          <p><b>2. 地块分配</b><br>按套餐地块数从当前可认养地块中顺序分配，认养号与地块编号写入证书。</p>
          <p><b>3. 茶叶寄送</b><br>明前、雨前两季寄出，寄出后回填快递单号，可在「我的茶叶」查看。</p>
          <p><b>4. 到园体验</b><br>凭预约码到园核销，领取采茶工具，体验时长约 3 小时。</p>
        </div>
        <div class="tip">当前可认养地块：<b class="mono">{{ freePlots }}</b> 块</div>
      </aside>
    </div>

    <!-- 认养确认 -->
    <el-dialog v-model="dlg" title="确认认养" width="520px">
      <div v-if="cur" class="confirm">
        <img :src="cur.cover" alt="">
        <div>
          <b>{{ cur.name }}</b>
          <div class="muted" style="font-size:12.5px">包含 {{ cur.plotCount }} 块地 · 年产 {{ cur.yearOutput }}</div>
          <div style="margin-top:6px" class="price">{{ money(cur.price) }} / 年</div>
        </div>
      </div>
      <el-alert type="info" :closable="false" show-icon
                title="支付后将从可认养地块中分配具体地块，认养号与电子证书立即生成。" />
      <template #footer>
        <el-button @click="dlg = false">再想想</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确认认养并支付</el-button>
      </template>
    </el-dialog>

    <!-- 认养成功 -->
    <el-dialog v-model="okDlg" title="认养成功" width="520px">
      <div class="ok">
        <div class="okh">已为你保留地块</div>
        <div class="kv"><span>认养号</span><b class="mono">{{ result.adoptNo }}</b></div>
        <div class="kv"><span>证书编号</span><b class="mono">{{ result.certificateNo }}</b></div>
        <div class="kv"><span>地块</span><b class="mono">{{ result.plotIds }}</b></div>
        <div class="kv"><span>认养期</span><b class="mono">{{ fmtDate(result.startDate) }} ~ {{ fmtDate(result.endDate) }}</b></div>
      </div>
      <template #footer>
        <el-button @click="okDlg = false">继续看看</el-button>
        <el-button type="primary" @click="goMine">查看我的认养</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { packageApi, adoptionApi } from '@/api'
import { money, fmtDate } from '@/utils/format'

const router = useRouter()
const list = ref([])
const freePlots = ref(0)
const dlg = ref(false)
const okDlg = ref(false)
const cur = ref(null)
const submitting = ref(false)
const result = ref({})

async function load() {
  const d = await packageApi.list()
  list.value = d || []
  freePlots.value = d && d.length ? d[0].freePlots : 0
}

function adopt(p) {
  cur.value = p
  dlg.value = true
}

async function submit() {
  submitting.value = true
  try {
    result.value = await adoptionApi.create({ packageId: cur.value.id })
    dlg.value = false
    okDlg.value = true
    ElMessage.success('认养成功，地块已分配')
    load()
  } catch (e) {
    /* 拦截器已提示 */
  } finally {
    submitting.value = false
  }
}

function goMine() {
  okDlg.value = false
  router.push('/portal/my-adoption')
}

onMounted(load)
</script>

<style scoped>
.layout { display: grid; grid-template-columns: 1fr 300px; gap: 16px; align-items: start; }
.grid2 { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.pk img { width: 100%; aspect-ratio: 4/3; object-fit: cover; display: block; background: var(--brand-l); }
.pkb { padding: 16px 18px 18px; }
.row1 { display: flex; align-items: center; gap: 8px; }
.row1 b { font-size: 16px; }
.rights { margin: 0; padding-left: 16px; font-size: 12.5px; color: var(--t2); line-height: 1.9; }
.foot { display: flex; align-items: center; margin-top: 14px; }
.foot .sp { flex: 1; }
.price { color: var(--accent); font-weight: 600; }
.side { height: fit-content; }
.notes p { margin: 0 0 10px; font-size: 13px; color: var(--t2); line-height: 1.85; }
.notes b { color: var(--t1); }
.tip { margin-top: 14px; padding-top: 12px; border-top: 1px dashed var(--line); font-size: 12.5px; color: var(--t3); }
.confirm { display: flex; gap: 14px; align-items: center; margin-bottom: 14px; }
.confirm img { width: 96px; height: 72px; border-radius: 10px; object-fit: cover; }
.ok { padding: 4px 0 8px; }
.okh { font-size: 15px; font-weight: 600; margin-bottom: 12px; color: var(--brand); }
.kv { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dashed var(--line); font-size: 13px; }
.kv span { color: var(--t3); }
</style>
