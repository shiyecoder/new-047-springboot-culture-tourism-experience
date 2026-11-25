<template>
  <div>
    <div class="card">
      <div class="card-h">
        <h2>菜单管理</h2>
        <span class="muted" style="font-size:12.5px">本页自身不显示在侧边栏，也不能分配给其他角色</span>
        <div class="sp"></div>
        <el-button type="primary" @click="openAdd(0)">新增根菜单</el-button>
      </div>
      <el-table :data="rows" row-key="id" default-expand-all
                :tree-props="{ children: 'children' }" style="width:100%">
        <el-table-column prop="name" label="菜单名称" min-width="180" />
        <el-table-column prop="path" label="路由" min-width="150">
          <template #default="{ row }"><span class="mono" style="font-size:12.5px">{{ row.path || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="icon" label="图标" width="120">
          <template #default="{ row }"><span class="mono" style="font-size:12.5px">{{ row.icon }}</span></template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column prop="visible" label="可见" width="90">
          <template #default="{ row }">
            <span class="tag" :class="row.visible === 1 ? 'g' : 'm'">{{ row.visible === 1 ? '显示' : '隐藏' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="210" fixed="right">
          <template #default="{ row }">
            <div class="ops">
              <el-button link type="primary" @click="openAdd(row.id)">加子项</el-button>
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dlg" :title="form.id ? '编辑菜单' : '新增菜单'" width="520px">
      <el-form :model="form" label-position="top">
        <el-form-item label="上级菜单">
          <el-select v-model="form.parentId" style="width:100%">
            <el-option label="根级" :value="0" />
            <el-option v-for="m in flat" :key="m.id" :label="m.name" :value="m.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜单名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="路由路径"><el-input v-model="form.path" placeholder="如 /plots，分组填 #" /></el-form-item>
        <el-form-item label="图标标识">
          <el-select v-model="form.icon" style="width:100%" allow-create filterable>
            <el-option v-for="i in icons" :key="i" :label="i" :value="i" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="1" :max="99" /></el-form-item>
        <el-form-item label="是否显示">
          <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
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
import { menuApi } from '@/api'

const rows = ref([])
const flat = ref([])
const dlg = ref(false)
const saving = ref(false)
const form = reactive({})
const icons = ['dashboard', 'plot', 'package', 'adopt', 'farm', 'delivery', 'course', 'booking',
  'notice', 'user', 'role', 'menu', 'log', 'profile', 'tea']

async function load() {
  rows.value = (await menuApi.tree()) || []
  flat.value = []
  const walk = list => list.forEach(m => { flat.value.push(m); if (m.children) walk(m.children) })
  walk(rows.value)
}

function openAdd(parentId) {
  Object.keys(form).forEach(k => delete form[k])
  Object.assign(form, { parentId, name: '', path: '', icon: 'dashboard', sort: 10, visible: 1 })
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
    if (form.id) await menuApi.update(form.id, form)
    else await menuApi.add(form)
    ElMessage.success('已保存')
    dlg.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除菜单「${row.name}」？`, '删除确认', { type: 'warning' })
  await menuApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.tag { font-size: 11.5px; padding: 1px 8px; border-radius: 999px; }
.tag.g { background: #E9F1E7; color: var(--ok); }
.tag.m { background: #F1F0EB; color: var(--t3); }
</style>
