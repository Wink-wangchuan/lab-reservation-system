<template>
  <div class="page-container">
    <!-- 维保概览：到期/逾期是最需要被看到的数字，放在列表上方 -->
    <div class="stat-row">
      <div class="glass-card stat-card">
        <div class="sc-value">{{ stats.total ?? 0 }}</div>
        <div class="sc-label">维保记录</div>
      </div>
      <div class="glass-card stat-card">
        <div class="sc-value sc-value--warn">{{ stats.dueSoon ?? 0 }}</div>
        <div class="sc-label">30 天内到期</div>
      </div>
      <div class="glass-card stat-card">
        <div class="sc-value sc-value--danger">{{ stats.overdue ?? 0 }}</div>
        <div class="sc-label">已逾期</div>
      </div>
      <div class="glass-card stat-card">
        <div class="sc-value">{{ stats.thisMonth ?? 0 }}</div>
        <div class="sc-label">本月已维保</div>
      </div>
    </div>

    <div class="glass-card">
      <div class="toolbar">
        <div class="page-title">
          <el-icon><Tools /></el-icon>
          设备维保台账
        </div>
        <div class="toolbar-right">
          <el-input v-model="query.keyword" placeholder="设备/编号/维保人" clearable style="width: 180px" @keyup.enter="load" @clear="load" />
          <el-select v-model="query.maintenanceType" placeholder="维保类型" clearable style="width: 140px" @change="load">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
          <el-select v-model="query.labId" placeholder="实验室" clearable style="width: 160px" @change="load">
            <el-option v-for="l in labs" :key="l.id" :label="l.labName" :value="l.id" />
          </el-select>
          <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px" @change="load">
            <el-option label="已完成" :value="1" />
            <el-option label="计划中" :value="0" />
          </el-select>
          <el-checkbox v-model="query.dueSoon" @change="load">仅看即将到期</el-checkbox>
          <el-button type="primary" @click="load"><el-icon><Search /></el-icon> 查询</el-button>
          <el-button type="primary" @click="openEdit()"><el-icon><Plus /></el-icon> 新增维保</el-button>
        </div>
      </div>

      <el-table v-if="!isMobile" v-loading="loading" :data="records" stripe border>
        <el-table-column label="设备" min-width="200">
          <template #default="{ row }">
            <div class="cell-main">{{ row.deviceName || '-' }}</div>
            <div class="cell-sub">{{ row.deviceCode || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="实验室" prop="labName" width="160" />
        <el-table-column label="类型" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.maintenanceTypeDesc || row.maintenanceType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="维保日期" prop="maintainDate" width="110" />
        <el-table-column label="下次维保" width="170">
          <template #default="{ row }">
            <template v-if="row.nextMaintainDate">
              <div>{{ row.nextMaintainDate }}</div>
              <div :class="['due-text', row.overdue ? 'is-danger' : (row.daysLeft <= 30 ? 'is-warn' : '')]">
                {{ dueText(row) }}
              </div>
            </template>
            <span v-else class="cell-sub">周期外</span>
          </template>
        </el-table-column>
        <el-table-column label="维保人" prop="maintainer" width="100" />
        <el-table-column label="费用" width="110" align="right">
          <template #default="{ row }">{{ row.cost != null ? `¥ ${row.cost}` : '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '已完成' : '计划中' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="doDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 窄屏卡片列表 -->
      <div v-else v-loading="loading" class="maint-cards">
        <div v-for="row in records" :key="row.id" class="maint-card">
          <div class="maint-card__head">
            <span class="maint-card__name">{{ row.deviceName || '-' }}</span>
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '已完成' : '计划中' }}
            </el-tag>
          </div>
          <div class="cell-sub">{{ row.deviceCode }}</div>
          <div v-if="row.nextMaintainDate" :class="['due-text', row.overdue ? 'is-danger' : (row.daysLeft <= 30 ? 'is-warn' : '')]">
            下次维保 {{ row.nextMaintainDate }}（{{ dueText(row) }}）
          </div>
          <div class="maint-card__grid">
            <div><span class="cell-sub">类型</span> {{ row.maintenanceTypeDesc || row.maintenanceType }}</div>
            <div><span class="cell-sub">实验室</span> {{ row.labName || '-' }}</div>
            <div><span class="cell-sub">维保日期</span> {{ row.maintainDate }}</div>
            <div><span class="cell-sub">维保人</span> {{ row.maintainer || '-' }}</div>
          </div>
          <div class="maint-card__actions">
            <el-button size="small" type="primary" plain @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" plain @click="doDelete(row)">删除</el-button>
          </div>
        </div>
        <el-empty v-if="!loading && !records.length" description="暂无维保记录" :image-size="80" />
      </div>

      <div class="table-pagination">
        <el-pagination
          v-model:current-page="query.current"
          v-model:page-size="query.size"
          :total="total"
          layout="total, sizes, prev, pager, next"
          :page-sizes="[10, 20, 50]"
          @size-change="load"
          @current-change="load"
        />
      </div>
    </div>

    <el-dialog v-model="editVisible" :title="form.id ? '编辑维保记录' : '新增维保记录'" width="560px" :close-on-click-modal="false">
      <el-form ref="formRef" class="form-responsive" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="设备" prop="deviceId">
          <el-select v-model="form.deviceId" placeholder="选择设备" filterable style="width: 100%">
            <el-option
              v-for="d in devices"
              :key="d.id"
              :label="`${d.deviceName}（${d.deviceCode}）`"
              :value="d.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="维保类型" prop="maintenanceType">
          <el-select v-model="form.maintenanceType" style="width: 100%">
            <el-option v-for="t in typeOptions" :key="t.value" :label="t.label" :value="t.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="维保日期" prop="maintainDate">
          <el-date-picker v-model="form.maintainDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="选择日期" />
        </el-form-item>
        <el-form-item label="下次维保">
          <el-date-picker v-model="form.nextMaintainDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" placeholder="留空表示无需周期维保" />
        </el-form-item>
        <el-form-item label="维保人">
          <el-input v-model="form.maintainer" maxlength="64" placeholder="填写维保人员" />
        </el-form-item>
        <el-form-item label="费用">
          <el-input-number v-model="form.cost" :min="0" :precision="2" :step="100" style="width: 180px" />
          <span class="unit">元</span>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">已完成</el-radio>
            <el-radio :value="0">计划中</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="维保内容">
          <el-input v-model="form.result" type="textarea" :rows="3" maxlength="1024" show-word-limit placeholder="保养项目、更换配件、检测结果等" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="512" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="doSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import {
  maintenancePage, maintenanceAdd, maintenanceEdit, maintenanceDelete,
  maintenanceStats, maintenanceDeviceOptions, labList
} from '@/api'

