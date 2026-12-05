<template>
  <div class="layout-root">
    <!-- 桌面端深色侧栏：品牌 + 业务导航，贴边通栏 -->
    <aside v-if="winW > 768" class="sidebar" aria-label="主导航">
      <RouterLink to="/dashboard" class="sidebar-brand" aria-label="LabWise 首页">
        <span class="brand-logo">
          <el-icon :size="20"><Cpu /></el-icon>
        </span>
        <span class="sidebar-brand__text">
          <strong>LabWise</strong>
          <small>智慧实验室预约</small>
        </span>
      </RouterLink>
      <el-scrollbar class="sidebar-links">
        <SideMenu :menus="menus" :groups="navGroups" :active="activeMenu" :collapse="collapseNav" />
      </el-scrollbar>
    </aside>

    <div class="workspace">
    <!-- 维护模式 / 公告横幅：钉在工作区最顶部，不随内容滚动 -->
    <div v-if="portalState?.maintenance" class="portal-bar portal-bar--maintenance">
      <el-icon><WarningFilled /></el-icon>
      <span>{{ portalState.maintenanceNotice || '系统维护中，请稍后再试。' }}</span>
    </div>
    <div
      v-else-if="portalState?.bannerEnabled && activeAnnouncements.length"
      class="portal-bar"
      :class="`portal-bar--${activeAnnouncements[0].level?.toLowerCase() || 'info'}`"
    >
      <el-icon><BellFilled /></el-icon>
      <span class="portal-bar__title">{{ activeAnnouncements[0].title }}</span>
      <span class="portal-bar__text">{{ activeAnnouncements[0].content }}</span>
      <el-tooltip v-if="activeAnnouncements.length > 1" placement="bottom">
        <template #content>
          <div v-for="a in activeAnnouncements.slice(1)" :key="a.id" class="portal-tip">
            {{ a.title }}：{{ a.content }}
          </div>
        </template>
        <span class="portal-bar__more">还有 {{ activeAnnouncements.length - 1 }} 条</span>
      </el-tooltip>
    </div>

    <!-- 顶栏：面包屑 + 全局工具 -->
    <header class="topbar">
      <div class="topbar-left">
        <!-- 窄屏：呼出抽屉导航 -->
        <button class="nav-toggle" type="button" aria-label="打开导航" @click="drawerVisible = true">
          <el-icon :size="19"><Expand /></el-icon>
        </button>
        <nav class="workspace-crumb" aria-label="当前位置">
          <span>{{ currentGroup }}</span>
          <el-icon aria-hidden="true"><ArrowRight /></el-icon>
          <strong>{{ route.meta.title || '工作台' }}</strong>
        </nav>
      </div>

      <div class="topbar-right">
        <!-- 当前日期时间（窄屏只留时间，日期在页面内已有展示） -->
        <div class="clock" :title="clockDate + ' ' + clockTime">
          <span class="clock-date">{{ clockDate }}</span>
          <span class="clock-time">{{ clockTime }}</span>
        </div>

        <!-- 当前天气（默认广州，取到定位则按实际位置） -->
        <div v-if="weather" class="weather" :title="weatherTip">
          <el-icon :size="17"><component :is="weatherIcon" /></el-icon>
          <span class="weather-temp">{{ weather.temp }}°</span>
          <span class="weather-city">{{ weather.city || '广州' }}</span>
        </div>

        <!-- 主题切换 -->
        <button class="icon-btn" type="button" :title="isDark ? '切换到浅色' : '切换到深色'" @click="toggleTheme">
          <el-icon :size="18"><component :is="isDark ? 'Sunny' : 'Moon'" /></el-icon>
        </button>

        <!-- 消息中心入口（带未读红点） -->
        <button class="icon-btn" type="button" title="消息中心" @click="router.push('/notice')">
          <el-icon :size="18"><Bell /></el-icon>
          <span v-if="unread > 0" class="dot">{{ unread > 99 ? '99+' : unread }}</span>
        </button>

        <div class="user-block">
          <div class="avatar">
            <el-avatar :size="34" :src="avatarSrc">
              {{ avatarText }}
            </el-avatar>
          </div>
          <div class="user-meta">
            <div class="user-name">{{ userStore.userInfo?.realName || '管理员' }}</div>
            <div class="user-role">{{ roleText }}</div>
          </div>
          <el-dropdown trigger="click" @command="onCommand">
            <el-icon class="more-icon"><ArrowDown /></el-icon>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><UserFilled /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item command="notice">
                  <el-icon><Bell /></el-icon> 消息中心
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

      <!-- 内容区 -->
      <main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>

    <!-- 移动端抽屉导航 -->
    <el-drawer
      v-model="drawerVisible"
      direction="ltr"
      size="248px"
      :with-header="false"
      class="nav-drawer"
    >
      <div class="drawer-head">
        <span class="brand-logo">
          <el-icon :size="19"><Cpu /></el-icon>
        </span>
        <span class="sidebar-brand__text">
          <strong>LabWise</strong>
          <small>智慧实验室预约</small>
        </span>
      </div>
      <SideMenu :menus="menus" :groups="navGroups" :active="activeMenu" @select="drawerVisible = false" />
    </el-drawer>

    <!-- 新消息浮层（未授权系统通知时的页面内提示） -->
    <NoticeToast :items="toastItems" @close="closeToast" @open="openToast" />
  </div>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useTheme } from '@/utils/theme'
