<template>
  <div class="page-container" v-loading="loading">
    <!-- 欢迎横幅 + 快捷入口 -->
    <WelcomeBanner />

    <!-- 概览小节标题 -->
    <div class="section-head">
      <div>
        <h2 class="section-title">运行概览</h2>
        <p class="section-sub">实验室、设备与预约的实时汇总</p>
      </div>
      <span class="section-meta">{{ isOperator ? '管理视角' : '我的视角' }}</span>
    </div>

    <!-- 运维工具条：使用率报表按周期导出，仅管理角色可见 -->
    <div v-if="isOperator" class="dash-toolbar">
      <span class="chart-chip">统计区间内的有效预约（已通过 + 已完成）</span>
      <div class="dash-toolbar__right">
        <el-select v-model="exportDays" size="small" style="width: 118px" @change="doUsageExport">
          <el-option :value="7" label="近 7 天" />
          <el-option :value="30" label="近 30 天" />
          <el-option :value="90" label="近 90 天" />
        </el-select>
        <el-button size="small" :loading="exporting" @click="doUsageExport">
          <el-icon><Download /></el-icon> 使用率报表
        </el-button>
      </div>
    </div>

    <!-- 概览指标卡 -->
    <div class="stat-grid">
      <StatCard
        v-for="c in cards" :key="c.key"
        :label="c.label" :value="c.value" :suffix="c.suffix"
        :icon="c.icon" :tone="c.tone"
      />
    </div>

    <!-- 左侧待办 + 右侧图表组合（待办属运维视角，非管理角色不渲染） -->
    <div class="mid-grid" :class="{ 'no-todo': !isOperator }">
      <TodoPanel
        v-if="isOperator"
        :pending-approval="overview.pendingApproval ?? 0"
        :pending-repair="overview.pendingRepair ?? 0"
        :fault-device="overview.faultDevice ?? 0"
        :today-reservation="overview.todayReservation ?? 0"
      />

      <div class="chart-stack">
        <ChartBox title="近 7 日预约趋势" :option="trendOption" :height="chartH" color="#335fd6">
          <template #extra>
            <span class="chart-chip">单位：场次</span>
          </template>
        </ChartBox>

        <!-- 状态分布含待审核/已驳回等管理态，仅管理角色展示 -->
        <ChartBox
          v-if="isOperator"
          title="预约状态分布" :option="statusOption" :height="chartH" color="#1f7a5a"
        >
          <template #extra>
            <span class="chart-chip">共 {{ totalReservation }} 笔</span>
          </template>
          <!-- 窄屏图例改由 HTML 排版，避免换行文字压住环形图 -->
          <template #footer>
            <ul v-if="compact" class="pie-legend">
              <li v-for="(s, i) in rawStatus" :key="s.name">
                <i :style="{ background: STATUS_COLORS[i % STATUS_COLORS.length] }"></i>
                <span>{{ s.name }}</span>
                <b>{{ s.value }}</b>
              </li>
            </ul>
          </template>
        </ChartBox>
      </div>
    </div>

    <!-- 底部图表行 -->
    <div class="chart-grid">
      <ChartBox title="热门实验室 TOP10" :option="hotOption" :height="chartH2" color="#335fd6" />
      <ChartBox title="实验室类型分布" :option="typeOption" :height="chartH2" color="#6b4fd8">
        <!-- 窄屏图例改由 HTML 排版，避免换行文字压住环形图 -->
        <template #footer>
          <ul v-if="compact" class="pie-legend">
            <li v-for="(t, i) in rawType" :key="t.name">
              <i :style="{ background: TYPE_COLORS[i % TYPE_COLORS.length] }"></i>
              <span>{{ t.name }}</span>
              <b>{{ t.value }}</b>
            </li>
          </ul>
        </template>
      </ChartBox>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { isDark } from '@/utils/theme'
import { useUserStore } from '@/store/user'
import StatCard from './components/StatCard.vue'
import WelcomeBanner from './components/WelcomeBanner.vue'
import TodoPanel from './components/TodoPanel.vue'
import ChartBox from './components/ChartBox.vue'
import {
  statsOverview, statsHotLabs, statsReservationStatus,
  statsReservationTrend, statsLabType, statsQuality, statsUsageExport
} from '@/api'

const loading = ref(true)
const overview = ref({})
// 履约质量指标：通过率 / 驳回率 / 爽约率 / 平均审批时长
const quality = ref({})
const exportDays = ref(30)
const exporting = ref(false)
const userStore = useUserStore()

// 随视口宽度自适应图表高度，保证窄屏下图表仍可读、不畸变
const winW = ref(window.innerWidth)
function trackWidth() { winW.value = window.innerWidth }
onMounted(() => window.addEventListener('resize', trackWidth))
onBeforeUnmount(() => window.removeEventListener('resize', trackWidth))

