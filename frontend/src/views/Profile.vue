<template>
  <div class="profile">
    <div class="card left">
      <div class="avatar-wrap">
        <el-upload :action="UPLOAD_URL" :headers="headers" :data="{ bizType: 'avatar' }"
                   :show-file-list="false" :on-success="onAvatar">
          <img class="big-avatar" :src="user.avatar || '/uploads/seed/avatar/03.jpg'" alt="头像">
          <div class="avatar-tip">更换头像</div>
        </el-upload>
      </div>
      <div class="name">{{ user.realName }}</div>
      <div class="muted">{{ roleLabel }}</div>
      <div class="meta">
        <div><span>登录账号</span><b class="mono">{{ user.username }}</b></div>
        <div><span>手机号</span><b class="mono">{{ user.phone || '—' }}</b></div>
        <div><span>最后登录</span><b>{{ user.lastLoginAt ? fmt(user.lastLoginAt) : '—' }}</b></div>
        <div><span>注册时间</span><b>{{ fmtDate(user.createTime) }}</b></div>
      </div>
    </div>

    <div class="right">
      <div class="card">
        <div class="card-h"><h2>修改资料</h2></div>
        <el-form :model="info" label-position="top" style="max-width:420px">
          <el-form-item label="姓名"><el-input v-model="info.realName" /></el-form-item>
          <el-form-item label="手机号"><el-input v-model="info.phone" placeholder="11 位手机号" /></el-form-item>
          <el-button type="primary" :loading="saving1" @click="saveInfo">保存资料</el-button>
        </el-form>
      </div>

      <div class="card" style="margin-top:16px">
        <div class="card-h"><h2>修改密码</h2></div>
        <el-form :model="pwd" label-position="top" style="max-width:420px">
          <el-form-item label="原密码"><el-input v-model="pwd.oldPassword" type="password" show-password /></el-form-item>
          <el-form-item label="新密码"><el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" /></el-form-item>
          <el-form-item label="确认新密码"><el-input v-model="pwd.confirm" type="password" show-password /></el-form-item>
          <el-button type="primary" :loading="saving2" @click="savePwd">修改密码</el-button>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { authApi, UPLOAD_URL } from '@/api'
import { userState, refreshProfile, ROLE_NAME } from '@/store/user'
import { fmt, fmtDate } from '@/utils/format'

const user = computed(() => userState.user || {})
const saving1 = ref(false)
const saving2 = ref(false)
const info = reactive({ realName: '', phone: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const headers = computed(() => ({ Authorization: 'Bearer ' + localStorage.getItem('token') }))
const roleLabel = computed(() => ROLE_NAME[user.value.roleCode] || '')

async function saveInfo() {
  saving1.value = true
  try {
    await authApi.updateProfile({ ...info })
    await refreshProfile()
    ElMessage.success('资料已更新')
  } finally {
    saving1.value = false
  }
}

async function savePwd() {
  if (!pwd.oldPassword || !pwd.newPassword) return ElMessage.warning('请填写原密码与新密码')
  if (pwd.newPassword.length < 6) return ElMessage.warning('新密码至少 6 位')
  if (pwd.newPassword !== pwd.confirm) return ElMessage.warning('两次输入的新密码不一致')
  saving2.value = true
  try {
    await authApi.password({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码已修改，下次登录请用新密码')
    pwd.oldPassword = ''
    pwd.newPassword = ''
    pwd.confirm = ''
  } finally {
    saving2.value = false
  }
}

async function onAvatar(res) {
  if (res.code !== 200) return
  await authApi.updateProfile({ avatar: res.data.url })
  await refreshProfile()
  ElMessage.success('头像已更新')
}

onMounted(() => {
  info.realName = user.value.realName || ''
  info.phone = user.value.phone || ''
})
</script>

<style scoped>
/* 门户的内容区比 1080 宽，不加 auto 会让整块贴在左边、右侧留一大片空底 */
.profile { display: grid; grid-template-columns: 300px 1fr; gap: 16px; align-items: start; max-width: 1080px; margin: 0 auto; }
.left { text-align: center; padding: 26px 20px; }
.avatar-wrap { position: relative; display: block; }
/* el-upload 默认是 inline-flex，会把「更换头像」挤到头像右侧，这里强制竖排 */
.avatar-wrap :deep(.el-upload) { display: block; }
.big-avatar { width: 96px; height: 96px; border-radius: 50%; object-fit: cover; display: block; margin: 0 auto; }
.avatar-tip { font-size: 12px; color: var(--t3); margin-top: 8px; text-align: center; }
.name { font-size: 18px; font-weight: 600; margin-top: 10px; }
.meta { margin-top: 18px; text-align: left; font-size: 13px; }
.meta > div { display: flex; justify-content: space-between; padding: 7px 0; border-bottom: 1px dashed var(--line); }
.meta span { color: var(--t3); }
</style>
