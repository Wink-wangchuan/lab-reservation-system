<template>
  <div class="page-container">
    <div class="glass-card">
      <div class="toolbar">
        <div class="page-title">
          <el-icon><Key /></el-icon>
          登录日志
        </div>
        <div class="toolbar-right">
          <el-input v-model="query.username" placeholder="登录账号" clearable style="width: 150px" @keyup.enter="load" @clear="load" />
          <el-select v-model="query.status" placeholder="结果" clearable style="width: 110px" @change="load">
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="0" />
          </el-select>
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
            @change="load"
          />
          <el-button type="primary" @click="load"><el-icon><Search /></el-icon> 查询</el-button>
        </div>
      </div>

      <el-table v-if="!isMobile" v-loading="loading" :data="records" stripe border>
        <el-table-column label="账号" prop="username" width="140" />
        <el-table-column label="姓名" prop="realName" width="120">
          <template #default="{ row }">{{ row.realName || '-' }}</template>
        </el-table-column>
        <el-table-column label="IP" prop="ip" width="140" />
        <el-table-column label="结果" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '成功' : '失败' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="说明" prop="message" min-width="200" />
        <el-table-column label="登录时间" width="170">
          <template #default="{ row }">{{ fmtTime(row.loginTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="log-cards">
        <div v-for="row in records" :key="row.id" class="log-card">
          <div class="log-card__head">
            <span class="log-card__title">{{ row.realName || row.username }}</span>
            <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '成功' : '失败' }}
            </el-tag>
          </div>
          <div class="log-card__sub">
            <span>@{{ row.username }}</span>
            <span>{{ row.ip || '-' }}</span>
            <span>{{ row.loginTime ? fmtTime(row.loginTime) : '-' }}</span>
          </div>
          <div class="log-card__msg">{{ row.message || '-' }}</div>
        </div>
        <el-empty v-if="!loading && !records.length" description="暂无登录日志" :image-size="80" />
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

    <el-dialog v-model="detailVisible" title="登录详情" width="520px">
      <div v-if="detailRow" class="log-detail">
        <div class="log-detail__line"><span class="log-detail__label">账号</span>{{ detailRow.username || '-' }}</div>
        <div class="log-detail__line"><span class="log-detail__label">姓名</span>{{ detailRow.realName || '-' }}</div>
        <div class="log-detail__line">
          <span class="log-detail__label">结果</span>
          <el-tag size="small" :type="detailRow.status === 1 ? 'success' : 'danger'">
            {{ detailRow.status === 1 ? '成功' : '失败' }}
          </el-tag>
        </div>
        <div class="log-detail__line"><span class="log-detail__label">说明</span>{{ detailRow.message || '-' }}</div>
        <div class="log-detail__line"><span class="log-detail__label">IP</span>{{ detailRow.ip || '-' }}</div>
        <div class="log-detail__line"><span class="log-detail__label">时间</span>{{ fmtTime(detailRow.loginTime) }}</div>
        <div v-if="detailRow.userAgent" class="log-detail__block">
          <div class="log-detail__label">User-Agent</div>
          <pre class="log-detail__pre">{{ detailRow.userAgent }}</pre>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { loginLogPage } from '@/api'

const isMobile = ref(window.innerWidth <= 640)
function trackWidth() {
  isMobile.value = window.innerWidth <= 640
}

const loading = ref(false)
const records = ref([])
const total = ref(0)
const dateRange = ref(null)
const query = ref({ current: 1, size: 10, username: '', status: null })

const detailVisible = ref(false)
const detailRow = ref(null)

/** 后端 LocalDateTime 默认 ISO 输出（带 T），展示时替换为空格 */
function fmtTime(value) {
  return value ? String(value).replace('T', ' ') : '-'
}

function openDetail(row) {
  detailRow.value = row
  detailVisible.value = true
}

async function load() {
  loading.value = true
  try {
    const params = { ...query.value }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const data = await loginLogPage(params)
    records.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  window.addEventListener('resize', trackWidth)
})

onUnmounted(() => {
  window.removeEventListener('resize', trackWidth)
})
</script>

<style scoped lang="scss">
.log-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 80px;
  margin-top: 4px;
}

.log-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 12px;
  border: 1px solid var(--hairline);
  border-radius: 12px;
  background: var(--card-bg-soft);
}

.log-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.log-card__title {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-1);
  overflow-wrap: anywhere;
}

.log-card__sub {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 4px 10px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.log-card__msg {
  font-size: 12.5px;
  color: var(--ink-2);
  overflow-wrap: anywhere;
}

.log-detail {
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-1);
}

.log-detail__line {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  overflow-wrap: anywhere;
}

.log-detail__label {
  flex-shrink: 0;
  min-width: 72px;
  color: var(--ink-3);
}

.log-detail__block {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.log-detail__pre {
  margin: 0;
  padding: 8px 10px;
  max-height: 160px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.6;
  color: var(--ink-2);
  background: var(--card-bg-soft);
  border: 1px solid var(--hairline);
  border-radius: 8px;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
</style>