const chartH = computed(() => winW.value < 640 ? '240px' : winW.value < 1180 ? '270px' : '300px')
const chartH2 = computed(() => winW.value < 640 ? '280px' : '320px')

// 窄屏标记：图表内部布局（边距/标签/柱宽）随之收敛，保证跨屏观感一致
const compact = computed(() => winW.value < 640)

// 图表配色随主题切换：轴/网格/标签/提示框与扇区描边都需要明暗两套取值
const palette = computed(() => {
  const dark = isDark.value
  return {
    axisLine: dark ? 'rgba(150, 165, 190, 0.26)' : 'rgba(123, 136, 156, 0.26)',
    splitLine: dark ? 'rgba(150, 165, 190, 0.12)' : 'rgba(123, 136, 156, 0.12)',
    label: dark ? '#8595aa' : '#7b889c',
    sectorBorder: dark ? '#161f2b' : '#ffffff',
    symbolBorder: dark ? '#161f2b' : '#ffffff'
  }
})

const axisStyle = computed(() => {
  const p = palette.value
  return {
    axisLine: { lineStyle: { color: p.axisLine } },
    axisTick: { show: false },
    axisLabel: { color: p.label },
    splitLine: { lineStyle: { color: p.splitLine } }
  }
})

const tooltipStyle = computed(() => {
  const dark = isDark.value
  return {
    backgroundColor: dark ? 'rgba(22, 31, 43, 0.97)' : 'rgba(255, 255, 255, 0.98)',
    borderColor: dark ? '#2a3648' : '#e4e9f1',
    textStyle: { color: dark ? '#edf2f9' : '#16202e' },
    extraCssText: 'box-shadow:0 12px 30px -14px rgba(20,32,54,.3);border-radius:10px;'
  }
})

// 是否为运维/管理视角：决定驾驶舱里的待办面板、状态分布图与部分指标卡是否展示。
// 驾驶舱面向全体登录用户开放，但「用户总数 / 待审核预约 / 待处理报修 / 故障设备」
// 属于管理侧数据（账号规模、审批与运维待办），学生看到既无意义也会暴露系统内部信息。
const isOperator = computed(() =>
  userStore.hasPerm('reservation:approve') || userStore.hasPerm('system:user:list'))

const cards = computed(() => {
  const o = overview.value
  const q = quality.value
  const all = [
    { key: 'lab', label: '实验室总数', value: o.labTotal ?? 0, icon: 'OfficeBuilding', tone: 'blue' },
    { key: 'device', label: '设备总数', value: o.deviceTotal ?? 0, icon: 'Monitor', tone: 'teal' },
    { key: 'user', label: '用户总数', value: o.userTotal ?? 0, icon: 'User', tone: 'amber', adminOnly: true },
    { key: 'resv', label: '预约总数', value: o.reservationTotal ?? 0, icon: 'Calendar', tone: 'violet' },
    { key: 'today', label: '今日预约', value: o.todayReservation ?? 0, icon: 'Sunny', tone: 'amber' },
    { key: 'pending', label: '待审核预约', value: o.pendingApproval ?? 0, icon: 'BellFilled', tone: 'blue', adminOnly: true },
    { key: 'repair', label: '未完成报修', value: o.pendingRepair ?? 0, icon: 'Tools', tone: 'rose', adminOnly: true },
    { key: 'fault', label: '故障设备', value: o.faultDevice ?? 0, icon: 'WarnTriangleFilled', tone: 'rose', adminOnly: true },
    { key: 'approvalRate', label: '预约通过率', value: q.approvalRate ?? 0, suffix: '%', icon: 'CircleCheck', tone: 'teal', adminOnly: true },
    { key: 'rejectRate', label: '预约驳回率', value: q.rejectRate ?? 0, suffix: '%', icon: 'CircleClose', tone: 'rose', adminOnly: true },
    { key: 'noShowRate', label: '爽约率', value: q.noShowRate ?? 0, suffix: '%', icon: 'AlarmClock', tone: 'amber', adminOnly: true },
    { key: 'avgApproval', label: '平均审批时长', value: q.avgApprovalMinutes ?? 0, suffix: '分钟', icon: 'Timer', tone: 'blue', adminOnly: true }
  ]
  return all.filter((c) => !c.adminOnly || isOperator.value)
})

const totalReservation = computed(() => overview.value.reservationTotal ?? 0)

const trendOption = ref({})
const statusOption = ref({})
const hotOption = ref({})
const typeOption = ref({})

