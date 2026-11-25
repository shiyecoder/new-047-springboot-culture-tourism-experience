<template>
  <div class="login">
    <!-- 左侧：茶山实景 + 品牌叙事 -->
    <section class="art">
      <!-- 登录页专用背景图：放前端 public/brand，后端未启动时也不掉图 -->
      <img class="bg" :src="'/brand/login-bg.jpg'" alt="茶园制茶间">
      <div class="mask"></div>
      <div class="art-in">
        <div class="brand">
          <span class="mark"><Icon name="leaf" :size="20" /></span>
          <div>
            <b>茶山纪</b>
            <small>TEA HILLS · 茶园认养与采茶体验</small>
          </div>
        </div>

        <h1>认养一块茶山<br>看着它一年四季长</h1>
        <p class="sub">认养后每月收到农事照片与采制记录，茶叶按季寄到家，随时可预约到园采茶。</p>

        <ul class="feats">
          <li>
            <span class="ic"><Icon name="plot" :size="16" /></span>
            <div><b>地块可查</b><small>认养即分配具体地块号，面积、品种、海拔写进证书</small></div>
          </li>
          <li>
            <span class="ic"><Icon name="camera" :size="16" /></span>
            <div><b>生长有记录</b><small>茶农按施肥、修剪、采摘、制茶四个节点拍照上传</small></div>
          </li>
          <li>
            <span class="ic"><Icon name="delivery" :size="16" /></span>
            <div><b>按季寄茶</b><small>明前、雨前分季寄送，回填快递单号可追踪</small></div>
          </li>
        </ul>

        <div class="quote">
          <Icon name="tea" :size="15" />
          <span>茶不急，人等茶；一年只看四次发芽。</span>
        </div>
      </div>
    </section>

    <!-- 右侧：登录 / 注册 -->
    <section class="panel">
      <div class="box">
        <div class="tabs">
          <button :class="{ on: mode === 'login' }" @click="mode = 'login'">登录</button>
          <button :class="{ on: mode === 'register' }" @click="mode = 'register'">认养人注册</button>
        </div>

        <template v-if="mode === 'login'">
          <h2>回到茶山</h2>
          <p class="tip">茶园运营、茶农与认养人共用同一入口</p>
          <el-form :model="form" @submit.prevent>
            <el-form-item>
              <el-input v-model="form.username" size="large" placeholder="登录账号" :prefix-icon="User" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="form.password" type="password" size="large" placeholder="登录密码"
                        :prefix-icon="Lock" show-password @keyup.enter="doLogin" />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doLogin">
              进入茶山
            </el-button>
          </el-form>

          <div class="demo">
            <div class="dh">演示账号（密码均为 123456，admin 为 admin123）</div>
            <div class="chips">
              <span class="chip-d" @click="fill('admin', 'admin123')">茶园运营 admin</span>
              <span class="chip-d" @click="fill('farmer01', '123456')">茶农 farmer01</span>
              <span class="chip-d" @click="fill('user01', '123456')">认养人 user01</span>
            </div>
          </div>
        </template>

        <template v-else>
          <h2>创建认养人账号</h2>
          <p class="tip">注册后可认养茶园、预约采茶体验、查看生长记录</p>
          <el-form :model="reg" label-position="top">
            <el-form-item label="登录账号">
              <el-input v-model="reg.username" size="large" placeholder="至少 4 位，建议用手机号" />
            </el-form-item>
            <el-form-item label="真实姓名">
              <el-input v-model="reg.realName" size="large" placeholder="证书与寄送单会用这个名字" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="reg.phone" size="large" placeholder="11 位手机号，到园核销用" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="reg.password" type="password" size="large" placeholder="至少 6 位" show-password />
            </el-form-item>
            <el-button type="primary" size="large" class="submit" :loading="loading" @click="doRegister">
              注册并登录
            </el-button>
          </el-form>
        </template>

        <div class="foot">© 2026 茶山纪 · 茶文化旅游体验与茶园认养系统</div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import Icon from '@/components/Icon.vue'
import { authApi } from '@/api'
import { setSession, homePath } from '@/store/user'

const router = useRouter()
const route = useRoute()
const mode = ref('login')
const loading = ref(false)
const form = reactive({ username: 'admin', password: 'admin123' })
const reg = reactive({ username: '', realName: '', phone: '', password: '' })

function fill(u, p) {
  form.username = u
  form.password = p
}

async function doLogin() {
  if (!form.username || !form.password) return ElMessage.warning('请填写账号与密码')
  loading.value = true
  try {
    const d = await authApi.login({ username: form.username.trim(), password: form.password })
    setSession(d)
    ElMessage.success(`欢迎回来，${d.userInfo.realName}`)
    router.replace(route.query.redirect || homePath())
  } catch (e) {
    /* 错误提示由请求拦截器统一弹出 */
  } finally {
    loading.value = false
  }
}

