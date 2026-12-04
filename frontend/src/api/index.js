import request from '@/utils/request'

// 认证
export const login = (data) => request.post('/auth/login', data)
export const loginByCode = (data) => request.post('/auth/login-by-code', data)
export const sendCaptcha = (data) => request.post('/auth/captcha', data)
export const register = (data) => request.post('/auth/register', data)
export const resetPassword = (data) => request.post('/auth/reset-password', data)
export const logout = () => request.post('/auth/logout')
export const getInfo = () => request.get('/auth/info')

// 天气（和风天气由后端代理，前端只拿结果）
export const weatherNow = (params) => request.get('/weather/now', { params })

// 用户
export const userPage = (params) => request.get('/user/page', { params })
export const userLabs = (id) => request.get(`/user/${id}/labs`)
export const userAssignLabs = (id, labIds) => request.put(`/user/${id}/labs`, labIds)
export const userDetail = (id) => request.get(`/user/${id}`)
export const userAdd = (data) => request.post('/user', data)
export const userEdit = (data) => request.put('/user', data)
export const userDelete = (id) => request.delete(`/user/${id}`)
export const userResetPwd = (id, password) =>
  request.put(`/user/${id}/reset-pwd`, null, { params: { password } })
export const userStatus = (id, status) =>
  request.put(`/user/${id}/status`, null, { params: { status } })
// 审核通过：可同时提交为该注册用户分配的角色（不传则沿用注册时预绑的默认角色）
export const userApprove = (id, roleIds) =>
  request.put(`/user/${id}/approve`, roleIds || [])
// 用户下拉选项（精简字段，供选择实验室负责人 / 消息接收人，无需用户管理权限）
export const userOptions = () => request.get('/user/options')
export const userAssignRoles = (id, roleIds) =>
  request.put(`/user/${id}/roles`, roleIds)

// 角色
export const rolePage = (params) => request.get('/role/page', { params })
export const roleList = () => request.get('/role/list')
export const roleAdd = (data) => request.post('/role', data)
export const roleEdit = (data) => request.put('/role', data)
export const roleDelete = (id) => request.delete(`/role/${id}`)
export const roleStatus = (id, status) =>
  request.put(`/role/${id}/status`, null, { params: { status } })
export const rolePerms = (id) => request.get(`/role/${id}/perms`)
export const roleAssignPerms = (id, permIds) =>
  request.put(`/role/${id}/perms`, permIds)

// 权限
export const permTree = () => request.get('/permission/tree')
export const permAdd = (data) => request.post('/permission', data)
export const permEdit = (data) => request.put('/permission', data)
export const permDelete = (id) => request.delete(`/permission/${id}`)

// 实验室
export const labPage = (params) => request.get('/lab/page', { params })
export const labList = () => request.get('/lab/list')
export const labDetail = (id) => request.get(`/lab/${id}`)
export const labAdd = (data) => request.post('/lab', data)
export const labEdit = (data) => request.put('/lab', data)
export const labDelete = (id) => request.delete(`/lab/${id}`)
export const labOpen = (id, openStatus) =>
  request.put(`/lab/${id}/open`, null, { params: { openStatus } })
export const labReserve = (id, enableReserve) =>
  request.put(`/lab/${id}/reserve`, null, { params: { enableReserve } })
export const labShareMode = (id, shareMode) =>
  request.put(`/lab/${id}/share-mode`, null, { params: { shareMode } })

// 开放时段
export const slotList = (labId) => request.get(`/lab/slot/${labId}`)
export const slotSave = (labId, data) => request.post(`/lab/slot/${labId}`, data)
export const slotAvailable = (labId, date) =>
  request.get(`/lab/slot/available/${labId}`, { params: { date } })
// 闭馆日历（节假日 / 临时维护）
export const closureList = (labId) => request.get('/lab/slot/closure', { params: { labId } })
export const closureAdd = (data) => request.post('/lab/slot/closure', data)
export const closureDelete = (id) => request.delete(`/lab/slot/closure/${id}`)