// 保留原始数据，跨断点时按新尺寸重建图表选项
const rawTrend = ref([])
const rawStatus = ref([])
const rawHot = ref([])
const rawType = ref([])

// ECharts 只在图表组件内异步加载；这里只构造简单对象，不提前引入 echarts

function rebuildCharts() {
  buildTrend(rawTrend.value)
  buildStatus(rawStatus.value)
  buildHot(rawHot.value)
  buildType(rawType.value)
}

watch([compact, isDark], rebuildCharts)

async function loadAll() {
  loading.value = true
  try {
    const [ov, trend, status, hot, types, q] = await Promise.all([
      statsOverview(),
      statsReservationTrend(7),
      statsReservationStatus(),
      statsHotLabs(10),
      statsLabType(),
      statsQuality()
    ])
    overview.value = ov
    quality.value = q || {}
    rawTrend.value = trend
    rawStatus.value = status
    rawHot.value = hot
    rawType.value = types
    rebuildCharts()
  } finally {
    loading.value = false
  }
}

/** 使用率报表导出：仍走 axios 以携带 JWT，业务异常时后端返回 JSON 而不是 xlsx */
async function doUsageExport() {
  exporting.value = true
  try {
    const res = await statsUsageExport(exportDays.value)
    const blob = res.data
    if (blob.type && blob.type.includes('json')) {
      const body = JSON.parse(await blob.text())
      ElMessage.error(body.message || '导出失败')
      return
    }
    const fileName = parseFileName(res.headers['content-disposition']) || '使用率报表.xlsx'
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = fileName
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('报表已导出')
  } catch {
    // 网络 / 权限错误已由响应拦截器提示
  } finally {
    exporting.value = false
  }
}

/** 后端以 ISO-8859-1 字节承载中文文件名，需要按字节还原为 UTF-8 */
function parseFileName(disposition) {
  if (!disposition) return ''
  const m = /filename\*?=(?:UTF-8'')?["']?([^"';]+)/i.exec(disposition)
  if (!m) return ''
  try {
    const bytes = Uint8Array.from(m[1], (c) => c.charCodeAt(0))
    return new TextDecoder('utf-8').decode(bytes)
  } catch {
    return ''
  }
}

function buildTrend(trend) {
  const dates = trend.map((t) => t.date.slice(5))
  const counts = trend.map((t) => t.count)
  const c = compact.value
  const p = palette.value
  trendOption.value = {
    tooltip: { trigger: 'axis', ...tooltipStyle.value },
    grid: c
      ? { left: 30, right: 12, top: 26, bottom: 26 }
      : { left: 44, right: 20, top: 36, bottom: 30 },
    xAxis: { type: 'category', data: dates, boundaryGap: false, ...axisStyle.value },
    yAxis: { type: 'value', minInterval: 1, ...axisStyle.value },
    series: [{
      name: '预约数', type: 'line', smooth: true, data: counts,
      symbol: 'circle', symbolSize: c ? 7 : 9,
      lineStyle: { width: 2.5, color: '#335fd6' },
      itemStyle: { color: '#335fd6', borderColor: p.symbolBorder, borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(51,95,214,0.18)' },
            { offset: 1, color: 'rgba(51,95,214,0.01)' }
          ]
        }
      }
    }]
  }
}

// 环形图配色：窄屏 HTML 图例与 ECharts 图例共用，保证颜色对应一致
const STATUS_COLORS = ['#335fd6', '#1f7a5a', '#c07a1f', '#b23b4a', '#6b4fd8', '#4a7fa8']
const TYPE_COLORS = ['#335fd6', '#1f7a8c', '#c07a1f', '#6b4fd8', '#b23b4a', '#1f7a5a', '#8a6a3a']

