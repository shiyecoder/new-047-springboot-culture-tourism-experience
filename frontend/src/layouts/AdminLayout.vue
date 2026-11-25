<template>
  <div class="shell" :class="'skin-' + role">
    <aside class="side">
      <div class="brand">
        <div class="logo"><Icon :name="role === 'farmer' ? 'farm' : 'leaf'" :size="20" /></div>
        <div>
          <b>{{ brand }}</b>
          <small>{{ subBrand }}</small>
        </div>
      </div>

      <nav class="nav">
        <template v-for="m in menuTree" :key="m.id">
          <div v-if="m.children && m.children.length" class="grp">{{ m.name }}</div>
          <router-link v-if="!m.children || !m.children.length" :to="m.path || '/'" class="item"
                       :class="{ on: isOn(m.path) }">
            <Icon :name="iconOf(m)" :size="17" /><span>{{ m.name }}</span>
            <i v-if="badgeOf(m.path) > 0" class="badge">{{ badgeOf(m.path) }}</i>
          </router-link>
          <router-link v-for="c in (m.children || [])" :key="c.id" :to="c.path || '/'" class="item"
                       :class="{ on: isOn(c.path) }">
            <Icon :name="iconOf(c)" :size="17" /><span>{{ c.name }}</span>
            <i v-if="badgeOf(c.path) > 0" class="badge">{{ badgeOf(c.path) }}</i>
          </router-link>
        </template>
      </nav>

      <div class="me">
        <img :src="user.avatar || '/uploads/seed/avatar/02.jpg'" alt="头像">
        <div class="who">
          <b>{{ user.realName }}</b>
          <small>{{ roleName }}</small>
        </div>
        <el-dropdown trigger="click" @command="onCommand">
          <span class="more"><Icon name="menu" :size="16" /></span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <div class="main">
      <header class="top">
        <h1>{{ pageTitle }}</h1>
        <span class="crumb">/ {{ roleName }}工作台</span>
        <div class="sp"></div>
        <div class="pill" v-if="todoText" @click="goTodo">
          <Icon name="bell" :size="15" />
          <span>{{ todoText }}</span>
        </div>
        <div class="today">{{ todayText }}</div>
      </header>
      <div class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Icon from '@/components/Icon.vue'
import { userState, roleName, clearSession } from '@/store/user'
import { statApi } from '@/api'

const route = useRoute()
const router = useRouter()
const user = computed(() => userState.user || {})
const role = computed(() => user.value.roleCode || 'operator')
const pending = ref({})
// 待办统计没回来之前不渲染右上角胶囊，否则会先闪一句「待补记录 0 块 · 本月 0 条」
const statLoaded = ref(false)

const brand = computed(() => (role.value === 'farmer' ? '茶农工作台' : '茶山纪'))
const subBrand = computed(() => (role.value === 'farmer' ? '地块 · 农事 · 采制' : '茶园运营 · 认养与体验'))

// 侧边栏按角色从 /api/menu/routes 取（登录时已带回），菜单管理自身 visible=0 不会出现
const menuTree = computed(() => userState.menus || [])

const pageTitle = computed(() => route.meta.title || '')
const todayText = computed(() => {
  const d = new Date()
  const w = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()]
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')} ${w}`
})

const todoText = computed(() => {
  if (!statLoaded.value) return ''
  const p = pending.value
  if (role.value === 'farmer') {
    return `待补记录 ${p.weakPlots || 0} 块 · 本月 ${p.monthLogs || 0} 条`
  }
  const parts = []
  if (p.todayBookings) parts.push(`今日 ${p.todayBookings} 场体验`)
  if (p.pendingVerify) parts.push(`${p.pendingVerify} 单待核销`)
  if (p.pendingShip) parts.push(`${p.pendingShip} 单待寄`)
  if (p.endingSoon) parts.push(`${p.endingSoon} 单临近到期`)
  return parts.length ? parts.join(' · ') : '暂无待办'
})

/** 菜单表存的是图标标识，这里做一次对齐（缺省回落 dashboard） */
const ICON_ALIAS = {
  DataLine: 'dashboard', House: 'home', Calendar: 'calendar', Box: 'package', Tickets: 'booking',
  Stamp: 'check', RefreshLeft: 'check', Goods: 'package', Sort: 'farm', Tools: 'farm',
  Bell: 'notice', User: 'user', Avatar: 'user', Menu: 'menu', Document: 'log',
  Setting: 'role', Star: 'star', Wallet: 'wallet'
}
function iconOf(m) {
  return ICON_ALIAS[m.icon] || m.icon || 'dashboard'
}

