<template>
  <div class="page-container">
    <div class="glass-card">
      <div class="toolbar">
        <div class="page-title">
          <el-icon><Connection /></el-icon>
          在线用户
          <el-tag effect="plain" round style="margin-left: 8px">{{ records.length }} 人在线</el-tag>
        </div>
        <div class="toolbar-right">
          <el-input v-model="keyword" placeholder="账号/姓名" clearable style="width: 160px" @keyup.enter="load" @clear="load" />
          <el-button type="primary" @click="load"><el-icon><Search /></el-icon> 查询</el-button>
          <el-button :loading="loading" @click="load"><el-icon><Refresh /></el-icon> 刷新</el-button>
        </div>
      </div>

      <el-table v-if="!isMobile" v-loading="loading" :data="records" stripe border>
        <el-table-column label="用户" min-width="180">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="30" :src="resolveAssetUrl(row.avatar)">{{ (row.realName || '用').slice(-1) }}</el-avatar>
              <div>
                <div class="user-name">
                  {{ row.realName || '-' }}
                  <el-tag v-if="row.self" size="small" type="success" effect="plain">本人</el-tag>
                </div>
                <div class="user-account">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="IP" prop="ip" width="150">
          <template #default="{ row }">{{ row.ip || '-' }}</template>
        </el-table-column>
        <el-table-column label="登录时间" prop="loginTime" width="170" />
        <el-table-column label="最近活跃" prop="lastSeen" width="170" />
        <el-table-column label="客户端" min-width="220">
          <template #default="{ row }">
            <span class="ua-text">{{ row.userAgent || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <el-button v-if="!row.self" link type="danger" @click="doKick(row)">强制下线</el-button>
            <span v-else class="cell-sub">当前账号</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="online-cards">
        <div v-for="row in records" :key="row.userId" class="online-card">
          <div class="online-card__head">
            <div class="user-cell">
              <el-avatar :size="30" :src="resolveAssetUrl(row.avatar)">{{ (row.realName || '用').slice(-1) }}</el-avatar>
              <div>
                <div class="user-name">
                  {{ row.realName || '-' }}
                  <el-tag v-if="row.self" size="small" type="success" effect="plain">本人</el-tag>
                </div>
                <div class="user-account">@{{ row.username }}</div>
              </div>
            </div>
          </div>
          <div class="online-card__sub">
            <span>{{ row.ip || '-' }}</span>
            <span>活跃 {{ row.lastSeen }}</span>
          </div>
          <div class="online-card__sub">
            <span>登录 {{ row.loginTime }}</span>
          </div>
          <el-button v-if="!row.self" size="small" type="danger" plain @click="doKick(row)">强制下线</el-button>
        </div>
        <el-empty v-if="!loading && !records.length" description="当前无在线用户" :image-size="80" />
      </div>

      <div class="table-tip">在线状态由客户端心跳维持，关闭页面约 10 分钟后自动离线；列表每 30 秒自动刷新。</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { onlineUserList, onlineUserKick } from '@/api'
import { resolveAssetUrl } from '@/utils/request'

const isMobile = ref(window.innerWidth <= 640)
function trackWidth() {
  isMobile.value = window.innerWidth <= 640
}

const loading = ref(false)
const records = ref([])
const keyword = ref('')
let timer = null

async function load() {
  loading.value = true
  try {
    records.value = (await onlineUserList({ keyword: keyword.value })) || []
  } finally {
    loading.value = false
  }
}

function doKick(row) {
  ElMessageBox.confirm(
    `确定将「${row.realName || row.username}」强制下线吗？该用户当前令牌会立即失效。`,
    '强制下线',
    { type: 'warning', confirmButtonText: '下线', cancelButtonText: '取消' }
  ).then(async () => {
    await onlineUserKick(row.userId)
    ElMessage.success('已强制下线')
    load()
  }).catch(() => {})
}

onMounted(() => {
  load()
  // 在线状态变化频繁，30 秒自动刷新一次；手动刷新按钮同样可用
  timer = setInterval(load, 30000)
  window.addEventListener('resize', trackWidth)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', trackWidth)
})
</script>

<style scoped lang="scss">
.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.user-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-1);
}

.user-account {
  font-size: 11.5px;
  color: var(--ink-3);
}

.cell-sub {
  font-size: 12px;
  color: var(--ink-3);
}

.ua-text {
  display: block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12px;
  color: var(--ink-2);
}

.table-tip {
  margin-top: 10px;
  font-size: 12px;
  color: var(--ink-3);
}

.online-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 80px;
  margin-top: 4px;
}

.online-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px;
  border: 1px solid var(--hairline);
  border-radius: 12px;
  background: var(--card-bg-soft);
}

.online-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.online-card__sub {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 11.5px;
  color: var(--ink-3);
}
</style>