// 实验室周日程
export const labWeekSchedule = (params) => request.get('/lab/schedule/week', { params })

// 设备
export const devicePage = (params) => request.get('/device/page', { params })
export const deviceDetail = (id) => request.get(`/device/${id}`)
export const deviceAdd = (data) => request.post('/device', data)
export const deviceEdit = (data) => request.put('/device', data)
export const deviceDelete = (id) => request.delete(`/device/${id}`)

// 报修闭环
export const repairSubmit = (data) => request.post('/repair', data)
export const repairStart = (id, remark) =>
  request.post(`/repair/${id}/start`, null, { params: { remark } })
export const repairComplete = (id, remark) =>
  request.post(`/repair/${id}/complete`, null, { params: { remark } })
export const repairCancel = (id, remark) =>
  request.post(`/repair/${id}/cancel`, null, { params: { remark } })
export const repairPage = (params) => request.get('/repair/page', { params })
export const repairMine = (params) => request.get('/repair/mine', { params })
export const repairDetail = (id) => request.get(`/repair/${id}`)
export const repairSla = (id, data) => request.put(`/repair/${id}/sla`, data)
export const repairHandlers = () => request.get('/repair/handlers')
// 报修可选设备清单（精简字段，普通用户无需设备台账权限即可获取）
export const repairDeviceOptions = () => request.get('/repair/device-options')

// 设备维保台账
export const maintenancePage = (params) => request.get('/device/maintenance/page', { params })
export const maintenanceDetail = (id) => request.get(`/device/maintenance/${id}`)
export const maintenanceAdd = (data) => request.post('/device/maintenance', data)
export const maintenanceEdit = (data) => request.put('/device/maintenance', data)
export const maintenanceDelete = (id) => request.delete(`/device/maintenance/${id}`)
export const maintenanceDue = (days = 30) => request.get('/device/maintenance/due', { params: { days } })
export const maintenanceStats = () => request.get('/device/maintenance/stats')
export const maintenanceDeviceOptions = () => request.get('/device/maintenance/device-options')

// 预约
export const reservationSubmit = (data, idempotencyKey) =>
  request.post('/reservation/submit', data,
    idempotencyKey ? { headers: { 'X-Idempotency-Key': idempotencyKey } } : undefined)
export const reservationSubmitRecurring = (data) => request.post('/reservation/submit-recurring', data)
export const reservationCancel = (id, reason) =>
  request.put(`/reservation/${id}/cancel`, null, { params: { reason } })
export const reservationReschedule = (id, data) => request.put(`/reservation/${id}/reschedule`, data)
export const reservationApprove = (data) => request.post('/reservation/approve', data)
export const reservationBatchApprove = (data) => request.post('/reservation/batch-approve', data)
export const reservationMine = (params) => request.get('/reservation/mine', { params })
export const reservationPage = (params) => request.get('/reservation/page', { params })
export const reservationDetail = (id) => request.get(`/reservation/${id}`)
// 候补队列
export const waitlistJoin = (data) => request.post('/reservation/waitlist', data)
export const waitlistMine = () => request.get('/reservation/waitlist/mine')
export const waitlistCancel = (id) => request.delete(`/reservation/waitlist/${id}`)
// 导出 Excel：必须走 axios 以携带 JWT，并用 blob 接收二进制流
export const reservationExport = (params) => request.get('/reservation/export', { params, responseType: 'blob' })

// AI 知识库后台管理
export const knowledgePage = (params) => request.get('/knowledge/page', { params })
export const knowledgeCategories = () => request.get('/knowledge/categories')
export const knowledgeCreate = (data) => request.post('/knowledge', data)
export const knowledgeUpdate = (id, data) => request.put(`/knowledge/${id}`, data)
export const knowledgeDelete = (id) => request.delete(`/knowledge/${id}`)
export const knowledgeSetStatus = (id, status) =>
  request.put(`/knowledge/${id}/status`, null, { params: { status } })
