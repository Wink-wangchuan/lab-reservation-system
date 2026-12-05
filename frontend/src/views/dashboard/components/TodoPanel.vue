<template>
  <div class="todo-panel glass-card">
    <div class="card-head">
      <div class="card-title">待办工作台</div>
      <span class="card-sub">需要处理的事项</span>
    </div>

    <div class="todo-list">
      <button
        v-for="t in todos"
        :key="t.key"
        type="button"
        class="todo-row"
        :class="{ idle: t.value === 0, clickable: !!t.route }"
        @click="t.route && router.push(t.route)"
      >
        <span class="todo-dot" :style="{ background: t.color }"></span>

        <span class="todo-info">
          <span class="todo-label">{{ t.label }}</span>
          <span class="todo-desc">{{ t.desc }}</span>
        </span>

        <span class="todo-count" :class="{ zero: t.value === 0 }">{{ t.value }}</span>
        <el-icon v-if="t.route" class="todo-arrow"><ArrowRight /></el-icon>
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const props = defineProps({
  pendingApproval: { type: Number, default: 0 },
  pendingRepair: { type: Number, default: 0 },
  faultDevice: { type: Number, default: 0 },
  todayReservation: { type: Number, default: 0 }
})

const router = useRouter()
const userStore = useUserStore()

// 驾驶舱对所有登录用户可见，但条目指向的页面有权限门槛：
// 按权限过滤，避免学生点进无权页面。
const todos = computed(() => {
  const canListReservation = userStore.hasPerm('reservation:list')
  const all = [
    {
      key: 'approval', label: '待审核预约', value: props.pendingApproval, color: '#c07a1f',
      desc: '需教师审批的预约申请', route: '/reservation/list',
      perms: ['reservation:list', 'reservation:approve']
    },
    {
      key: 'repair', label: '未完成报修', value: props.pendingRepair, color: '#b23b4a',
      desc: '待处理与维修中的工单', route: '/device/repair',
      perms: ['device:repair:list', 'device:repair:handle', 'device:repair:submit']
    },
    {
      key: 'fault', label: '故障设备', value: props.faultDevice, color: '#6b4fd8',
      desc: '处于故障锁定状态的设备', route: '/device/list',
      perms: ['system:device:list']
    },
    {
      key: 'today', label: '今日预约', value: props.todayReservation, color: '#335fd6',
      desc: canListReservation ? '今天的实验室预约场次' : '我今天要参加的实验室预约',
      route: canListReservation ? '/reservation/list' : '/checkin/mine'
    }
  ]
  return all.filter((t) => !t.perms || t.perms.some((p) => userStore.hasPerm(p)))
})
</script>

<style scoped lang="scss">
.todo-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 18px 20px;
}

.card-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--hairline);
}

.card-title {
  font-size: 14px;
  font-weight: 650;
  color: var(--ink-1);
}

.card-sub {
  font-size: 11.5px;
  color: var(--ink-3);
}

.todo-list {
  display: flex;
  flex-direction: column;
  margin-top: 2px;
}

.todo-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  padding: 12px 4px;
  border: 0;
  border-bottom: 1px solid var(--hairline);
  background: transparent;
  text-align: left;
  cursor: default;
  transition: background-color 0.16s ease;

  &:last-child { border-bottom: 0; }

  &.clickable {
    cursor: pointer;

    &:hover {
      background: var(--surface-2);
    }
  }

  &.idle { opacity: 0.62; }
}

.todo-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  flex: none;
}

.todo-info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.todo-label {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-1);
}

.todo-desc {
  font-size: 11.5px;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-count {
  flex: none;
  min-width: 28px;
  text-align: right;
  font-size: 19px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: var(--ink-1);
  letter-spacing: -0.02em;

  &.zero {
    color: var(--ink-3);
    font-weight: 500;
    opacity: 0.7;
  }
}

.todo-arrow {
  flex: none;
  color: var(--ink-3);
  font-size: 13px;
}

@media (max-width: 640px) {
  .todo-panel { padding: 16px 14px; }
  .todo-row { padding: 10px 2px; }
}
</style>