const isMobile = ref(window.innerWidth <= 640)
function trackWidth() {
  isMobile.value = window.innerWidth <= 640
}

const typeOptions = [
  { value: 'ROUTINE', label: '例行保养' },
  { value: 'CALIBRATION', label: '校准' },
  { value: 'PREVENTIVE', label: '预防性维护' },
  { value: 'REPAIR', label: '故障维修' },
  { value: 'OTHER', label: '其他' }
]

const loading = ref(false)
const records = ref([])
const total = ref(0)
const stats = ref({})
const labs = ref([])
const devices = ref([])
const query = ref({ current: 1, size: 10, keyword: '', maintenanceType: null, labId: null, status: null, dueSoon: false })

const editVisible = ref(false)
const formRef = ref()
const saving = ref(false)
const form = ref({})
const rules = {
  deviceId: [{ required: true, message: '请选择设备', trigger: 'change' }],
  maintenanceType: [{ required: true, message: '请选择维保类型', trigger: 'change' }],
  maintainDate: [{ required: true, message: '请选择维保日期', trigger: 'change' }]
}

function dueText(row) {
  const days = row.daysLeft
  if (days == null) return ''
  if (days < 0) return `已逾期 ${-days} 天`
  if (days === 0) return '今天到期'
  return `${days} 天后到期`
}

async function load() {
  loading.value = true
  try {
    const data = await maintenancePage({ ...query.value })
    records.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadStats() {
  try {
    stats.value = await maintenanceStats()
  } catch {
    // 概览失败不影响列表
  }
}

async function loadOptions() {
  const [labData, deviceData] = await Promise.all([labList(), maintenanceDeviceOptions()])
  labs.value = labData || []
  devices.value = deviceData || []
}

function openEdit(row) {
  if (row) {
    form.value = { ...row }
  } else {
    form.value = {
      deviceId: null,
      maintenanceType: 'ROUTINE',
      maintainDate: new Date().toISOString().slice(0, 10),
      nextMaintainDate: null,
      maintainer: '',
      cost: null,
      result: '',
      status: 1,
      remark: ''
    }
  }
  editVisible.value = true
}

function doSave() {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (form.value.id) {
        await maintenanceEdit(form.value)
      } else {
        await maintenanceAdd(form.value)
      }
      ElMessage.success('保存成功')
      editVisible.value = false
      load()
      loadStats()
    } catch {
      // 错误提示由请求拦截器统一处理
    } finally {
      saving.value = false
    }
  })
}

function doDelete(row) {
  ElMessageBox.confirm(`确认删除「${row.deviceName}」的这条维保记录吗？`, '警告', { type: 'warning' })
    .then(async () => {
      await maintenanceDelete(row.id)
      ElMessage.success('已删除')
      load()
      loadStats()
    })
    .catch(() => {})
}

onMounted(() => {
  load()
  loadStats()
  loadOptions()
  window.addEventListener('resize', trackWidth)
})

onUnmounted(() => {
  window.removeEventListener('resize', trackWidth)
})
</script>

<style scoped lang="scss">
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.stat-card {
  padding: 14px 18px;
}

.sc-value {
  font-size: 24px;
  font-weight: 800;
  color: var(--ink-1);
  font-variant-numeric: tabular-nums;
  line-height: 1.15;

  &--warn { color: #e6a23c; }
  &--danger { color: #f56c6c; }
}

.sc-label {
  margin-top: 4px;
  font-size: 12px;
  color: var(--ink-3);
}

.cell-main {
  font-weight: 600;
  color: var(--ink-1);
  overflow-wrap: anywhere;
}

.cell-sub {
  font-size: 12px;
  color: var(--ink-3);
  overflow-wrap: anywhere;
}

.due-text {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-3);

  &.is-warn { color: #e6a23c; font-weight: 600; }
  &.is-danger { color: #f56c6c; font-weight: 600; }
}

.unit {
  margin-left: 6px;
  color: var(--ink-3);
}

/* ===== 窄屏卡片 ===== */
.maint-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 4px;
  min-height: 80px;
}

.maint-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px;
  border: 1px solid var(--hairline);
  border-radius: 12px;
  background: var(--card-bg-soft);
}

.maint-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.maint-card__name {
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-1);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.maint-card__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px 12px;
  font-size: 13px;
  color: var(--ink-2);
}

.maint-card__actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  padding-top: 2px;

  .el-button {
    width: 100%;
    margin-left: 0 !important;
  }
}

@media (max-width: 768px) {
  .stat-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
