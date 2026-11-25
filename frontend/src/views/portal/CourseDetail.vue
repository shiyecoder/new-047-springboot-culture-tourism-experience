<template>
  <div class="wrap" v-if="c">
    <div class="back" @click="$router.back()">‹ 返回课程列表</div>
    <div class="layout">
      <div>
        <div class="card cover">
          <img :src="c.cover" :alt="c.name">
          <div class="cb">
            <div class="crow">
              <b>{{ c.name }}</b>
              <span class="chip">{{ c.season }}</span>
              <span class="chip o">{{ c.duration }} 分钟</span>
            </div>
            <p class="intro">{{ c.intro }}</p>
            <div class="hl"><b>包含内容</b>：{{ c.highlights }}</div>
            <div class="price-row">
              <span class="price mono">{{ money(c.price) }}</span>
              <span class="muted" style="font-size:12px"> / 人（定金 {{ Math.round(c.price * people * 0.3) }} 元）</span>
            </div>
          </div>
        </div>

        <div class="card" style="margin-top:16px">
          <div class="card-h">
            <h2>课程日历</h2><div class="sp"></div>
            <el-button size="small" @click="shiftMonth(-1)">上个月</el-button>
            <span class="mono" style="font-size:13px">{{ month }}</span>
            <el-button size="small" @click="shiftMonth(1)">下个月</el-button>
          </div>
          <div class="cal">
            <div v-for="d in calendar" :key="d.date" class="day" :class="{ open: d.open, on: form.visitDate === d.date }"
                 @click="pick(d)">
              <div class="dd">{{ d.date.slice(8) }}</div>
              <div class="wk">{{ d.weekday }}</div>
              <div class="rm">{{ d.open ? '余 ' + d.remain : '—' }}</div>
            </div>
          </div>
          <div class="muted" style="font-size:12px;margin-top:10px">灰色为不可约（已过期或当天已满），点击日期选择到园时间。</div>
        </div>
      </div>

      <aside class="card side">
        <div class="card-h"><h2>预约到园</h2></div>
        <el-form :model="form" label-position="top">
          <el-form-item label="到园日期">
            <el-input :model-value="form.visitDate" readonly placeholder="请在左侧日历选择" />
          </el-form-item>
          <el-form-item label="人数">
            <el-input-number v-model="people" :min="1" :max="20" style="width:100%" />
          </el-form-item>
          <el-form-item label="联系人">
            <el-input v-model="form.contactName" placeholder="到园核销时报姓名" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.contactPhone" placeholder="11 位手机号" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="有无儿童、是否需要工具" />
          </el-form-item>
        </el-form>
        <div class="sum">
          <div class="kv"><span>课程单价</span><b class="mono">{{ money(c.price) }} × {{ people }}</b></div>
          <div class="kv"><span>需付定金（30%）</span><b class="mono price">{{ money(deposit) }}</b></div>
        </div>
        <el-button type="primary" style="width:100%;height:42px;margin-top:10px" :loading="submitting"
                   @click="submit">支付定金并预约</el-button>
        <div class="muted" style="font-size:11.5px;margin-top:8px;text-align:center">到园后扫码核销，余款现场结算</div>
      </aside>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { courseApi, bookingApi } from '@/api'
import { userState } from '@/store/user'
import { money, today, thisMonth } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const c = ref(null)
const calendar = ref([])
const month = ref(thisMonth())
const people = ref(2)
const submitting = ref(false)
const form = reactive({
  visitDate: '', contactName: userState.user?.realName || '',
  contactPhone: userState.user?.phone || '', remark: ''
})

const deposit = computed(() => c.value ? Math.round(c.value.price * people.value * 0.3 * 100) / 100 : 0)

async function load() {
  c.value = await courseApi.detail(route.params.id)
  await loadCal()
}

async function loadCal() {
  calendar.value = (await courseApi.calendar(route.params.id, month.value)) || []
}

function shiftMonth(delta) {
  const [y, m] = month.value.split('-').map(Number)
  const d = new Date(y, m - 1 + delta, 1)
  month.value = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
  loadCal()
}

function pick(d) {
  if (!d.open) return ElMessage.warning('该日期不可预约')
  form.visitDate = d.date
}

async function submit() {
  if (!form.visitDate) return ElMessage.warning('请在日历中选择到园日期')
  submitting.value = true
  try {
    const r = await bookingApi.create({
      courseId: c.value.id, visitDate: form.visitDate, peopleCount: people.value,
      contactName: form.contactName, contactPhone: form.contactPhone, remark: form.remark
    })
    ElMessage.success(`预约成功，预约号 ${r.bookingNo}`)
    router.push('/portal/bookings')
  } catch (e) {
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.back { font-size: 13px; color: var(--t2); cursor: pointer; margin-bottom: 12px; }
.layout { display: grid; grid-template-columns: 1fr 340px; gap: 16px; align-items: start; }
.cover { padding: 0; overflow: hidden; }
.cover img { width: 100%; aspect-ratio: 16/8; object-fit: cover; display: block; }
.cb { padding: 18px 20px; }
.crow { display: flex; align-items: center; gap: 10px; }
.crow b { font-size: 20px; }
.intro { color: var(--t2); font-size: 13.5px; margin: 10px 0; }
.hl { font-size: 13px; color: var(--t2); background: var(--brand-l); padding: 8px 12px; border-radius: 10px; }
.price-row { margin-top: 12px; }
.price { color: var(--accent); font-weight: 600; font-size: 22px; }
.cal { display: grid; grid-template-columns: repeat(7, 1fr); gap: 8px; }
.day { border: 1px solid var(--line); border-radius: 10px; padding: 8px 6px; text-align: center; background: #FBFAF5; color: var(--t3); cursor: not-allowed; }
.day.open { background: #fff; color: var(--t1); cursor: pointer; border-color: #CFE0CE; }
.day.open:hover { border-color: var(--brand); }
.day.on { background: var(--brand); color: #fff; border-color: var(--brand); }
.day.on .rm, .day.on .wk { color: rgba(255, 255, 255, .82); }
.dd { font-size: 15px; font-weight: 600; }
.wk { font-size: 11px; color: var(--t3); }
.rm { font-size: 11px; }
.side { height: fit-content; }
.sum { background: #FBFAF5; border-radius: 10px; padding: 10px 12px; }
.kv { display: flex; justify-content: space-between; font-size: 13px; padding: 3px 0; }
.kv span { color: var(--t2); }
</style>
