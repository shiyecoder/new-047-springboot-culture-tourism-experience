<template>
  <div>
    <div class="card">
      <div class="filters">
        <el-input v-model="q.keyword" placeholder="账号 / 姓名 / 手机号" clearable @keyup.enter="load" />
        <el-select v-model="q.roleCode" placeholder="全部角色" clearable>
          <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-select v-model="q.status" placeholder="全部状态" clearable>
          <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
        </el-select>
        <el-button type="primary" @click="load">查询</el-button>
        <el-button @click="reset">重置</el-button>
        <div style="flex:1"></div>
        <el-button type="primary" @click="openAdd">新增账号</el-button>
      </div>

      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column label="头像" width="66">
          <template #default="{ row }"><img class="avatar" :src="row.avatar" alt=""></template>
        </el-table-column>
        <el-table-column prop="username" label="登录账号" min-width="120" />
        <el-table-column prop="realName" label="姓名" min-width="100" />
        <el-table-column prop="phone" label="手机号" min-width="130">
          <template #default="{ row }"><span class="mono">{{ row.phone || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="roleCode" label="角色" width="110">
          <template #default="{ row }"><span class="chip">{{ roleName(row.roleCode) }}</span></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <span class="tag" :class="row.status === 1 ? 'g' : 'm'">{{ row.status === 1 ? '正常' : '禁用' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginAt" label="最后登录" min-width="150">
          <template #default="{ row }">{{ row.lastLoginAt ? fmt(row.lastLoginAt) : '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="reset2(row)">重置密码</el-button>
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

    <el-dialog v-model="dlg" :title="form.id ? '编辑账号' : '新增账号'" width="600px">
      <el-form :model="form" label-position="top">
        <div class="g2">
          <el-form-item label="登录账号" required>
            <el-input v-model="form.username" :disabled="!!form.id" placeholder="至少 4 位" />
          </el-form-item>
          <el-form-item :label="form.id ? '重置密码' : '初始密码'" :required="!form.id">
            <el-input v-model="form.password" :disabled="!!form.id" placeholder="默认 123456" />
          </el-form-item>
          <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
          <el-form-item label="手机号"><el-input v-model="form.phone" placeholder="11 位手机号" /></el-form-item>
          <el-form-item label="角色">
            <el-select v-model="form.roleCode" style="width:100%">
              <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width:100%">
              <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="头像">
          <el-upload :action="UPLOAD_URL" :headers="headers" :data="{ bizType: 'avatar' }"
                     :show-file-list="false" :on-success="onUpload">
            <img v-if="form.avatar" :src="form.avatar" class="upimg" alt="">
            <div v-else class="upbtn">上传头像</div>
          </el-upload>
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
import { userApi, roleApi, UPLOAD_URL } from '@/api'
import { fmt } from '@/utils/format'

const rows = ref([])
const total = ref(0)
const loading = ref(false)
const dlg = ref(false)
const saving = ref(false)
const roles = ref([])
const q = reactive({ page: 1, size: 10, keyword: '', roleCode: '', status: null })
const form = reactive({})

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))

function roleName(c) {
  const r = roles.value.find(x => x.code === c)
  return r ? r.name : c
}

async function load() {
  loading.value = true
  try {
    const d = await userApi.list(q)
    rows.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function reset() {
  q.keyword = ''
  q.roleCode = ''
  q.status = null
  q.page = 1
  load()
}

function openAdd() {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { username: '', password: '', realName: '', phone: '', roleCode: 'adopter', status: 1, avatar: '/uploads/seed/avatar/03.jpg' })
  dlg.value = true
}

function openEdit(row) {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { ...row, password: '' })
  dlg.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) await userApi.update(form.id, form)
    else await userApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function reset2(row) {
  await ElMessageBox.confirm(`将 ${row.realName} 的密码重置为 123456？`, '重置密码', { type: 'warning' })
  await userApi.reset(row.id)
  ElMessage.success('已重置为 123456')
}

async function remove(row) {
  await ElMessageBox.confirm(`删除账号 ${row.username}？`, '删除确认', { type: 'warning' })
  await userApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

function onUpload(res) {
  if (res.code === 200) form.avatar = res.data.url
}

onMounted(async () => {
  roles.value = (await roleApi.list()) || []
  load()
})
</script>

<style scoped>
.g2 { display: grid; grid-template-columns: 1fr 1fr; gap: 0 16px; }
.avatar { width: 34px; height: 34px; border-radius: 50%; object-fit: cover; }
.upimg { width: 64px; height: 64px; border-radius: 50%; object-fit: cover; border: 1px solid var(--line); }
.upbtn { width: 64px; height: 64px; border: 1px dashed var(--line); border-radius: 50%; display: grid; place-items: center; color: var(--t3); font-size: 11px; }
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
</style>
