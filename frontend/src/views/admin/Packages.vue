<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="套餐名称" clearable @keyup.enter="load" />
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="在售" :value="1" /><el-option label="下架" :value="0" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button type="primary" @click="openAdd">新增套餐</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="封面" width="70">
          <template #default="{ row }"><img class="thumb" :src="row.cover" alt=""></template>
        </el-table-column>
        <el-table-column prop="name" label="套餐名" min-width="130" />
        <el-table-column prop="plotCount" label="地块数" width="90">
          <template #default="{ row }">{{ row.plotCount }} 块</template>
        </el-table-column>
        <el-table-column prop="price" label="价格" width="120">
          <template #default="{ row }"><span class="price mono">{{ money(row.price) }}</span></template>
        </el-table-column>
        <el-table-column prop="yearOutput" label="预计年产" width="100" />
        <el-table-column label="权益" min-width="260">
          <template #default="{ row }">
            <span class="muted" style="font-size:12.5px">{{ (row.rightsList || []).join(' · ') }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'g' : 'm'">{{ row.status === 1 ? '在售' : '下架' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="toggle(row)">{{ row.status === 1 ? '下架' : '上架' }}</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑套餐' : '新增套餐'" width="680px">
      <el-form :model="form" label-position="top">
        <div class="g2">
          <el-form-item label="套餐名称" required><el-input v-model="form.name" /></el-form-item>
          <el-form-item label="包含地块数" required>
            <el-input-number v-model="form.plotCount" :min="1" :max="20" style="width:100%" />
          </el-form-item>
          <el-form-item label="价格（元/年）" required>
            <el-input-number v-model="form.price" :min="0" :step="100" style="width:100%" />
          </el-form-item>
          <el-form-item label="预计年产"><el-input v-model="form.yearOutput" placeholder="如 6 斤" /></el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%">
              <el-option label="在售" :value="1" /><el-option label="下架" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item label="套餐封面">
            <el-upload :action="UPLOAD_URL" :headers="headers" :data="{ bizType: 'package' }"
                       :show-file-list="false" :on-success="onUpload">
              <img v-if="form.cover" :src="form.cover" class="upimg" alt="">
              <div v-else class="upbtn">上传封面</div>
            </el-upload>
          </el-form-item>
        </div>
        <el-form-item label="权益（每行一条）" required>
          <el-input v-model="rightsText" type="textarea" :rows="4" placeholder="明前 1 斤 + 雨前 1 斤分季寄送" />
        </el-form-item>
        <el-form-item label="套餐说明">
          <el-input v-model="form.intro" type="textarea" :rows="2" />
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
import { packageApi, UPLOAD_URL } from '@/api'
import { money } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const saving = ref(false)
const rightsText = ref('')
const q = reactive({ page: 1, size: 10, keyword: '', status: null })
const form = reactive({})

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

async function load() {
  loading.value = true
  try {
    const d = await packageApi.page(q)
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.status = null
  q.page = 1
  load()
}

function openAdd() {
  for (const k of Object.keys(form)) delete form[k]
  Object.assign(form, { name: '', plotCount: 1, price: 1280, yearOutput: '2 斤', status: 1, cover: '/uploads/seed/package/01.jpg', intro: '' })
  rightsText.value = ''
  dlg.value = true
}

function openEdit(row) {
  for (const k of Object.keys(form)) delete form[k]
  Object.assign(form, { ...row })
  rightsText.value = (row.rightsList || []).join('\n')
  dlg.value = true
}

async function save() {
  const lines = rightsText.value.split('\n').map(s => s.trim()).filter(Boolean)
  if (!lines.length) return ElMessage.warning('请至少填写一条权益')
  form.rights = JSON.stringify(lines)
  saving.value = true
  try {
    if (form.id) await packageApi.update(form.id, form)
    else await packageApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggle(row) {
  await packageApi.setStatus(row.id, row.status === 1 ? 0 : 1)
  ElMessage.success('已更新状态')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`删除套餐「${row.name}」？已产生的认养记录不受影响。`, '删除确认', { type: 'warning' })
  await packageApi.remove(row.id)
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