import { openNoticeStream } from '@/utils/noticeStream'
import { noticeMine, noticeUnreadCount, weatherNow, portalStatus } from '@/api'
import { resolveAssetUrl } from '@/utils/request'
import SideMenu from './SideMenu.vue'
import NoticeToast from './NoticeToast.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const { isDark, toggleTheme } = useTheme()

const drawerVisible = ref(false)
const unread = ref(0)
let timer = null

// —— 维护模式 / 公告横幅 ——
// 每 5 分钟轮询一次，公告到点生效/下线与维护开关无需刷新页面即可看到
const portalState = ref(null)
const activeAnnouncements = computed(() => {
  const p = portalState.value
  return p?.bannerEnabled && Array.isArray(p.announcements) ? p.announcements : []
})
let portalTimer = null

async function loadPortal() {
  try {
    portalState.value = await portalStatus()
  } catch {
    // 维护模式下普通用户的业务接口会被拦截，但本接口始终放行；失败保持静默
  }
}

// —— 登录态超时 ——
// 登录态为会话级（关闭浏览器退出）；这里再兜一层：1 小时无操作自动退出，
// 避免标签页长期挂着、人离开后被他人直接操作。
const IDLE_LIMIT_MS = 60 * 60 * 1000
const IDLE_EVENTS = ['mousemove', 'mousedown', 'keydown', 'wheel', 'touchstart', 'scroll']
let idleTimer = null
let lastActivityAt = 0

function onIdleTimeout() {
  if (!userStore.isLoggedIn) return
  userStore.reset()
  ElMessage.warning('超过 1 小时未操作，已自动退出登录')
  router.push('/login')
}

function resetIdleTimer() {
  // 节流：mousemove/scroll 这类高频事件每秒最多重置一次
  const ts = Date.now()
  if (ts - lastActivityAt < 1000) return
  lastActivityAt = ts
  clearTimeout(idleTimer)
  idleTimer = setTimeout(onIdleTimeout, IDLE_LIMIT_MS)
}

function bindIdleWatch() {
  IDLE_EVENTS.forEach((evt) => window.addEventListener(evt, resetIdleTimer, { passive: true }))
  resetIdleTimer()
}

function unbindIdleWatch() {
  IDLE_EVENTS.forEach((evt) => window.removeEventListener(evt, resetIdleTimer))
  clearTimeout(idleTimer)
}

// —— 顶栏时钟 ——
const now = ref(new Date())
let clockTimer = null
const pad2 = (n) => String(n).padStart(2, '0')
const WEEK_NAMES = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

