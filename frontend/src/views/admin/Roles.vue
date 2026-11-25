<template>
  <div>
    <div class="card">
      <div class="card-h">
        <h2>角色与菜单权限</h2><div class="sp"></div>
        <el-button type="primary" @click="openAdd">新增角色</el-button>
      </div>
      <el-table :data="rows" v-loading="loading" style="width:100%">
        <el-table-column prop="code" label="角色编码" min-width="120">
          <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="角色名称" min-width="130" />
        <el-table-column prop="remark" label="说明" min-width="260" show-overflow-tooltip />
        <el-table-column prop="permissions" label="权限点" min-width="220" show-overflow-tooltip>
          <template #default="{ row }"><span class="mono" style="font-size:12px">{{ row.permissions }}</span></template>
        </el-table-column>
        <el-table-column prop="menuCount" label="可见菜单" width="100">
          <template #default="{ row }">{{ row.menuCount }} 项</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openAssign(row)">分配菜单</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑角色' : '新增角色'" width="520px">
      <el-form :model="form" label-position="top">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.code" :disabled="!!form.id" placeholder="如 inspector" />
        </el-form-item>
        <el-form-item label="角色名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="权限点（JSON 数组）">
          <el-input v-model="form.permissions" type="textarea" :rows="3" placeholder='["adoption:create"]' />
        </el-form-item>
        <el-form-item label="说明"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignDlg" :title="'为「' + (cur.name || '') + '」分配菜单'" width="720px">
      <el-alert type="info" :closable="false" show-icon style="margin-bottom:12px"
                title="勾选后该角色登录即可在侧边栏看到对应菜单；菜单管理本身不在可分配范围内。" />
      <el-tree ref="treeRef" :data="menuTree" show-checkbox node-key="id" default-expand-all
               :props="{ label: 'label', children: 'children' }" />
      <template #footer>
        <el-button @click="assignDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doAssign">保存分配</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roleApi } from '@/api'

const rows = ref([])
const loading = ref(false)
const dlg = ref(false)
const assignDlg = ref(false)
const saving = ref(false)
const menuTree = ref([])
const treeRef = ref(null)
const cur = ref({})
const form = reactive({})

async function load() {
  loading.value = true
  try {
    rows.value = (await roleApi.list()) || []
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { code: '', name: '', permissions: '[]', remark: '' })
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
    if (form.id) await roleApi.update(form.id, form)
    else await roleApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除角色「${row.name}」？`, '删除确认', { type: 'warning' })
  await roleApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

async function openAssign(row) {
  cur.value = row
  menuTree.value = (await roleApi.menuTree()) || []
  const ids = (await roleApi.menus(row.id)) || []
  assignDlg.value = true
  // 等树渲染完再回填勾选，否则 ref 还没有实例
  setTimeout(() => {
    if (treeRef.value) treeRef.value.setCheckedKeys(ids)
  }, 60)
}

async function doAssign() {
  const checked = treeRef.value.getCheckedKeys()
  const half = treeRef.value.getHalfCheckedKeys()
  saving.value = true
  try {
    await roleApi.assign(cur.value.id, { menuIds: [...checked, ...half] })
    ElMessage.success('已保存分配')
    assignDlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>
