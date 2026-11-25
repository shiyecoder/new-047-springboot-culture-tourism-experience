import http from './request'

/** 认证 */
export const authApi = {
  login: data => http.post('/auth/login', data),
  register: data => http.post('/auth/register', data),
  profile: () => http.get('/auth/profile'),
  updateProfile: data => http.put('/auth/profile', data),
  password: data => http.put('/auth/password', data)
}

/** 字典 */
export const dictApi = {
  all: () => http.get('/dict/all'),
  one: t => http.get('/dict/' + t)
}

/** 地块 */
export const plotApi = {
  page: p => http.get('/plot/page', { params: p }),
  available: p => http.get('/plot/available', { params: p }),
  mine: () => http.get('/plot/mine'),
  locations: () => http.get('/plot/locations'),
  detail: id => http.get('/plot/' + id),
  add: d => http.post('/plot', d),
  update: (id, d) => http.put('/plot/' + id, d),
  setStatus: (id, status) => http.put(`/plot/${id}/status`, null, { params: { status } }),
  remove: id => http.delete('/plot/' + id)
}

/** 认养套餐 */
export const packageApi = {
  page: p => http.get('/package/page', { params: p }),
  list: () => http.get('/package/list'),
  detail: id => http.get('/package/' + id),
  add: d => http.post('/package', d),
  update: (id, d) => http.put('/package/' + id, d),
  setStatus: (id, status) => http.put(`/package/${id}/status`, null, { params: { status } }),
  remove: id => http.delete('/package/' + id)
}

/** 认养 */
export const adoptionApi = {
  create: d => http.post('/adoption', d),
  page: p => http.get('/adoption/page', { params: p }),
  my: p => http.get('/adoption/my', { params: p }),
  detail: id => http.get('/adoption/' + id),
  reminders: () => http.get('/adoption/renew-reminders')
}

/** 农事记录 */
export const farmLogApi = {
  page: p => http.get('/farm-log/page', { params: p }),
  mine: p => http.get('/farm-log/mine', { params: p }),
  byPlot: id => http.get('/farm-log/by-plot/' + id),
  recent: (limit = 6) => http.get('/farm-log/recent', { params: { limit } }),
  insufficient: () => http.get('/farm-log/insufficient'),
  add: d => http.post('/farm-log', d),
  remove: id => http.delete('/farm-log/' + id)
}

/** 寄送 */
export const deliveryApi = {
  page: p => http.get('/delivery/page', { params: p }),
  mine: () => http.get('/delivery/mine'),
  ship: (id, d) => http.put(`/delivery/${id}/ship`, d),
  receive: id => http.put(`/delivery/${id}/receive`),
  add: d => http.post('/delivery', d)
}

/** 体验课程 */
export const courseApi = {
  page: p => http.get('/course/page', { params: p }),
  list: p => http.get('/course/list', { params: p }),
  detail: id => http.get('/course/' + id),
  calendar: (id, month) => http.get(`/course/${id}/calendar`, { params: { month } }),
  add: d => http.post('/course', d),
  update: (id, d) => http.put('/course/' + id, d),
  setStatus: (id, status) => http.put(`/course/${id}/status`, null, { params: { status } }),
  remove: id => http.delete('/course/' + id)
}

/** 体验预约 */
export const bookingApi = {
  create: d => http.post('/booking', d),
  page: p => http.get('/booking/page', { params: p }),
  mine: p => http.get('/booking/mine', { params: p }),
  verify: no => http.post(`/booking/${no}/verify`),
  cancel: id => http.put(`/booking/${id}/cancel`)
}

/** 公告 */
export const noticeApi = {
  list: p => http.get('/notice/list', { params: p }),
  latest: () => http.get('/notice/latest'),
  detail: id => http.get('/notice/' + id),
  add: d => http.post('/notice', d),
  update: (id, d) => http.put('/notice/' + id, d),
  remove: id => http.delete('/notice/' + id)
}

/** 账号 / 角色 / 菜单 / 日志 */
export const userApi = {
  list: p => http.get('/user/list', { params: p }),
  farmers: () => http.get('/user/farmers'),
  add: d => http.post('/user', d),
  update: (id, d) => http.put('/user/' + id, d),
  reset: id => http.put(`/user/${id}/reset-password`),
  remove: id => http.delete('/user/' + id)
}

export const roleApi = {
  list: () => http.get('/role/list'),
  add: d => http.post('/role', d),
  update: (id, d) => http.put('/role/' + id, d),
  remove: id => http.delete('/role/' + id),
  menus: id => http.get(`/role/${id}/menus`),
  assign: (id, d) => http.put(`/role/${id}/menus`, d),
  menuTree: () => http.get('/role/menu-tree')
}

export const menuApi = {
  routes: () => http.get('/menu/routes'),
  tree: () => http.get('/menu/tree'),
  add: d => http.post('/menu', d),
  update: (id, d) => http.put('/menu/' + id, d),
  remove: id => http.delete('/menu/' + id)
}

export const logApi = {
  list: p => http.get('/log/list', { params: p })
}

/** 门户公开数据 */
export const publicApi = {
  home: () => http.get('/public/home'),
  packages: () => http.get('/public/packages'),
  courses: p => http.get('/public/courses', { params: p }),
  course: id => http.get('/public/course/' + id),
  plots: () => http.get('/public/plots'),
  logs: limit => http.get('/public/logs', { params: { limit } }),
  notices: p => http.get('/public/notices', { params: p }),
  notice: id => http.get('/public/notice/' + id)
}

/** 统计 */
export const statApi = {
  dashboard: () => http.get('/stat/dashboard'),
  course: month => http.get('/stat/course', { params: { month } }),
  workbench: () => http.get('/stat/workbench')
}

/** 文件上传地址（供 el-upload 用） */
export const UPLOAD_URL = '/api/file/upload'
