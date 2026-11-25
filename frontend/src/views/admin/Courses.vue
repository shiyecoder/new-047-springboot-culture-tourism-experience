<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="课程名称" clearable @keyup.enter="load" />
        <el-select v-model="q.season" placeholder="全部采茶季" clearable>
          <el-option v-for="s in seasons" :key="s" :label="s" :value="s" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="开放" :value="1" /><el-option label="停售" :value="0" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button type="primary" @click="openAdd">新增课程</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="封面" width="70">
          <template #default="{ row }"><img class="thumb" :src="row.cover" alt=""></template>
        </el-table-column>
        <el-table-column prop="courseNo" label="课程编号" min-width="130">
          <template #default="{ row }"><span class="mono">{{ row.courseNo }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="课程名" min-width="150" />
        <el-table-column prop="season" label="采茶季" width="90">
          <template #default="{ row }"><span class="chip">{{ row.season }}</span></template>
        </el-table-column>
        <el-table-column prop="duration" label="时长" width="90">
          <template #default="{ row }">{{ row.duration }} 分钟</template>
        </el-table-column>
        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }"><span class="price mono">{{ money(row.price) }}</span></template>
        </el-table-column>
        <el-table-column prop="capacity" label="每日人数" width="100">
          <template #default="{ row }">{{ row.capacity }} 人</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'g' : 'm'">{{ row.status === 1 ? '开放' : '停售' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="toggle(row)">{{ row.status === 1 ? '停售' : '开放' }}</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <span class="muted">共 {{ total }} 条</span>
        <el-pagination v-model:current-page="q.page" v-model:page-size="q.size" :total="total"
                       :page-sizes="[10, 20, 50]" layout="sizes, prev, pager, next, jumper" @change="load" />
      </div>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑课程' : '新增课程'" width="680px">
      <el-form :model="form" label-position="top">
        <div class="g2">
          <el-form-item label="课程名称" required><el-input v-model="form.name" /></el-form-item>
          <el-form-item label="采茶季" required>
            <el-select v-model="form.season" style="width:100%">
              <el-option v-for="s in seasons" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="时长（分钟）" required>
            <el-input-number v-model="form.duration" :min="30" :step="30" style="width:100%" />
          </el-form-item>
          <el-form-item label="价格（元/人）" required>
            <el-input-number v-model="form.price" :min="0" :step="10" style="width:100%" />
          </el-form-item>
          <el-form-item label="每日可接待人数" required>
            <el-input-number v-model="form.capacity" :min="1" :max="200" style="width:100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%">
              <el-option label="开放" :value="1" /><el-option label="停售" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="课程封面">
          <el-upload :action="UPLOAD_URL" :headers="headers" :data="{ bizType: 'course' }"
                     :show-file-list="false" :on-success="onUpload">
            <img v-if="form.cover" :src="form.cover" class="upimg" alt="">
            <div v-else class="upbtn">上传封面</div>
          </el-upload>
        </el-form-item>
        <el-form-item label="课程介绍">
          <el-input v-model="form.intro" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="包含内容">
          <el-input v-model="form.highlights" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi, UPLOAD_URL } from '@/api'
import { money } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const saving = ref(false)
const seasons = ['明前', '雨前', '谷雨', '秋茶']
const q = reactive({ page: 1, size: 10, keyword: '', season: '', status: null })
const form = reactive({})

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

async function load() {
  loading.value = true
  try {
    const d = await courseApi.page(q)
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.season = ''
  q.status = null
  q.page = 1
  load()
}

function openAdd() {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, {
    name: '', season: '明前', duration: 180, price: 168, capacity: 20,
    status: 1, cover: '/uploads/seed/course/01.jpg', intro: '', highlights: ''
  })
  dlg.value = true
}

function openEdit(row) {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { ...row })
  dlg.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) await courseApi.update(form.id, form)
    else await courseApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await courseApi.setStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('已更新状态')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`删除课程「${row.name}」？`, '删除确认', { type: 'warning' })
  await courseApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

function onUpload(res) {
  if (res.code === 200) form.cover = res.data.url
}

onMounted(load)
</script>

<style scoped>
.g2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.price { color: var(--accent); font-weight: 600; }
.upimg { width: 120px; height: 90px; border-radius: 10px; object-fit: cover; border: 1px solid var(--line); }
.upbtn { width: 120px; height: 90px; border: 1px dashed var(--line); border-radius: 10px; display: grid; place-items: center; color: var(--t3); font-size: 12.5px; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
</style>
