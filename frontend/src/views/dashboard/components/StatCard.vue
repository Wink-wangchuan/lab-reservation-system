<template>
  <div class="stat-card glass-card glass-hover">
    <div class="stat-head">
      <span class="stat-icon" :class="`tone-${tone}`">
        <el-icon :size="18"><component :is="icon" /></el-icon>
      </span>
      <span class="stat-label">{{ label }}</span>
    </div>
    <div class="stat-value">
      <span ref="numRef" class="num">0</span>
      <span v-if="suffix" class="suffix">{{ suffix }}</span>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'

const props = defineProps({
  label: String,
  icon: String,
  value: { type: Number, default: 0 },
  suffix: { type: String, default: '' },
  /** 图标色调：blue / teal / amber / violet / rose / slate */
  tone: { type: String, default: 'blue' }
})

const numRef = ref(null)

// 数字滚动动画：保留轻量反馈，尊重系统减少动态效果设置
function animateTo(target) {
  const el = numRef.value
  if (!el) return
  const duration = 800
  const start = performance.now()
  const from = 0
  const reduceMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches
  if (reduceMotion) {
    el.textContent = target
    return
  }
  function step(now) {
    const p = Math.min((now - start) / duration, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    el.textContent = Math.round(from + (target - from) * eased)
    if (p < 1) requestAnimationFrame(step)
  }
  el.textContent = 0
  requestAnimationFrame(step)
}

onMounted(() => animateTo(props.value))
watch(() => props.value, (v) => animateTo(v))
</script>

<style scoped lang="scss">
.stat-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px 18px;
  min-width: 0;
}

.stat-head {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.stat-icon {
  width: 32px;
  height: 32px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.stat-label {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--ink-3);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 3px;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.05;
  color: var(--ink-1);
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.02em;

  .suffix {
    font-size: 13px;
    font-weight: 600;
    color: var(--ink-3);
    letter-spacing: 0;
  }
}

// 色调：低饱和底色 + 同色系图标
.tone-blue { background: var(--primary-soft); color: var(--primary); }
.tone-teal { background: var(--success-bg); color: var(--success); }
.tone-amber { background: var(--warning-bg); color: var(--warning); }
.tone-violet { background: rgba(107, 79, 216, 0.1); color: #6b4fd8; }
.tone-rose { background: var(--danger-bg); color: var(--danger); }
.tone-slate { background: var(--info-bg); color: var(--info); }

@media (max-width: 640px) {
  .stat-card {
    padding: 14px 15px;
    gap: 10px;
  }

  .stat-value { font-size: 23px; }
}
</style>
