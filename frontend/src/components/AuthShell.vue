<template>
  <main class="auth-page">
    <!-- 左侧：品牌语境 + 业务示意 -->
    <aside class="auth-context" aria-hidden="true">
      <div class="auth-brand">
        <span class="brand-mark">
          <el-icon :size="19"><Cpu /></el-icon>
        </span>
        <span class="brand-text">
          <strong>LabWise</strong>
          <small>智慧实验室预约</small>
        </span>
      </div>

      <div class="auth-context__body">
        <p class="auth-eyebrow">Lab Reservation Console</p>
        <h2>实验室预约<br />一处完成</h2>
        <p class="auth-tagline">查空闲 · 约时段 · 到场签到</p>

        <svg class="auth-diagram" viewBox="0 0 440 220" fill="none">
          <path d="M1 44H439M1 88H439M1 132H439M1 176H439M88 1V219M176 1V219M264 1V219M352 1V219" stroke="currentColor" stroke-opacity="0.35" />
          <rect x="1" y="1" width="438" height="218" rx="8" stroke="currentColor" stroke-opacity="0.5" />
          <rect x="95" y="51" width="162" height="30" rx="4" fill="#4a76d8" fill-opacity="0.9" />
          <rect x="183" y="95" width="74" height="30" rx="4" fill="#33527f" />
          <rect x="271" y="139" width="162" height="30" rx="4" fill="#4a76d8" fill-opacity="0.55" />
          <rect x="7" y="183" width="74" height="30" rx="4" fill="#33527f" />
          <path d="m282 155 5 5 9-10m-190-83 5 5 9-10" stroke="#fff" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
      </div>

      <ul class="auth-points">
        <li><el-icon><Calendar /></el-icon>实时空闲与开放时段</li>
        <li><el-icon><CircleCheck /></el-icon>签到核销闭环</li>
        <li><el-icon><Tools /></el-icon>设备报障跟踪</li>
      </ul>
    </aside>

    <!-- 右侧：表单区 -->
    <section class="auth-main">
      <div class="auth-card">
        <header class="auth-heading">
          <p class="auth-eyebrow">Account</p>
          <h1 class="auth-title">{{ title }}</h1>
          <p v-if="subtitle" class="auth-sub">{{ subtitle }}</p>
        </header>

        <slot />

        <footer v-if="$slots.footer" class="auth-footer">
          <slot name="footer" />
        </footer>
      </div>
    </section>
  </main>
</template>

<script setup>
// 登录 / 注册 / 找回密码共用外壳：
// 左侧深色品牌语境，右侧纯净表单，避免整页玻璃卡片带来的模板感
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' }
})
</script>

<style scoped lang="scss">
.auth-page {
  min-height: 100dvh;
  display: grid;
  grid-template-columns: minmax(340px, 44%) minmax(0, 1fr);
  background: var(--canvas);
}

.auth-context {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: clamp(28px, 7vh, 72px);
  padding: clamp(26px, 4vw, 54px);
  background: linear-gradient(160deg, #16233a 0%, #1c3050 58%, #16233a 100%);
  color: var(--nav-text);
  overflow: hidden;

  // 极淡的网格底纹：只提供质感，不形成"渐变背景"
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background-image:
      linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
      linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
    background-size: 44px 44px;
    mask-image: radial-gradient(120% 90% at 20% 0%, #000 0%, transparent 72%);
    pointer-events: none;
  }

  &::after {
    content: '';
    position: absolute;
    top: -20%;
    right: -18%;
    width: 520px;
    height: 520px;
    border-radius: 50%;
    background: radial-gradient(circle, rgba(92, 140, 255, 0.16), transparent 62%);
    pointer-events: none;
  }

  > * { position: relative; z-index: 1; }
}

.auth-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--accent-gradient);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 6px 16px rgba(43, 84, 196, 0.35);
}

.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;

  strong {
    color: #fff;
    font-size: 17px;
    font-weight: 700;
    letter-spacing: 0.2px;
  }

  small {
    color: var(--nav-muted);
    font-size: 10px;
    letter-spacing: 0.08em;
  }
}

.auth-context__body {
  width: min(100%, 460px);
}

.auth-eyebrow {
  margin: 0 0 10px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--nav-mark);
}

.auth-context h2 {
  margin: 0;
  font-size: clamp(30px, 3.2vw, 44px);
  line-height: 1.28;
  letter-spacing: -0.025em;
  font-weight: 700;
  color: #fff;
}

.auth-tagline {
  margin: 12px 0 0;
  font-size: 15px;
  color: var(--nav-muted);
  letter-spacing: 0.02em;
}

.auth-diagram {
  width: 100%;
  max-width: 440px;
  margin-top: 28px;
  color: rgba(255, 255, 255, 0.55);
}

.auth-points {
  list-style: none;
  margin: auto 0 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 10px 20px;

  li {
    display: flex;
    align-items: center;
    gap: 7px;
    font-size: 12.5px;
    color: var(--nav-muted);

    .el-icon { color: var(--nav-mark); font-size: 15px; }
  }
}

.auth-main {
  display: grid;
  place-items: center;
  padding: 40px clamp(24px, 6vw, 96px);
  background: var(--surface);
}

.auth-card {
  width: min(100%, 400px);
}

.auth-heading {
  margin-bottom: 24px;

  .auth-eyebrow {
    color: var(--primary);
    margin-bottom: 8px;
  }
}

.auth-title {
  margin: 0;
  font-size: 28px;
  line-height: 1.3;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--ink-1);
}

.auth-sub {
  margin: 8px 0 0;
  font-size: 13px;
  line-height: 1.55;
  color: var(--ink-3);
}

.auth-footer {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--hairline);
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-3);
}

:deep(.el-input__wrapper) {
  min-height: 42px;
  background: var(--surface-2);
}

:deep(.submit-btn) {
  width: 100%;
  min-height: 44px;
  margin-top: 4px;
  font-weight: 600;
  letter-spacing: 0.02em;
}

@media (max-width: 900px) {
  .auth-page {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: auto 1fr;
  }

  .auth-context {
    gap: 10px;
    padding: 22px max(20px, calc((100vw - 420px) / 2));

    &::after { display: none; }
  }

  .auth-brand .brand-mark {
    width: 30px;
    height: 30px;
    border-radius: 9px;
  }

  .auth-context__body {
    width: 100%;
  }

  .auth-context h2 {
    font-size: 23px;
    line-height: 1.3;
  }

  .auth-tagline {
    margin-top: 6px;
    font-size: 13px;
  }

  .auth-diagram,
  .auth-points { display: none; }

  .auth-main {
    place-items: start center;
    padding: 26px 20px 32px;
  }

  .auth-title { font-size: 24px; }
}
</style>
