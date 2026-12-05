<template>
  <section class="welcome panel">
    <div class="welcome-main">
      <p class="welcome-eyebrow">{{ greetingText }} · {{ today }}</p>
      <h1 class="welcome-title">
        {{ timePartText }}，<span class="welcome-name">{{ realName }}</span>
      </h1>
      <p class="welcome-sub">
        <span>{{ roleText }}</span>
        <span class="sep">·</span>
        <span>{{ permissionCount }} 项权限</span>
      </p>
    </div>

    <div class="welcome-actions">
      <button
        v-for="a in actions"
        :key="a.label"
        type="button"
        class="action-item"
        @click="a.click"
      >
        <span class="action-icon" :class="`tone-${a.tone}`">
          <el-icon :size="17"><component :is="a.icon" /></el-icon>
        </span>
        <span class="action-text">{{ a.label }}</span>
      </button>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()

const realName = computed(() => userStore.userInfo?.realName || '同学')
const roleText = computed(() => {
  const map = {
    SUPER_ADMIN: '超级管理员', ADMIN: '超级管理员',
    LAB_ADMIN: '实验室管理员', LABADMIN: '实验室管理员',
    TEACHER: '教师', STUDENT: '学生'
  }
  const r = userStore.roles?.[0]
  return (r && map[r]) || r || '管理员'
})
const permissionCount = computed(() => userStore.permissions.length)

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric', month: 'long', day: 'numeric', weekday: 'long'
})

function greeting() {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
}
const greetingText = greeting()

function timePart() {
  const h = new Date().getHours()
  if (h < 6) return '注意休息'
  if (h < 12) return '一日之计在于晨'
  return '欢迎回来'
}
const timePartText = timePart()

const actions = [
  { label: '发起预约', icon: 'Calendar', tone: 'blue', click: () => router.push('/reservation/apply') },
  { label: '实时看板', icon: 'Odometer', tone: 'teal', click: () => router.push('/board') },
  { label: '我的签到', icon: 'Stamp', tone: 'amber', click: () => router.push('/checkin/mine') },
  { label: '消息中心', icon: 'Bell', tone: 'violet', click: () => router.push('/notice') }
]
</script>

<style scoped lang="scss">
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 18px 28px;
  padding: 22px 26px;
  // 极轻的顶部提亮，让面板有体积感但不反光
  background: linear-gradient(180deg, var(--surface) 0%, var(--surface-2) 140%);
}

.welcome-eyebrow {
  margin: 0 0 6px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--ink-3);
}

.welcome-title {
  margin: 0;
  font-size: 24px;
  line-height: 1.3;
  font-weight: 700;
  letter-spacing: -0.015em;
  color: var(--ink-1);
}

.welcome-name {
  color: var(--primary);
}

.welcome-sub {
  margin: 6px 0 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: 12.5px;
  color: var(--ink-3);

  .sep { opacity: 0.6; }
}

.welcome-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 13px 9px 9px;
  border-radius: 10px;
  border: 1px solid var(--hairline);
  background: var(--surface);
  cursor: pointer;
  transition: border-color 0.16s ease, background-color 0.16s ease, transform 0.16s ease;

  &:hover {
    border-color: rgba(51, 95, 214, 0.28);
    background: var(--surface-2);
    transform: translateY(-1px);
  }
}

.action-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.action-text {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-2);
  white-space: nowrap;
}

// 图标底色：只表达功能分组，不使用渐变
.tone-blue { background: var(--primary-soft); color: var(--primary); }
.tone-teal { background: var(--success-bg); color: var(--success); }
.tone-amber { background: var(--warning-bg); color: var(--warning); }
.tone-violet { background: rgba(107, 79, 216, 0.1); color: #6b4fd8; }

@media (max-width: 1100px) {
  .welcome {
    flex-direction: column;
    align-items: stretch;
  }

  .welcome-actions {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
  }

  .action-item { justify-content: center; }
}

@media (max-width: 640px) {
  .welcome { padding: 18px 16px; }

  .welcome-title { font-size: 20px; }

  .welcome-actions { grid-template-columns: repeat(2, 1fr); }

  .action-item { padding: 8px 10px; }
}
</style>