function buildStatus(status) {
  const pieColors = STATUS_COLORS
  const c = compact.value
  const p = palette.value
  statusOption.value = {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 笔（{d}%）', ...tooltipStyle.value },
    // 窄屏图例由卡片底部的 HTML 列表承载，避免换行文字压住环体
    legend: c
      ? { show: false }
      : { bottom: 0, icon: 'circle', itemWidth: 9, textStyle: { color: p.label } },
    color: pieColors,
    series: [{
      name: '状态', type: 'pie',
      radius: c ? ['36%', '60%'] : ['46%', '68%'],
      center: c ? ['50%', '50%'] : ['50%', '46%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: p.sectorBorder, borderWidth: 2 },
      // 窄屏改用图例承载名称，避免扇区标签重叠
      label: c
        ? { show: false }
        : { show: true, formatter: '{b}\n{d}%', color: p.label, fontSize: 11 },
      labelLine: { show: !c },
      data: status.map((s) => ({ name: s.name, value: s.value }))
    }]
  }
}

function buildHot(hot) {
  const data = hot.slice().reverse()
  const c = compact.value
  const p = palette.value
  // 窄屏纵轴留白按最长实验室名计算，避免名称被裁掉（上限 132px，给柱体留出空间）
  const labelFont = c ? 10 : 12
  const longest = data.reduce((m, h) => Math.max(m, (h.labName || '未知').length), 0)
  const labelWidth = c ? Math.min(132, longest * labelFont + 12) : 110
  hotOption.value = {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, ...tooltipStyle.value },
    grid: c
      ? { left: labelWidth, right: 26, top: 12, bottom: 28 }
      : { left: 110, right: 30, top: 16, bottom: 34 },
    xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: p.splitLine } }, axisLabel: { color: p.label } },
    yAxis: {
      type: 'category', data: data.map((h) => h.labName || '未知'),
      ...axisStyle.value,
      axisLabel: { color: p.label, fontSize: labelFont }
    },
    series: [{
      type: 'bar', data: data.map((h) => h.bookingCount),
      barWidth: c ? 12 : 16,
      itemStyle: {
        borderRadius: [0, 6, 6, 0],
        color: '#335fd6'
      },
      label: { show: true, position: 'right', color: p.label, fontSize: c ? 10 : 12, padding: [0, 0, 0, 6] }
    }]
  }
}

function buildType(types) {
  const colors = TYPE_COLORS
  const c = compact.value
  const p = palette.value
  typeOption.value = {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 间（{d}%）', ...tooltipStyle.value },
    // 窄屏图例由卡片底部的 HTML 列表承载，类型再多也不会压住环形图
    legend: c
      ? { show: false }
      : { bottom: 0, icon: 'circle', itemWidth: 9, textStyle: { color: p.label } },
    color: colors,
    series: [{
      name: '类型', type: 'pie',
      radius: c ? ['36%', '60%'] : ['40%', '66%'],
      center: c ? ['50%', '50%'] : ['50%', '46%'],
      itemStyle: { borderRadius: 6, borderColor: p.sectorBorder, borderWidth: 2 },
      label: c
        ? { show: false }
        : { show: true, formatter: '{b}\n{d}%', color: p.label, fontSize: 11 },
      labelLine: { show: !c },
      data: types.map((t) => ({ name: t.name, value: t.value }))
    }]
  }
}

onMounted(loadAll)
</script>

<style scoped lang="scss">
.page-container {
  padding: 4px 2px 30px;
  display: flex;
  flex-direction: column;
  gap: 16px;

  > * { min-width: 0; }
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  margin-top: 2px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 650;
  letter-spacing: -0.01em;
  color: var(--ink-1);
}

.section-sub {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--ink-3);
}

.section-meta {
  font-size: 11.5px;
  color: var(--ink-3);
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;

  > * { min-width: 0; }
}

.mid-grid {
  display: grid;
  grid-template-columns: 300px minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;

  > * { min-width: 0; }

  // 无待办面板时（学生端）图表独占整行，避免被 300px 列位挤窄
  &.no-todo {
    grid-template-columns: minmax(0, 1fr);
  }
}

.chart-stack {
  display: grid;
  // 自适应列数：两张图时并排，只剩趋势图时自动铺满一行
  grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
  gap: 16px;

  > * { min-width: 0; }
}

.chart-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;

  > * { min-width: 0; }
}

.chart-chip {
  font-size: 11.5px;
  color: var(--ink-3);
  background: var(--surface-2);
  border: 1px solid var(--hairline);
  padding: 3px 9px;
  border-radius: 6px;
  white-space: nowrap;
}

/* 运维工具条：说明文字靠左，导出控件靠右；窄屏自动换行不溢出 */
.dash-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px 12px;
  padding: 0 2px;
}

.dash-toolbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

// 窄屏环形图图例：普通流式排版，换行时只会向下撑高卡片，不会覆盖图表
.pie-legend {
  list-style: none;
  margin: 8px 0 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 6px 16px;

  li {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 11px;
    line-height: 1.5;
    color: var(--ink-3);
    min-width: 0;
  }

  i {
    flex: none;
    width: 8px;
    height: 8px;
    border-radius: 50%;
  }

  b {
    font-weight: 600;
    color: var(--ink-2);
  }
}

// 中屏：指标卡回落 2 列（8 张卡每行填满）；待办与图表、图表同行改单列堆叠
@media (max-width: 1180px) {
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
  .mid-grid { grid-template-columns: 1fr; }
  .chart-stack, .chart-grid { grid-template-columns: 1fr; }
}

// 窄屏：收紧间距，保持模块形态一致
@media (max-width: 640px) {
  .page-container { gap: 12px; }
  .stat-grid { gap: 12px; }
}
</style>