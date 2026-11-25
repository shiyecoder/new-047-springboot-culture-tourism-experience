<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="预约号 / 联系人 / 手机号" clearable @keyup.enter="load" />
        <el-select v-model="q.courseId" placeholder="全部课程" clearable>
          <el-option v-for="c in courses" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="待核销" :value="0" /><el-option label="已核销" :value="1" /><el-option label="已取消" :value="2" />
        </el-select>
        <el-date-picker v-model="q.date" type="date" placeholder="到园日期" value-format="YYYY-MM-DD" style="width:200px" />
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>

      <!-- 扫码核销入口：现场拿到预约号直接核销 -->
      <div class="verify">
        <Icon name="check" :size="16" />
        <span>到园核销</span>
        <el-input v-model="verifyNo" placeholder="输入或扫描预约号，如 BK202611020001" style="width:320px" />
        <el-button type="primary" @click="doVerify(verifyNo)">核销</el-button>
        <span class="muted" style="font-size:12px">核销后当场领取采茶工具与竹篓</span>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="bookingNo" label="预约号" min-width="150">
          <template #default="{ row }"><span class="mono">{{ row.bookingNo }}</span></template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="140" />
        <el-table-column prop="visitDate" label="到园日期" width="120" />
        <el-table-column prop="peopleCount" label="人数" width="80">
          <template #default="{ row }">{{ row.peopleCount }} 人</template>
        </el-table-column>
        <el-table-column prop="contactName" label="联系人" min-width="100" />
        <el-table-column prop="contactPhone" label="电话" min-width="120">
          <template #default="{ row }"><span class="mono">{{ row.contactPhone }}</span></template>
        </el-table-column>
        <el-table-column prop="deposit" label="定金" width="100">
          <template #default="{ row }"><span class="mono">{{ money(row.deposit) }}</span></template>
        </el-table-column>
        <el-table-column prop="statusText" label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'g' : (row.status === 2 ? 'm' : 'b')">{{ row.statusText }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="primary" @click="doVerify(row.bookingNo)">核销</el-button>
            <el-button v-if="row.status === 0" link type="danger" @click="cancel(row)">取消</el-button>
            <span v-if="row.status !== 0" class="muted" style="font-size:12px">—</span>
          </template>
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
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon.vue'
import { bookingApi, courseApi } from '@/api'
import { money } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const courses = ref([])
const verifyNo = ref('')
const q = reactive({ page: 1, size: 10, keyword: '', courseId: null, status: null, date: '' })

async function load() {
  loading.value = true
  try {
    const d = await bookingApi.page({ ...q, date: q.date || undefined })
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.courseId = null
  q.status = null
  q.date = ''
  q.page = 1
  load()
}

async function doVerify(no) {
  if (!no) return ElMessage.warning('请输入预约号')
  const r = await bookingApi.verify(no.trim())
  ElMessage.success(`核销成功：${r.courseName} · ${r.peopleCount} 人`)
  verifyNo.value = ''
  load()
}

async function cancel(row) {
  await ElMessageBox.confirm(`取消 ${row.bookingNo} 的预约？`, '取消预约', { type: 'warning' })
  await bookingApi.cancel(row.id)
  ElMessage.success('已取消')
  load()
}

onMounted(async () => {
  load()
  const d = await courseApi.page({ page: 1, size: 100 })
  courses.value = d.records || []
})
</script>

<style scoped>
.verify { display: flex; align-items: center; gap: 10px; background: var(--brand-l); border-radius: 10px; padding: 10px 14px; margin-bottom: 14px; font-size: 13px; color: var(--brand-d); }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.b { background: #E8EFF2; color: var(--info); }
.tag.m { background: #F1F0EB; color: var(--t3); }
</style>