async function doRegister() {
  if (!reg.username || !reg.phone || !reg.password) return ElMessage.warning('请填写账号、手机号与密码')
  loading.value = true
  try {
    await authApi.register({ ...reg })
    const d = await authApi.login({ username: reg.username.trim(), password: reg.password })
    setSession(d)
    ElMessage.success('注册成功，已为你登录')
    router.replace('/portal/home')
  } catch (e) {
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login { min-height: 100vh; display: grid; grid-template-columns: 1.15fr .85fr; background: #16231A; }
/* ---- 左图 ---- */
.art { position: relative; overflow: hidden; display: flex; align-items: flex-end; }
.art .bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.art .mask { position: absolute; inset: 0; background: linear-gradient(180deg, rgba(14, 30, 20, .3) 0%, rgba(11, 24, 16, .78) 55%, rgba(8, 18, 12, .95) 100%); }
.art-in { position: relative; padding: 52px 56px 54px; color: #fff; max-width: 620px; }
.brand { display: flex; align-items: center; gap: 12px; margin-bottom: 42px; }
.brand .mark { width: 40px; height: 40px; border-radius: 12px; background: rgba(180, 118, 58, .95); display: grid; place-items: center; }
.brand b { font-size: 17px; letter-spacing: 1px; display: block; }
.brand small { font-size: 10.5px; letter-spacing: 1.4px; color: rgba(255, 255, 255, .6); }
.art-in h1 { font-size: 39px; line-height: 1.28; font-weight: 600; letter-spacing: 1px; }
.art-in .sub { margin: 16px 0 32px; color: rgba(255, 255, 255, .72); font-size: 14px; letter-spacing: .4px; }
.feats { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 16px; }
.feats li { display: flex; gap: 12px; align-items: flex-start; }
.feats .ic { width: 34px; height: 34px; border-radius: 10px; flex: none; background: rgba(255, 255, 255, .12); border: 1px solid rgba(255, 255, 255, .16); display: grid; place-items: center; color: #F0DCBE; }
.feats b { font-size: 14px; font-weight: 500; display: block; }
.feats small { color: rgba(255, 255, 255, .62); font-size: 12.5px; }
.quote { margin-top: 40px; display: inline-flex; align-items: center; gap: 8px; font-size: 12.5px; color: rgba(255, 255, 255, .55); border-left: 2px solid rgba(180, 118, 58, .85); padding-left: 10px; }

/* ---- 右侧表单 ---- */
.panel { background: radial-gradient(120% 90% at 100% 0%, #F1F5EC 0%, #FBFAF5 46%, #F6F4EC 100%); display: flex; align-items: center; justify-content: center; padding: 40px; position: relative; overflow: hidden; }
/* 右侧留白处压一团极淡的茶青，避免大片纯色显得像模板 */
.panel::before { content: ''; position: absolute; width: 460px; height: 460px; border-radius: 50%; left: -170px; bottom: -190px; background: radial-gradient(circle, rgba(47, 93, 58, .12), rgba(47, 93, 58, 0) 68%); }
.panel::after { content: ''; position: absolute; width: 260px; height: 260px; border-radius: 50%; right: -90px; top: -80px; background: radial-gradient(circle, rgba(180, 118, 58, .1), rgba(180, 118, 58, 0) 70%); }
.box { width: 100%; max-width: 372px; position: relative; z-index: 1; }
.tabs { display: flex; gap: 6px; background: #EFEDE4; padding: 4px; border-radius: 12px; margin-bottom: 26px; }
.tabs button { flex: 1; border: 0; background: transparent; padding: 9px 0; border-radius: 9px; font-size: 13.5px; color: var(--t2); cursor: pointer; font-family: inherit; }
.tabs button.on { background: #fff; color: var(--brand-d); font-weight: 600; box-shadow: 0 1px 4px rgba(34, 70, 43, .1); }
.box h2 { font-size: 23px; font-weight: 600; letter-spacing: .5px; }
.box .tip { color: var(--t3); font-size: 12.5px; margin: 6px 0 22px; }
.submit { width: 100%; margin-top: 6px; height: 44px; font-size: 15px; letter-spacing: 2px; }
.demo { margin-top: 24px; padding-top: 18px; border-top: 1px dashed var(--line); }
.demo .dh { font-size: 12px; color: var(--t3); margin-bottom: 9px; }
.chips { display: flex; flex-wrap: wrap; gap: 7px; }
.chip-d { font-size: 12px; padding: 5px 10px; border-radius: 8px; cursor: pointer; background: var(--brand-l); color: var(--brand-d); border: 1px solid #D2E0D2; }
.chip-d:hover { background: #DCE8D9; }
.foot { margin-top: 28px; font-size: 11.5px; color: var(--t3); text-align: center; }
:deep(.el-form-item) { margin-bottom: 16px; }
:deep(.el-form-item__label) { font-size: 12.5px; color: var(--t2); padding-bottom: 4px; }
</style>