/** 侧边栏角标：待核销、待寄、待补记录 */
function badgeOf(path) {
  if (path === '/bookings') return pending.value.pendingVerify || 0
  if (path === '/deliveries') return pending.value.pendingShip || 0
  if (path === '/adoptions') return pending.value.endingSoon || 0
  if (path === '/my-logs') return pending.value.weakPlots || 0
  return 0
}

function isOn(path) {
  if (!path || path === '#') return false
  return route.path === path || route.path.startsWith(path + '/')
}

function goTodo() {
  if (role.value === 'farmer') router.push('/my-logs')
  else if (pending.value.pendingVerify) router.push('/bookings')
  else if (pending.value.pendingShip) router.push('/deliveries')
  else router.push('/adoptions')
}

function onCommand(c) {
  if (c === 'profile') router.push('/profile')
  if (c === 'logout') {
    clearSession()
    router.push('/login')
  }
}

onMounted(async () => {
  try {
    pending.value = (await statApi.workbench()) || {}
  } catch (e) { pending.value = {} }
  statLoaded.value = true
})
</script>

<style scoped>
.shell { display: grid; grid-template-columns: 218px 1fr; min-height: 100vh; }
.side {
  background: linear-gradient(180deg, #2F5D3A, #22462B);
  color: #E7F0E6; padding: 20px 0; display: flex; flex-direction: column;
  position: sticky; top: 0; height: 100vh;
}
.skin-farmer .side { background: linear-gradient(180deg, #8C5A4A, #5A3828); }
.brand { display: flex; align-items: center; gap: 10px; padding: 0 18px 18px; border-bottom: 1px solid rgba(255, 255, 255, .12); }
.brand .logo { width: 34px; height: 34px; border-radius: 10px; background: var(--accent); display: grid; place-items: center; color: #fff; flex: none; }
.brand b { font-size: 14.5px; letter-spacing: .3px; display: block; }
.brand small { display: block; font-size: 11px; color: #A9C2AB; }
.skin-farmer .brand small { color: #D8BCA9; }
.nav { padding: 12px 10px; display: flex; flex-direction: column; gap: 1px; overflow: auto; flex: 1; min-height: 0; }
.nav .grp { font-size: 11px; letter-spacing: 1px; color: #87A48A; padding: 12px 12px 5px; }
.skin-farmer .nav .grp { color: #C7A794; }
.item { display: flex; align-items: center; gap: 10px; padding: 9px 12px; border-radius: 9px; color: #C9DCC9; font-size: 13.5px; }
.item:hover { background: rgba(255, 255, 255, .07); color: #fff; }
.item.on { background: rgba(180, 118, 58, .92); color: #fff; font-weight: 500; }
.skin-farmer .item { color: #E5D2C6; }
.item .badge { margin-left: auto; background: rgba(255, 255, 255, .22); color: #fff; font-size: 11px; font-style: normal; padding: 0 6px; border-radius: 99px; line-height: 16px; }
.me { margin-top: auto; padding: 14px 14px 6px; border-top: 1px solid rgba(255, 255, 255, .12); display: flex; align-items: center; gap: 10px; }
.me img { width: 32px; height: 32px; border-radius: 50%; object-fit: cover; }
.me .who { flex: 1; min-width: 0; font-size: 13px; color: #C7D5DF; }
.me .who b { display: block; font-weight: 500; }
.me .who small { color: #A9C2AB; font-size: 11px; }
.skin-farmer .me .who small { color: #D8BCA9; }
.more { color: #C7D5DF; cursor: pointer; display: grid; place-items: center; width: 26px; height: 26px; border-radius: 6px; }
.more:hover { background: rgba(255, 255, 255, .1); }
.main { min-width: 0; display: flex; flex-direction: column; }
.top { height: 58px; background: #fff; border-bottom: 1px solid var(--line); display: flex; align-items: center; gap: 12px; padding: 0 20px; position: sticky; top: 0; z-index: 5; }
.top h1 { font-size: 16.5px; font-weight: 600; }
.top .crumb { color: var(--t3); font-size: 12.5px; }
.top .sp { flex: 1; }
.top .today { font-size: 12.5px; color: var(--t3); }
.pill { display: flex; align-items: center; gap: 6px; font-size: 12.5px; color: var(--accent); background: var(--accent-l); border-radius: 99px; padding: 4px 11px; cursor: pointer; }
.pill:hover { background: #F3E4CF; }
.content { padding: 16px; flex: 1; background: var(--bg); }
.fade-enter-active, .fade-leave-active { transition: opacity .18s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }
</style>