export const knowledgeTest = (question, limit = 5) =>
  request.post('/knowledge/test', null, { params: { question, limit } })
export const knowledgeExport = () => request.get('/knowledge/export')
export const knowledgeImport = (items) => request.post('/knowledge/import', items)

// 系统设置 / 公告 / 门户状态
export const sysConfigList = () => request.get('/system/config')
export const sysConfigUpdate = (data) => request.put('/system/config', data)
export const announcementPage = (params) => request.get('/system/announcement/page', { params })
export const announcementCreate = (data) => request.post('/system/announcement', data)
export const announcementUpdate = (id, data) => request.put(`/system/announcement/${id}`, data)
export const announcementDelete = (id) => request.delete(`/system/announcement/${id}`)
export const announcementSetStatus = (id, status) =>
  request.put(`/system/announcement/${id}/status`, null, { params: { status } })
export const portalStatus = () => request.get('/portal/status')

// 统计（ECharts 数据源）
export const statsOverview = () => request.get('/stats/overview')
export const statsHotLabs = (topN = 10) => request.get('/stats/hot-labs', { params: { topN } })
export const statsReservationStatus = () => request.get('/stats/reservation-status')
export const statsReservationTrend = (days = 7) =>
  request.get('/stats/reservation-trend', { params: { days } })
export const statsLabType = () => request.get('/stats/lab-type')
// 履约质量指标（通过率 / 驳回率 / 爽约率 / 平均审批时长）
export const statsQuality = () => request.get('/stats/quality')
// 使用率报表：三页 Excel，必须走 axios 携带 JWT，用 blob 接收
export const statsUsageExport = (days = 30) =>
  request.get('/stats/usage-export', { params: { days }, responseType: 'blob' })

// 实验室实时占用看板
export const boardRealtime = () => request.get('/stats/realtime-board')
export const boardSummary = () => request.get('/stats/board-summary')

// 签到核销
export const checkinCode = (reservationId) => request.post(`/checkin/code/${reservationId}`)
export const checkinVerify = (data) => request.post('/checkin/verify', data)
export const checkinCheckout = (id, remark) =>
  request.post(`/checkin/${id}/checkout`, null, { params: { remark } })
export const checkinMine = (params) => request.get('/checkin/mine', { params })
export const checkinPage = (params) => request.get('/checkin/page', { params })
export const checkinDetail = (id) => request.get(`/checkin/${id}`)

// 站内消息通知中心
export const noticeMine = (params) => request.get('/notice/mine', { params })
export const noticeUnreadCount = () => request.get('/notice/unread-count')
export const noticeRead = (id) => request.put(`/notice/${id}/read`)
export const noticeReadAll = () => request.put('/notice/read-all')
export const noticeDelete = (id) => request.delete(`/notice/${id}`)
export const noticePage = (params) => request.get('/notice/page', { params })
export const noticeSend = (data) => request.post('/notice/send', data)

// 个人中心
export const profileDetail = () => request.get('/profile')
export const profileUpdate = (data) => request.put('/profile', data)
export const profileChangePwd = (data) => request.put('/profile/password', data)
export const profileStats = () => request.get('/profile/stats')
export const profileUploadAvatar = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/profile/avatar', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// AI 助手（流式对话在 utils/sse.js 中基于 fetch 实现，这里只放历史相关接口）
export const aiHistory = () => request.get('/ai/history')
export const aiHistoryClear = () => request.delete('/ai/history')

// 操作日志
export const operLogPage = (params) => request.get('/oper-log/page', { params })

// 登录日志
export const loginLogPage = (params) => request.get('/system/login-log/page', { params })

// 在线用户
export const onlineUserList = (params) => request.get('/system/online-user/list', { params })
export const onlineUserKick = (userId) => request.delete(`/system/online-user/${userId}`)