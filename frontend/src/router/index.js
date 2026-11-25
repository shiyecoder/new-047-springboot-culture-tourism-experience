import { createRouter, createWebHistory } from 'vue-router'
import { userState, homePath } from '@/store/user'

const OP = ['operator']
const FARMER = ['farmer']
const BACK = ['operator', 'farmer']
const ADOPTER = ['adopter']

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },

  {
    path: '/',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: () => homePath(),
    children: [
      // 茶园运营
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '运营看板', roles: OP } },
      { path: 'plots', component: () => import('@/views/admin/Plots.vue'), meta: { title: '地块管理', roles: OP } },
      { path: 'packages', component: () => import('@/views/admin/Packages.vue'), meta: { title: '认养套餐', roles: OP } },
      { path: 'adoptions', component: () => import('@/views/admin/Adoptions.vue'), meta: { title: '认养订单', roles: OP } },
      { path: 'farm-logs', component: () => import('@/views/admin/FarmLogs.vue'), meta: { title: '农事记录', roles: OP } },
      { path: 'deliveries', component: () => import('@/views/admin/Deliveries.vue'), meta: { title: '寄送管理', roles: OP } },
      { path: 'courses', component: () => import('@/views/admin/Courses.vue'), meta: { title: '体验课程', roles: OP } },
      { path: 'bookings', component: () => import('@/views/admin/Bookings.vue'), meta: { title: '预约核销', roles: OP } },
      { path: 'notices', component: () => import('@/views/admin/Notices.vue'), meta: { title: '公告管理', roles: OP } },
      { path: 'users', component: () => import('@/views/admin/Users.vue'), meta: { title: '账号管理', roles: OP } },
      { path: 'roles', component: () => import('@/views/admin/Roles.vue'), meta: { title: '角色管理', roles: OP } },
      { path: 'menus', component: () => import('@/views/admin/Menus.vue'), meta: { title: '菜单管理', roles: OP } },
      { path: 'logs', component: () => import('@/views/admin/Logs.vue'), meta: { title: '操作日志', roles: OP } },

      // 茶农
      { path: 'workbench', component: () => import('@/views/farmer/Workbench.vue'), meta: { title: '今日工作台', roles: FARMER } },
      { path: 'my-plots', component: () => import('@/views/farmer/MyPlots.vue'), meta: { title: '我的地块', roles: FARMER } },
      { path: 'my-logs', component: () => import('@/views/farmer/MyLogs.vue'), meta: { title: '农事记录', roles: FARMER } },
      { path: 'harvest', component: () => import('@/views/farmer/Harvest.vue'), meta: { title: '采制进度', roles: FARMER } },

      // 个人中心（后台两种角色共用）
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: BACK } }
    ]
  },

  {
    path: '/portal',
    component: () => import('@/layouts/PortalLayout.vue'),
    redirect: '/portal/home',
    children: [
      { path: 'home', component: () => import('@/views/portal/Home.vue'), meta: { title: '茶山纪', roles: ADOPTER } },
      { path: 'packages', component: () => import('@/views/portal/Packages.vue'), meta: { title: '认养茶园', roles: ADOPTER } },
      { path: 'my-adoption', component: () => import('@/views/portal/MyAdoption.vue'), meta: { title: '我的认养', roles: ADOPTER } },
      { path: 'courses', component: () => import('@/views/portal/Courses.vue'), meta: { title: '采茶体验', roles: ADOPTER } },
      { path: 'course/:id', component: () => import('@/views/portal/CourseDetail.vue'), meta: { title: '课程与预约', roles: ADOPTER } },
      { path: 'bookings', component: () => import('@/views/portal/MyBookings.vue'), meta: { title: '我的预约', roles: ADOPTER } },
      { path: 'deliveries', component: () => import('@/views/portal/Deliveries.vue'), meta: { title: '我的茶叶', roles: ADOPTER } },
      { path: 'growth', component: () => import('@/views/portal/Growth.vue'), meta: { title: '生长动态', roles: ADOPTER } },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue'), meta: { title: '茶山公告', roles: ADOPTER } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', roles: ADOPTER } }
    ]
  },

  { path: '/:pathMatch(.*)*', redirect: () => homePath() }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior: () => ({ top: 0 })
})

router.beforeEach((to) => {
  const token = localStorage.getItem('token')
  if (to.meta.public) return true
  if (!token) return { path: '/login', query: { redirect: to.fullPath } }
  const role = userState.user?.roleCode
  if (to.meta.roles && role && !to.meta.roles.includes(role)) return { path: homePath() }
  return true
})

export default router