const clockDate = computed(() => {
  const d = now.value
  return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${WEEK_NAMES[d.getDay()]}`
})
const clockTime = computed(() => {
  const d = now.value
  return `${pad2(d.getHours())}:${pad2(d.getMinutes())}:${pad2(d.getSeconds())}`
})

// —— 顶栏天气 ——
// 定位优先用浏览器坐标；拿不到（拒绝授权 / 非 HTTPS 源）就让后端回退默认位置广州。
// 天气每 30 分钟刷新一次，后端对实况做了 10 分钟缓存，不会过度消耗接口配额。
const weather = ref(null)
let weatherTimer = null
let lastCoords = null

const weatherTip = computed(() => {
  const w = weather.value
  if (!w) return ''
  const parts = [w.text, `体感 ${w.feelsLike}°`, `湿度 ${w.humidity}%`]
  if (w.windDir) parts.push(`${w.windDir}${w.windScale}级`)
  return parts.filter(Boolean).join(' · ')
})

// 和风天气图标编码 → Element Plus 图标（图标库无雪天图标，雪与雾霾统一用 Cloudy）
function weatherIconOf(code) {
  const n = Number(code) || 0
  if (n === 100) return 'Sunny'
  if (n >= 150 && n <= 153) return 'MoonNight'
  if (n === 104 || (n >= 500 && n <= 515)) return 'Cloudy'
  if (n >= 101 && n <= 103) return 'PartlyCloudy'
  if (n === 302 || (n >= 303 && n <= 312)) return 'Lightning'
  if (n >= 300 && n <= 301) return 'Drizzling'
  if (n >= 313 && n <= 399) return 'Pouring'
  if (n >= 400 && n <= 499) return 'Cloudy'
  if (n >= 900) return 'WindPower'
  return 'Sunny'
}
const weatherIcon = computed(() => weatherIconOf(weather.value?.icon))

async function loadWeather(lat, lon) {
  try {
    const data = await weatherNow(lat == null || lon == null ? undefined : { lat, lon })
    weather.value = data || null
  } catch {
    // 天气属于弱功能：失败时保持静默，不打扰用户
  }
}

function refreshWeather() {
  if (lastCoords) {
    loadWeather(lastCoords.lat, lastCoords.lon)
    return
  }
  if (!navigator.geolocation) {
    loadWeather()
    return
  }
  navigator.geolocation.getCurrentPosition(
    (pos) => {
      lastCoords = { lat: pos.coords.latitude, lon: pos.coords.longitude }
      loadWeather(lastCoords.lat, lastCoords.lon)
    },
    () => loadWeather(), // 拒绝授权或超时 → 默认广州
    { timeout: 5000, maximumAge: 10 * 60 * 1000, enableHighAccuracy: false }
  )
}

// 中屏（769-1024px）折叠为图标导航；窄屏隐藏侧栏走抽屉
const winW = ref(window.innerWidth)
const collapseNav = computed(() => winW.value <= 1024)
function trackWidth() {
  winW.value = window.innerWidth
}

// 菜单分组：管理员端菜单项较多，按业务折叠成 5 组；菜单少于 9 项时仍用扁平列表
const menuGroups = [
  { key: 'workbench', title: '工作台', icon: 'Grid' },
  { key: 'reservation', title: '预约与签到', icon: 'Calendar' },
  { key: 'lab', title: '实验室与设备', icon: 'OfficeBuilding' },
  { key: 'system', title: '系统管理', icon: 'Setting' },
  { key: 'personal', title: '个人', icon: 'User' }
]

// 菜单定义（perms 命中任意一项即可见，* 代表全部权限）
const menuDefs = [
  { path: '/dashboard', title: '数据驾驶舱', icon: 'DataAnalysis', group: 'workbench', perms: ['statistics:view'] },
  { path: '/board', title: '实时占用看板', icon: 'Odometer', group: 'workbench', perms: ['lab:board:view'] },
  { path: '/ai', title: 'AI 助手', icon: 'ChatDotRound', group: 'workbench', always: true },
  { path: '/reservation/apply', title: '预约申请', icon: 'Calendar', group: 'reservation', perms: ['reservation:submit'] },
  { path: '/reservation/list', title: '预约管理', icon: 'Tickets', group: 'reservation', perms: ['reservation:list'] },
  { path: '/checkin/mine', title: '我的签到', icon: 'Stamp', group: 'reservation', perms: ['checkin:mine'] },
  { path: '/checkin/verify', title: '签到核销', icon: 'CircleCheck', group: 'reservation', perms: ['checkin:verify'] },
  { path: '/lab/info', title: '实验室管理', icon: 'OfficeBuilding', group: 'lab', perms: ['system:lab:list'] },
  { path: '/lab/slot', title: '开放时段配置', icon: 'Timer', group: 'lab', perms: ['system:lab:slotConfig'] },
  { path: '/lab/schedule', title: '实验室周日程', icon: 'Calendar', group: 'lab', always: true },
  { path: '/device/list', title: '设备台账', icon: 'Monitor', group: 'lab', perms: ['system:device:list'] },
  { path: '/device/repair', title: '报修闭环', icon: 'Tools', group: 'lab', perms: ['device:repair:list', 'device:repair:submit'] },
  { path: '/device/maintenance', title: '设备维保', icon: 'Tools', group: 'lab', perms: ['device:maintenance:list'] },
  { path: '/system/user', title: '用户管理', icon: 'User', group: 'system', perms: ['system:user:list'] },
  { path: '/system/role', title: '角色管理', icon: 'Avatar', group: 'system', perms: ['system:role:list'] },
  { path: '/system/permission', title: '权限管理', icon: 'Lock', group: 'system', perms: ['system:role:list'] },
  { path: '/system/operlog', title: '操作日志', icon: 'Document', group: 'system', perms: ['system:operlog:list'] },
  { path: '/system/loginlog', title: '登录日志', icon: 'Key', group: 'system', perms: ['system:loginlog:list'] },
  { path: '/system/online', title: '在线用户', icon: 'Connection', group: 'system', perms: ['system:online:list'] },
  { path: '/system/knowledge', title: 'AI 知识库', icon: 'AiKnowledgeIcon', group: 'system', perms: ['system:knowledge:manage'] },
  { path: '/system/setting', title: '系统设置', icon: 'Setting', group: 'system', perms: ['system:config:manage'] },
  { path: '/system/announcement', title: '系统公告', icon: 'BellFilled', group: 'system', perms: ['system:announcement:manage'] },
  { path: '/system/data-scope', title: '数据权限', icon: 'Lock', group: 'system', perms: ['system:user:edit'] },
  { path: '/notice', title: '消息中心', icon: 'Bell', group: 'personal', perms: ['notice:mine', 'notice:list'] },
  { path: '/profile', title: '个人中心', icon: 'UserFilled', group: 'personal', always: true }
]

// 按权限过滤菜单
const menus = computed(() => {
  const perms = userStore.permissions || []
  return menuDefs.filter((m) => m.always || perms.includes('*')
    || m.perms.some((p) => perms.includes(p)))
})

// 分组结构：少于 9 项时不分组（学生 / 教师菜单本身很短）
const navGroups = computed(() => {
  const visible = menus.value
  if (visible.length < 9) return []
  return menuGroups
    .map((g) => ({ ...g, items: visible.filter((m) => m.group === g.key) }))
    .filter((g) => g.items.length > 0)
})

const activeMenu = computed(() => route.path || '/board')

/** 当前页所属业务分组，用于顶栏面包屑 */
const currentGroup = computed(() => {
  const item = menuDefs.find((m) => m.path === route.path)
  const group = item && menuGroups.find((g) => g.key === item.group)
  return group ? group.title : '工作台'
})
const avatarSrc = computed(() => resolveAssetUrl(userStore.userInfo?.avatar))
const avatarText = computed(() => (userStore.userInfo?.realName || '管').slice(-1))

const roleText = computed(() => {
  const map = {
    SUPER_ADMIN: '超级管理员', ADMIN: '超级管理员',
    LAB_ADMIN: '实验室管理员', LABADMIN: '实验室管理员',
    TEACHER: '教师', STUDENT: '学生'
  }
  const r = userStore.roles?.[0]
  return (r && map[r]) || r || '用户'
})

async function refreshUnread() {
  try {
    unread.value = (await noticeUnreadCount()) || 0
  } catch {
    // 未读数获取失败不影响主流程
  }
  await pushNewNotices()
}

// —— 新消息推送 ——
// 轮询未读数时顺带拉取最新消息，发现比上次记录更新的消息后：
//  1) 已授权系统通知 → 弹浏览器系统通知（点击聚焦页面并跳转消息中心）
//  2) 未授权/不支持 → 页面内浮层（NoticeToast）兜底
// 已见消息的最大 ID 按用户存 sessionStorage，刷新页面后不会把旧消息重新弹一遍
function noticeStorageKey() {
  return `labwise_last_notice_${userStore.userInfo?.userId ?? 'anon'}`
}

/** 是否已建立过基线：inbox 为空时也需要记住「已经初始化过」，否则第一条新消息会被当成历史消息吞掉 */
function baselineStorageKey() {
  return `labwise_notice_baseline_${userStore.userInfo?.userId ?? 'anon'}`
}

let lastNoticeId = 0
let baselineChecked = false
let baselineReady = false

// —— SSE 实时推送 ——
// 轮询（60s）保留作为兜底：SSE 连接断开或服务重启时仍能靠轮询补到消息
let streamHandle = null

function onStreamNotice(notice) {
  if (!notice || !notice.id) return
  const id = Number(notice.id)
  if (id <= lastNoticeId) return
  saveLastNoticeId(id)
  unread.value += 1
  notifyNewNotices([notice])
}

function saveLastNoticeId(id) {
  lastNoticeId = id
  try {
    sessionStorage.setItem(noticeStorageKey(), String(id))
  } catch { /* 隐私模式等场景写不进就仅存内存 */ }
}

async function pushNewNotices() {
  try {
    // size 取 10：消息列表按「未读优先 + 时间倒序」排，只取 5 条容易漏掉最新的一条
    const page = await noticeMine({ current: 1, size: 10 })
    const records = page?.records || []
    if (!baselineChecked) {
      baselineChecked = true
      baselineReady = sessionStorage.getItem(baselineStorageKey()) === '1'
      if (!lastNoticeId) {
        lastNoticeId = Number(sessionStorage.getItem(noticeStorageKey()) || 0)
      }
    }
    // 取本页的最大 ID 作为基线：不能取首条，列表是「未读优先」排序，首条可能是很早的未读消息
    const maxId = records.reduce((max, n) => Math.max(max, n.id), 0)
    if (!baselineReady) {
      baselineReady = true
      try {
        sessionStorage.setItem(baselineStorageKey(), '1')
      } catch { /* 隐私模式忽略 */ }
      saveLastNoticeId(Math.max(maxId, lastNoticeId))
      return
    }
    if (!records.length) return
    // 只把「未读 + 比已见 ID 更新」的消息当作新消息：
    // 已读消息可能是刚被标记的旧消息，不能因为排序位置变化又被弹一遍
    const fresh = records.filter((n) => n.readFlag === 0 && n.id > lastNoticeId)
    if (maxId > lastNoticeId) {
      saveLastNoticeId(maxId)
    }
    if (!fresh.length) return
    notifyNewNotices(fresh)
  } catch {
    // 拉取失败不影响主流程
  }
}

/** 浏览器系统通知需要用户手势才能申请授权：监听首次点击后静默申请一次 */
function askNotifyPermission() {
  if (!('Notification' in window)) return
  if (Notification.permission === 'default') {
    const p = Notification.requestPermission()
    if (p && typeof p.catch === 'function') p.catch(() => {})
  }
}

function notifyNewNotices(list) {
  const canSystemNotify = 'Notification' in window && Notification.permission === 'granted'

  // 系统通知：同 tag 去重，避免同一消息重复弹；点击聚焦并进入消息中心
  if (canSystemNotify) {
    list.slice(0, 3).forEach((n) => {
      const notification = new Notification(n.title || '新消息', {
        body: n.content || '',
        tag: `labwise-notice-${n.id}`,
        icon: '/favicon.ico'
      })
      notification.onclick = () => {
        window.focus()
        router.push('/notice')
        notification.close()
      }
    })
    if (list.length > 3) {
      const extra = new Notification('消息中心', {
        body: `还有 ${list.length - 3} 条新消息，点击查看`,
        tag: 'labwise-notice-more',
        icon: '/favicon.ico'
      })
      extra.onclick = () => { window.focus(); router.push('/notice'); extra.close() }
    }
    return
  }

  // 页内浮层兜底（未授权系统通知时）：统一交给 NoticeToast 渲染，
  // 单卡分层 + 类型配色 + 最多 3 张，避免默认 ElNotification 多条堆叠刷屏
  pushToasts(list)
}

/** 浮层最多同时展示 3 张：新消息按到达顺序追加，超出后挤掉最旧的一张 */
const TOAST_MAX = 3
const toastItems = ref([])
let summarySeq = 0

function pushToasts(list) {
  const base = toastItems.value.filter((t) => !t.summary)
  const known = new Set(base.map((t) => t.id))
  const fresh = list
    .filter((n) => !known.has(n.id))
    .slice(0, TOAST_MAX)
    .map((n) => ({
      id: n.id,
      title: n.title,
      content: n.content,
      noticeType: n.noticeType,
      noticeTypeDesc: n.noticeTypeDesc
    }))
  const next = [...base, ...fresh]
  // 超过 3 条时追加一张汇总卡，点击直接进入消息中心
  if (list.length > TOAST_MAX) {
    summarySeq -= 1
    next.push({
      id: `summary-${summarySeq}`,
      summary: true,
      title: `还有 ${list.length - TOAST_MAX} 条新消息`,
      content: '点击进入消息中心查看全部未读消息'
    })
  }
  toastItems.value = next.slice(-TOAST_MAX)
}

function closeToast(id) {
  toastItems.value = toastItems.value.filter((t) => t.id !== id)
}

function openToast(item) {
  closeToast(item.id)
  router.push('/notice')
}

function onCommand(cmd) {
  if (cmd === 'profile') {
    router.push('/profile')
    return
  }
  if (cmd === 'notice') {
    router.push('/notice')
    return
  }
  if (cmd === 'logout') {
    ElMessageBox.confirm('确定退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(async () => {
      await userStore.doLogout()
      ElMessage.success('已退出登录')
      router.push('/login')
    }).catch(() => {})
  }
}

// 进入消息中心后未读清零，返回时刷新红点；同时收起浮层，避免同一批消息重复打扰
watch(() => route.path, () => {
  drawerVisible.value = false
  if (route.path === '/notice') toastItems.value = []
  refreshUnread()
})

onMounted(() => {
  // 每次进入应用都刷新一次用户信息：本地缓存的权限可能已过期
  // （例如管理员调整了角色权限），无条件刷新可避免"必须重新登录菜单才会更新"
  userStore.fetchInfo().catch(() => {})
  refreshUnread()
  // 轮询未读消息与新消息推送（60s），保证顶栏红点与系统通知及时
  timer = setInterval(refreshUnread, 60000)
  // 系统通知授权必须由用户手势触发：页面首次被点击时静默申请一次
  window.addEventListener('pointerdown', askNotifyPermission, { once: true })
  // 顶栏时钟每秒刷新
  clockTimer = setInterval(() => { now.value = new Date() }, 1000)
  // 天气：进入应用先取一次，之后每 30 分钟刷新
  refreshWeather()
  weatherTimer = setInterval(refreshWeather, 30 * 60 * 1000)
  // 维护模式与公告横幅
  loadPortal()
  portalTimer = setInterval(loadPortal, 5 * 60 * 1000)
  // 实时消息流：连上后新消息立即弹出，无需等待下一次轮询
  streamHandle = openNoticeStream({ onNotice: onStreamNotice })
  window.addEventListener('resize', trackWidth)
  bindIdleWatch()
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
  if (clockTimer) clearInterval(clockTimer)
  if (weatherTimer) clearInterval(weatherTimer)
  if (portalTimer) clearInterval(portalTimer)
  streamHandle?.close()
  window.removeEventListener('resize', trackWidth)
  unbindIdleWatch()
})
</script>

<style scoped lang="scss">
/* 顶部通告条：维护模式优先于公告，公告只展示第一条，其余收进 tooltip */
.portal-bar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.4;
  background: rgba(64, 158, 255, 0.12);
  border: 1px solid rgba(64, 158, 255, 0.3);
  color: var(--ink-1);
}

.portal-bar__title {
  flex: none;
  font-weight: 600;
}

.portal-bar__text {
  flex: 1;
  min-width: 0;
  color: var(--ink-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.portal-bar__more {
  flex: none;
  color: var(--ink-3);
  cursor: default;
}

.portal-bar--warning {
  background: rgba(230, 162, 60, 0.14);
  border-color: rgba(230, 162, 60, 0.35);
}

.portal-bar--urgent,
.portal-bar--maintenance {
  background: rgba(245, 108, 108, 0.14);
  border-color: rgba(245, 108, 108, 0.4);
}

.portal-tip {
  max-width: 360px;
  margin-bottom: 6px;
  white-space: pre-wrap;
}

.layout-root {
  height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 14px 16px;
  gap: 14px;
  overflow: hidden;
}

.topbar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 18px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.nav-toggle {
  display: none;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  border: 1px solid var(--glass-border);
  background: var(--surface-btn);
  color: var(--ink-2);
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;
}

.brand-logo {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: var(--accent-gradient);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 18px rgba(91, 140, 255, 0.4);
  flex-shrink: 0;
}

.brand-text {
  min-width: 0;
}

.brand-title {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-1);
  letter-spacing: 0.3px;
  white-space: nowrap;
}

.brand-sub {
  font-size: 11px;
  color: var(--ink-3);
  letter-spacing: 1px;
  text-transform: uppercase;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

// 顶栏日期时间：日期在上、时间在下，右对齐贴近主题按钮
.clock {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  line-height: 1.25;
  white-space: nowrap;
  margin-right: 2px;

  .clock-date {
    font-size: 11px;
    color: var(--ink-3);
  }

  .clock-time {
    font-size: 14px;
    font-weight: 600;
    color: var(--ink-1);
    // 等宽数字：秒数跳动时宽度不抖动
    font-variant-numeric: tabular-nums;
    letter-spacing: 0.3px;
  }
}

// 天气胶囊：与时钟并排，弱强调，不抢视觉重心
.weather {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border-radius: 999px;
  background: rgba(91, 140, 255, 0.08);
  color: var(--ink-2);
  white-space: nowrap;
  cursor: default;

  .weather-temp {
    font-size: 13px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }

  .weather-city {
    font-size: 11px;
    color: var(--ink-3);
  }
}

.icon-btn {
  position: relative;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  border: 1px solid var(--glass-border);
  background: var(--surface-btn);
  color: var(--ink-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;

  &:hover {
    color: var(--accent);
    border-color: rgba(91, 140, 255, 0.4);
    transform: translateY(-1px);
  }

  .dot {
    position: absolute;
    top: -4px;
    right: -4px;
    min-width: 17px;
    height: 17px;
    padding: 0 4px;
    border-radius: 999px;
    background: linear-gradient(135deg, #ff5c7a, #ff8a5c);
    color: #fff;
    font-size: 10px;
    line-height: 17px;
    text-align: center;
    font-weight: 700;
    box-shadow: 0 2px 6px rgba(255, 92, 122, 0.5);
  }
}

.user-block {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  line-height: 1.2;
}

.user-name {
  font-weight: 600;
  font-size: 14px;
  color: var(--ink-1);
}

.user-role {
  font-size: 11px;
  color: var(--ink-3);
}

.more-icon {
  cursor: pointer;
  color: var(--ink-3);
  margin-left: 4px;
}

.layout-body {
  flex: 1;
  display: flex;
  gap: 14px;
  min-height: 0;

  > * { min-width: 0; }
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
  padding: 12px 10px;
  overflow-y: auto;
  // 侧栏贴边铺满，去掉玻璃卡默认投影：否则底边一条灰影会露在页面留白里
  box-shadow: none;
  // 隐藏滚动条但保留滚轮滚动能力
  scrollbar-width: none;      // Firefox
  -ms-overflow-style: none;   // 旧版 Edge/IE
  &::-webkit-scrollbar {      // Chromium
    width: 0;
    height: 0;
  }
}

.main-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  overflow-x: hidden;
  border-radius: var(--radius-lg);
  padding: 6px 2px;
}

.drawer-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 8px 16px;
}

// 页面切换过渡
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.25s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(10px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

// —— 响应式 ——
// 中屏：折叠为纯图标导航，给主内容让出空间
@media (max-width: 1024px) {
  .layout-root {
    padding: 8px 10px;
    gap: 10px;
  }

  .brand-text {
    display: none;
  }

  .sidebar {
    width: 60px;
    padding: 12px 6px;
  }
}

// 窄屏：侧栏整体收起，改用抽屉导航
@media (max-width: 768px) {
  .nav-toggle {
    display: flex;
  }

  // 窄屏顶栏空间紧张：日期时间与天气改为紧凑形态而不是直接隐藏
  // 左上角只保留抽屉开关，品牌图标让位给时钟与天气
  .brand {
    flex-shrink: 0;
  }

  .brand .brand-logo {
    display: none;
  }

  .clock {
    display: flex;
    flex-direction: row;
    align-items: baseline;
    gap: 6px;
    margin-right: 0;

    // 窄屏只保留时间，日期在页面内已有展示
    .clock-date {
      display: none;
    }

    .clock-time {
      font-size: 13px;
      letter-spacing: 0;
    }
  }

  .weather {
    display: flex;
    padding: 4px 8px;
    gap: 4px;

    // 城市名在窄屏舍弃，靠 title 无法查看，保留温度更实用
    .weather-city {
      display: none;
    }

    .weather-temp {
      font-size: 12px;
    }
  }

  .topbar-right {
    gap: 6px;
  }

  .icon-btn {
    width: 34px;
    height: 34px;
    border-radius: 10px;
  }

  .user-block {
    gap: 6px;
  }

  .sidebar {
    display: none;
  }

  .topbar {
    padding: 8px 12px;
  }

  .brand-logo {
    width: 38px;
    height: 38px;
    border-radius: 12px;
  }

  .main-content {
    padding: 4px 0;
  }
}

@media (max-width: 480px) {
  .user-meta {
    display: none;
  }
}
</style>

<style scoped lang="scss">
// ============================================================
//  精密工作台布局：深色通栏侧栏 + 白色工作区
// ============================================================
.layout-root {
  height: 100dvh;
  display: flex;
  flex-direction: row;
  align-items: stretch;
  padding: 0;
  gap: 0;
  overflow: hidden;
  background: transparent;
}

.sidebar {
  width: 236px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  padding: 0;
  background: linear-gradient(180deg, var(--nav) 0%, var(--nav-2) 100%);
  border-right: 1px solid var(--nav-border);
  box-shadow: inset -1px 0 rgba(255, 255, 255, 0.03);
}

.sidebar-brand {
  flex: none;
  min-height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 16px;
  color: #fff;
  text-decoration: none;
  border-bottom: 1px solid var(--nav-border);

  .brand-logo {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    background: var(--accent-gradient);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 6px 16px rgba(43, 84, 196, 0.35);
    flex: none;
  }
}

.sidebar-brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
  min-width: 0;

  strong {
    font-size: 16px;
    font-weight: 700;
    letter-spacing: 0.2px;
    color: #fff;
  }

  small {
    font-size: 10px;
    color: var(--nav-muted);
    letter-spacing: 0.08em;
    white-space: nowrap;
  }
}

.sidebar-links {
  flex: 1;
  min-height: 0;
  padding: 10px 8px;

  :deep(.el-scrollbar__wrap) {
    overflow-x: hidden;
    overscroll-behavior-y: contain;
  }
}

.workspace {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
}

// 顶部通告条：整条贴边，不再做成悬浮卡片
.portal-bar {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px var(--workspace-gutter);
  font-size: 12.5px;
  line-height: 1.4;
  background: var(--primary-soft);
  border-bottom: 1px solid rgba(51, 95, 214, 0.16);
  color: var(--ink-1);
}

.portal-bar__title {
  flex: none;
  font-weight: 600;
}

.portal-bar__text {
  flex: 1;
  min-width: 0;
  color: var(--ink-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.portal-bar__more {
  flex: none;
  color: var(--ink-3);
  cursor: default;
}

.portal-bar--warning {
  background: var(--warning-bg);
  border-bottom-color: rgba(165, 104, 15, 0.2);
}

.portal-bar--urgent,
.portal-bar--maintenance {
  background: var(--danger-bg);
  border-bottom-color: rgba(178, 59, 74, 0.22);
}

.portal-tip {
  max-width: 360px;
  margin-bottom: 6px;
  white-space: pre-wrap;
}

.topbar {
  min-height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px var(--workspace-gutter);
  background: var(--surface);
  border-bottom: 1px solid var(--hairline);
  border-radius: 0;
  box-shadow: none;
}

.topbar-left,
.workspace-crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.workspace-crumb {
  font-size: 13px;
  color: var(--ink-3);

  .el-icon { font-size: 12px; color: var(--ink-3); }

  strong {
    color: var(--ink-1);
    font-weight: 600;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.nav-toggle {
  display: none;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-2);
  align-items: center;
  justify-content: center;
  cursor: pointer;
  flex-shrink: 0;

  &:hover { background: var(--surface-2); }
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.clock {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  justify-content: center;
  line-height: 1.22;
  white-space: nowrap;
  margin-right: 2px;

  .clock-date {
    font-size: 10.5px;
    color: var(--ink-3);
  }

  .clock-time {
    font-size: 13px;
    font-weight: 600;
    color: var(--ink-1);
    font-variant-numeric: tabular-nums;
    letter-spacing: 0.2px;
  }
}

.weather {
  display: flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: 999px;
  background: var(--surface-2);
  color: var(--ink-2);
  white-space: nowrap;
  cursor: default;

  .weather-temp {
    font-size: 12.5px;
    font-weight: 600;
    font-variant-numeric: tabular-nums;
  }

  .weather-city {
    font-size: 10.5px;
    color: var(--ink-3);
  }
}

.icon-btn {
  position: relative;
  width: 36px;
  height: 36px;
  border-radius: 8px;
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-2);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 0.16s ease, color 0.16s ease;

  &:hover {
    color: var(--primary);
    background: var(--surface-2);
    border-color: var(--hairline);
    transform: none;
  }

  .dot {
    position: absolute;
    top: -4px;
    right: -4px;
    min-width: 17px;
    height: 17px;
    padding: 0 4px;
    border-radius: 999px;
    background: var(--danger);
    color: #fff;
    font-size: 10px;
    line-height: 17px;
    text-align: center;
    font-weight: 700;
    box-shadow: 0 2px 6px rgba(178, 59, 74, 0.4);
  }
}

.user-block {
  display: flex;
  align-items: center;
  gap: 8px;
  border-left: 1px solid var(--hairline);
  padding-left: 10px;
}

.user-name {
  font-weight: 600;
  font-size: 13.5px;
  color: var(--ink-1);
}

.user-role {
  font-size: 10.5px;
  color: var(--ink-3);
}

.more-icon {
  cursor: pointer;
  color: var(--ink-3);
  margin-left: 2px;
}

.main-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  overflow-x: hidden;
  border-radius: 0;
  padding: var(--gap-5) var(--workspace-gutter) 0;
}

// 移动端抽屉：沿用深色侧栏
:global(.nav-drawer .el-drawer__body) {
  background: linear-gradient(180deg, var(--nav) 0%, var(--nav-2) 100%);
  color: var(--nav-text);
  padding: 0;
  display: flex;
  flex-direction: column;
}

.drawer-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--nav-border);

  .brand-logo {
    width: 34px;
    height: 34px;
    border-radius: 10px;
    background: var(--accent-gradient);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    flex: none;
  }

  .sidebar-brand__text strong { color: #fff; }
}

// 页面切换过渡
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.22s ease;
}
.fade-slide-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.fade-slide-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 1024px) {
  .sidebar {
    width: 66px;
    padding: 0;
  }

  .sidebar-brand {
    padding: 0;
    justify-content: center;
  }

  .sidebar-brand__text {
    display: none;
  }
}

@media (max-width: 768px) {
  .nav-toggle { display: flex; }

  .sidebar { display: none; }

  .topbar {
    min-height: 54px;
    padding-inline: 8px;
  }

  .topbar-right { gap: 4px; }

  .clock .clock-date,
  .weather .weather-city,
  .user-meta { display: none; }

  // 窄屏面包屑只保留当前页标题，分组名与箭头让位给工具按钮
  .workspace-crumb span,
  .workspace-crumb .el-icon { display: none; }

  .weather { padding: 4px 6px; }

  .icon-btn {
    width: 34px;
    height: 34px;
  }

  .user-block {
    padding-left: 6px;
    gap: 4px;
  }

  .main-content {
    padding: 14px 12px 0;
  }

  .portal-bar {
    padding-inline: 12px;
  }
}

@media (max-width: 420px) {
  .weather { display: none; }
}

@media (max-width: 360px) {
  .workspace-crumb strong { display: none; }
}
</style>
