<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="公告标题" clearable @keyup.enter="load" />
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="草稿" :value="0" /><el-option label="已发布" :value="1" /><el-option label="已下线" :value="2" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button type="primary" @click="openAdd">发布公告</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="title" label="标题" min-width="280" show-overflow-tooltip />
        <el-table-column prop="targetRole" label="推送对象" width="110">
          <template #default="{ row }">{{ row.targetRole ? roleName(row.targetRole) : '全体' }}</template>
        </el-table-column>
        <el-table-column prop="publishStatus" label="状态" width="100">
          <template #default="{ row }">
            <span class="tag" :class="row.publishStatus === 1 ? 'g' : (row.publishStatus === 0 ? 'm' : 'c')">
              {{ statusText(row.publishStatus) }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="publishAt" label="发布时间" min-width="150">
          <template #default="{ row }">{{ row.publishAt ? fmt(row.publishAt) : '—' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="150">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="publish(row)">{{ row.publishStatus === 1 ? '下线' : '发布' }}</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑公告' : '发布公告'" width="720px">
      <el-form :model="form" label-position="top">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="推送对象">
          <el-select v-model="form.targetRole" clearable placeholder="全体" style="width:260px">
            <el-option label="全体" value="" /><el-option label="认养人" value="adopter" />
            <el-option label="茶农" value="farmer" /><el-option label="茶园运营" value="operator" />
          </el-select>
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="支持纯文本，换行会保留" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.publishStatus">
            <el-radio :value="0">存为草稿</el-radio>
            <el-radio :value="1">立即发布</el-radio>
            <el-radio :value="2">下线</el-radio>
          </el-radio-group>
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { noticeApi } from '@/api'
import { fmt } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const saving = ref(false)
const q = reactive({ page: 1, size: 10, keyword: '', status: null })
const form = reactive({})

function statusText(s) { return { 0: '草稿', 1: '已发布', 2: '已下线' }[s] || '草稿' }
function roleName(r) { return { adopter: '认养人', farmer: '茶农', operator: '茶园运营' }[r] || r }

async function load() {
  loading.value = true
  try {
    const d = await noticeApi.list(q)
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
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { title: '', content: '', targetRole: '', publishStatus: 1 })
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
    if (form.id) await noticeApi.update(form.id, form)
    else await noticeApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function publish(row) {
  await noticeApi.update(row.id, { publishStatus: row.publishStatus === 1 ? 2 : 1 })
  ElMessage.success('已更新')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`删除公告「${row.title}」？`, '删除确认', { type: 'warning' })
  await noticeApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
.tag.c { background: #F6E9E4; color: var(--clay); }
</style>
