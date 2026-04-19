<template>
  <div class="login-view">
    <section
      ref="brandSideRef"
      class="brand-side"
      @mousemove="handleBrandMouseMove"
      @mouseleave="resetBrandPointer"
    >
      <div class="brand-layer"></div>

      <div class="brand-copy">
        <span class="pill-badge">专业投研工作台</span>
        <h1>登录后，研究线索会被持续保留。</h1>
      </div>

      <div class="character-stage-wrap" :class="{ protecting: charactersEyesClosed }">
        <div class="ambient-orb orb-a"></div>
        <div class="ambient-orb orb-b"></div>
        <div class="ambient-orb orb-c"></div>
        <div class="ambient-orb orb-d"></div>

        <div class="character-stage" :style="stageParallaxStyle">
          <div class="stage-halo"></div>
          <div class="stage-floor"></div>

          <div class="stage-character stage-character--purple">
            <div class="stage-character__inner">
              <GeometricCharacter
                shape="purple-rect"
                :look-x="pointerX * 1.05"
                :look-y="pointerY * 0.94"
                :eyes-closed="charactersEyesClosed"
              />
            </div>
          </div>

          <div class="stage-character stage-character--black">
            <div class="stage-character__inner">
              <GeometricCharacter
                shape="black-rect"
                :look-x="pointerX * 0.92"
                :look-y="pointerY * 0.88"
                :eyes-closed="charactersEyesClosed"
              />
            </div>
          </div>

          <div class="stage-character stage-character--orange">
            <div class="stage-character__inner">
              <GeometricCharacter
                shape="orange-semi"
                :look-x="pointerX * 1.12"
                :look-y="pointerY * 1.06"
                :eyes-closed="charactersEyesClosed"
              />
            </div>
          </div>

          <div class="stage-character stage-character--yellow">
            <div class="stage-character__inner">
              <GeometricCharacter
                shape="yellow-round"
                :look-x="pointerX * 0.98"
                :look-y="pointerY * 1.02"
                :eyes-closed="charactersEyesClosed"
              />
            </div>
          </div>
        </div>
      </div>
    </section>

    <section class="auth-side">
      <div class="login-card">
        <div class="card-top">
          <span class="pill-badge">{{ activeTab === 'login' ? '账号登录' : '创建账号' }}</span>
          <h2>{{ activeTab === 'login' ? '欢迎回来' : '加入你的观察清单' }}</h2>
          <p>
            {{
              activeTab === 'login'
                ? '登录后查看收藏、历史记录与持续跟踪的股票。'
                : '注册后即可保存研究线索，建立属于你的财报观察池。'
            }}
          </p>
        </div>

        <div class="tab-container">
          <button
            class="tab-btn"
            :class="{ active: activeTab === 'login' }"
            type="button"
            @click="switchTab('login')"
          >
            登录
          </button>
          <button
            class="tab-btn"
            :class="{ active: activeTab === 'register' }"
            type="button"
            @click="switchTab('register')"
          >
            注册
          </button>
        </div>

        <p class="feedback-banner" :class="activeTab === 'register' ? 'warning' : ''">
          {{
            activeTab === 'login'
              ? '登录后即可同步你的收藏与历史记录，适合持续追踪熟悉的公司。'
              : '注册只需账号和密码，创建后会自动进入首页并建立个人研究空间。'
          }}
        </p>

        <form class="auth-form" @submit.prevent="handleSubmit" novalidate>
          <label class="field-block">
            <span class="field-label">账号</span>
            <div class="input-group">
              <span class="input-icon">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
                  <circle cx="12" cy="7" r="4" />
                </svg>
              </span>
              <input
                v-model="username"
                type="text"
                class="form-input"
                placeholder="请输入账号"
                autocomplete="username"
              />
            </div>
            <small class="field-hint">建议使用便于记忆的账号名，后续会作为你的研究空间标识。</small>
          </label>

          <label class="field-block">
            <span class="field-label">密码</span>
            <div class="input-group">
              <span class="input-icon">
                <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                  <rect x="3" y="11" width="18" height="11" rx="2" ry="2" />
                  <path d="M7 11V7a5 5 0 0 1 10 0v4" />
                </svg>
              </span>
              <input
                v-model="password"
                :type="showPassword ? 'text' : 'password'"
                class="form-input"
                placeholder="请输入密码"
                autocomplete="current-password"
                @focus="passwordFocused = true"
                @blur="passwordFocused = false"
              />
              <button
                type="button"
                class="toggle-password"
                aria-label="切换密码可见状态"
                @click="showPassword = !showPassword"
              >
                <span class="password-eyes" :class="{ visible: showPassword }" aria-hidden="true">
                  <span class="password-eye">
                    <span class="password-eye__pupil"></span>
                  </span>
                </span>
              </button>
            </div>
            <small class="field-hint">
              {{
                activeTab === 'login'
                  ? '输入你当前账号对应的密码。'
                  : '建议使用至少 6 位字符，混合字母和数字更稳妥。'
              }}
            </small>
          </label>

          <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

          <div class="form-meta">
            <label v-if="activeTab === 'login'" class="remember-me">
              <input v-model="rememberMe" type="checkbox" />
              <span>记住我 30 天</span>
            </label>
            <span class="meta-tip">
              {{ activeTab === 'login' ? '适合在自己的设备上使用' : '注册后将自动完成首次登录' }}
            </span>
          </div>

          <button type="submit" class="primary-btn submit-btn" :disabled="loading">
            {{ loading ? '处理中...' : activeTab === 'login' ? '登录并进入工作台' : '注册并开始使用' }}
          </button>
        </form>

        <div class="trust-strip">
          <span>支持收藏与历史记录</span>
          <span>界面统一适配桌面与移动端</span>
          <span>认证提示文案已统一修复</span>
        </div>

        <p class="switch-link">
          {{ activeTab === 'login' ? '还没有账号？' : '已有账号？' }}
          <a href="#" @click.prevent="switchTab(activeTab === 'login' ? 'register' : 'login')">
            {{ activeTab === 'login' ? '立即注册' : '立即登录' }}
          </a>
        </p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import { register } from '@/api/auth.js'
import GeometricCharacter from '@/components/GeometricCharacter.vue'
import { useUserStore } from '@/stores/user.js'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const username = ref('')
const password = ref('')
const showPassword = ref(false)
const passwordFocused = ref(false)
const rememberMe = ref(false)
const errorMessage = ref('')
const loading = ref(false)
const brandSideRef = ref(null)
const pointerX = ref(0)
const pointerY = ref(0)
const pointerInside = ref(false)
let idleAnimationFrame = 0

const charactersEyesClosed = computed(() => passwordFocused.value || showPassword.value)

const stageParallaxStyle = computed(() => ({
  transform: `translate3d(${(pointerX.value * 10).toFixed(2)}px, ${(pointerY.value * 5).toFixed(2)}px, 0)`
}))

function switchTab(tab) {
  activeTab.value = tab
  errorMessage.value = ''
}

function handleBrandMouseMove(event) {
  const element = brandSideRef.value
  if (!element) {
    return
  }

  pointerInside.value = true

  const rect = element.getBoundingClientRect()
  const x = ((event.clientX - rect.left) / rect.width - 0.5) * 2
  const y = ((event.clientY - rect.top) / rect.height - 0.5) * 2

  pointerX.value = Math.max(-1, Math.min(1, x))
  pointerY.value = Math.max(-1, Math.min(1, y))
}

function resetBrandPointer() {
  pointerInside.value = false
}

function getSubmitErrorMessage(error) {
  const responseMessage = error?.response?.data?.message
  const message = responseMessage || error?.message || ''

  if (!error?.response && /Network Error|Failed to fetch|ERR_CONNECTION_REFUSED|ECONNREFUSED|timeout/i.test(message)) {
    return import.meta.env.DEV
      ? '当前连接不到本地后端，开发模式会自动使用本地演示登录；请刷新后重试。'
      : '无法连接后端服务，请确认服务已启动后重试。'
  }

  return message || AUTH_COPY.submitFailed
}

async function handleSubmit() {
  if (!username.value.trim() || !password.value.trim()) {
    errorMessage.value = AUTH_COPY.missingCredentials
    return
  }

  errorMessage.value = ''
  loading.value = true

  try {
    if (activeTab.value === 'login') {
      await userStore.login(username.value, password.value)
    } else {
      await register(username.value, password.value)
      await userStore.login(username.value, password.value)
    }

    router.push('/')
  } catch (error) {
    errorMessage.value = getSubmitErrorMessage(error)
  } finally {
    loading.value = false
  }
}

function animateIdlePointer(time) {
  if (!pointerInside.value) {
    pointerX.value = Math.sin(time / 900) * 0.28
    pointerY.value = Math.cos(time / 1300) * 0.16
  }

  idleAnimationFrame = requestAnimationFrame(animateIdlePointer)
}

onMounted(() => {
  idleAnimationFrame = requestAnimationFrame(animateIdlePointer)
})

onBeforeUnmount(() => {
  cancelAnimationFrame(idleAnimationFrame)
})
</script>

<style scoped>
.login-view {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.14fr) minmax(420px, 0.86fr);
}

.brand-side,
.auth-side {
  position: relative;
}

.brand-side {
  display: grid;
  grid-template-rows: auto 1fr;
  gap: 10px;
  padding: 54px 48px 40px;
  overflow: hidden;
  background:
    radial-gradient(circle at top left, rgba(124, 58, 237, 0.15), transparent 28%),
    radial-gradient(circle at bottom right, rgba(36, 87, 245, 0.18), transparent 34%),
    linear-gradient(180deg, #f6f8fe 0%, #edf2fb 100%);
}

.brand-layer {
  position: absolute;
  inset: 24px;
  outline: 1px solid rgba(0, 94, 161, 0.08);
  border-radius: 32px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.38), rgba(255, 255, 255, 0.08));
}

.brand-copy,
.character-stage-wrap {
  position: relative;
  z-index: 1;
}

.brand-copy {
  max-width: 660px;
}

.brand-copy h1 {
  margin-top: 18px;
  max-width: 620px;
  font-size: clamp(2.35rem, 4vw, 4.45rem);
  line-height: 1.02;
  letter-spacing: -0.07em;
}

.character-stage-wrap {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 540px;
}

.character-stage {
  position: relative;
  z-index: 1;
  width: min(100%, 540px);
  height: 390px;
  margin: -34px auto 0;
  transition: transform 0.18s ease-out;
  animation: stage-breathe 6.5s ease-in-out infinite;
}

.stage-halo {
  position: absolute;
  left: 42%;
  bottom: 44px;
  width: min(86%, 420px);
  height: 160px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.76) 0%, rgba(255, 255, 255, 0.18) 58%, transparent 100%);
  transform: translateX(-50%);
  filter: blur(16px);
}

.stage-floor {
  position: absolute;
  inset: auto 8% 24px;
  height: 30px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.12);
  filter: blur(14px);
}

.stage-character {
  position: absolute;
  transform-origin: center bottom;
}

.stage-character__inner {
  transform-origin: center bottom;
  transition: transform 0.22s ease;
  will-change: transform;
}

.stage-character--purple {
  left: 112px;
  bottom: 82px;
  z-index: 1;
  animation: character-bob-a 4.8s ease-in-out infinite;
}

.stage-character--purple .stage-character__inner {
  transform: scale(1.52);
}

.stage-character--black {
  left: 210px;
  bottom: 54px;
  z-index: 3;
  animation: character-bob-b 4.3s ease-in-out infinite;
}

.stage-character--black .stage-character__inner {
  transform: scale(1.46);
}

.stage-character--orange {
  left: 34px;
  bottom: 46px;
  z-index: 4;
  animation: character-bob-c 3.3s ease-in-out infinite;
}

.stage-character--orange .stage-character__inner {
  transform: scale(1.56);
}

.stage-character--yellow {
  left: 312px;
  bottom: 42px;
  z-index: 2;
  animation: character-bob-d 4.5s ease-in-out infinite;
}

.stage-character--yellow .stage-character__inner {
  transform: scale(1.5);
}

.protecting .stage-character--purple .stage-character__inner,
.protecting .stage-character--yellow .stage-character__inner {
  transform: scale(1.52) translateY(-3px) rotate(-2deg);
}

.protecting .stage-character--black .stage-character__inner,
.protecting .stage-character--orange .stage-character__inner {
  transform: scale(1.48) translateY(-4px) rotate(2deg);
}

.ambient-orb {
  position: absolute;
  border-radius: 999px;
  filter: blur(28px);
  opacity: 0.58;
  animation: drift 9s ease-in-out infinite;
}

.orb-a {
  top: 5%;
  left: 4%;
  width: 220px;
  height: 220px;
  background: rgba(124, 58, 237, 0.16);
}

.orb-b {
  right: 6%;
  top: 16%;
  width: 250px;
  height: 250px;
  background: rgba(36, 87, 245, 0.14);
  animation-delay: 1.2s;
}

.orb-c {
  left: 18%;
  bottom: 12%;
  width: 180px;
  height: 180px;
  background: rgba(250, 204, 21, 0.15);
  animation-delay: 2.1s;
}

.orb-d {
  right: 20%;
  bottom: 14%;
  width: 140px;
  height: 140px;
  background: rgba(249, 115, 22, 0.15);
  animation-delay: 0.8s;
}

.auth-side {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
}

.login-card {
  width: min(100%, 480px);
  padding: 32px;
  border-radius: 30px;
  outline: 1px solid rgba(220, 227, 235, 0.15);
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 30px 80px rgba(15, 23, 42, 0.14);
}

.card-top h2 {
  margin: 16px 0 10px;
  font-size: 2rem;
  letter-spacing: -0.04em;
}

.card-top p {
  color: var(--color-text-secondary);
}

.tab-container {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin: 28px 0 24px;
  padding: 6px;
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 8px;
  background: rgba(15, 23, 42, 0.04);
}

.tab-btn {
  min-height: 46px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--color-text-secondary);
  font-weight: 700;
  cursor: pointer;
  transition:
    background-color 0.18s ease,
    color 0.18s ease,
    box-shadow 0.18s ease;
}

.tab-btn.active {
  background: #fff;
  color: var(--color-text-primary);
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.08);
}

.tab-btn:focus-visible {
  outline: 3px solid rgba(0, 94, 161, 0.18);
  outline-offset: 2px;
}

.feedback-banner {
  margin-bottom: 18px;
  padding: 14px 16px;
  border-radius: 18px;
  background: rgba(36, 87, 245, 0.08);
  color: #4e69b8;
  font-weight: 600;
  line-height: 1.6;
}

.feedback-banner.warning {
  background: rgba(245, 158, 11, 0.12);
  color: #9a6700;
}

.auth-form {
  display: grid;
  gap: 16px;
}

.field-block {
  display: grid;
  gap: 8px;
}

.field-label {
  font-size: 0.9rem;
  font-weight: 700;
  color: var(--color-text-secondary);
}

.field-hint {
  color: var(--color-text-tertiary);
  font-size: 0.82rem;
}

.input-group {
  position: relative;
}

.input-icon,
.toggle-password {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  color: #94a3b8;
}

.input-icon {
  left: 14px;
}

.toggle-password {
  right: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: none;
  background: transparent;
  cursor: pointer;
  transition: transform 0.2s ease;
}

.toggle-password:hover {
  transform: translateY(-50%) scale(1.04);
}

.password-eyes {
  display: inline-flex;
  align-items: center;
  color: #111827;
}

.password-eye {
  position: relative;
  width: 18px;
  height: 12px;
  border: 2px solid currentColor;
  border-bottom: none;
  border-radius: 999px 999px 0 0;
  background: transparent;
  transition:
    transform 0.22s ease,
    border-color 0.2s ease,
    background 0.2s ease;
}

.password-eye__pupil {
  position: absolute;
  left: 50%;
  top: 72%;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: currentColor;
  transform: translate(-50%, -50%);
  transition:
    opacity 0.18s ease,
    transform 0.18s ease;
}

.password-eyes.visible .password-eye {
  width: 18px;
  height: 8px;
  border-width: 0;
  border-radius: 999px;
  background: transparent;
  transform: translateY(1px);
}

.password-eyes.visible .password-eye::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  top: 2px;
  height: 2px;
  border-radius: 999px;
  background: currentColor;
}

.password-eyes.visible .password-eye__pupil {
  opacity: 0;
  transform: translate(-50%, -120%);
}

.form-input {
  width: 100%;
  min-height: 52px;
  padding: 0 48px;
  outline: 1px solid rgba(192, 199, 211, 0.3);
  border: none;
  border-radius: 16px;
  background: rgba(248, 250, 252, 0.82);
  transition:
    outline-color 0.2s ease,
    box-shadow 0.2s ease;
}

.form-input:focus {
  outline-color: rgba(0, 94, 161, 0.55);
  box-shadow: var(--shadow-focus);
}

.form-input::-ms-reveal,
.form-input::-ms-clear {
  display: none;
}

.error-message {
  padding: 12px 14px;
  border-radius: 14px;
  background: rgba(217, 48, 54, 0.08);
  color: var(--color-up);
  font-size: 0.92rem;
}

.form-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.remember-me {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--color-text-secondary);
}

.meta-tip {
  color: var(--color-text-tertiary);
  font-size: 0.82rem;
}

.remember-me input {
  width: 16px;
  height: 16px;
  accent-color: var(--color-primary);
}

.primary-btn {
  min-height: 52px;
  border: 0;
  border-radius: 8px;
  background: linear-gradient(135deg, var(--color-primary) 0%, #1d74d8 100%);
  color: #fff;
  font-size: 0.98rem;
  font-weight: 800;
  letter-spacing: 0;
  cursor: pointer;
  box-shadow: 0 16px 30px rgba(0, 94, 161, 0.2);
  transition:
    transform 0.18s ease,
    box-shadow 0.18s ease,
    background-color 0.18s ease,
    opacity 0.18s ease;
}

.primary-btn:hover:not(:disabled) {
  transform: translateY(-1px);
  box-shadow: 0 20px 36px rgba(0, 94, 161, 0.26);
}

.primary-btn:active:not(:disabled) {
  transform: translateY(0);
  box-shadow: 0 12px 22px rgba(0, 94, 161, 0.2);
}

.primary-btn:focus-visible {
  outline: 3px solid rgba(0, 94, 161, 0.2);
  outline-offset: 3px;
}

.submit-btn {
  width: 100%;
  margin-top: 4px;
}

.submit-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.trust-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 14px;
  margin-top: 18px;
  color: var(--color-text-tertiary);
  font-size: 0.82rem;
}

.trust-strip span {
  position: relative;
  padding-left: 14px;
}

.trust-strip span::before {
  content: '';
  position: absolute;
  top: 9px;
  left: 0;
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: rgba(36, 87, 245, 0.42);
}

.switch-link {
  margin-top: 20px;
  text-align: center;
  color: var(--color-text-secondary);
}

.switch-link a {
  color: var(--color-primary);
  font-weight: 700;
}

@keyframes drift {
  0%,
  100% {
    transform: translate3d(0, 0, 0) scale(1);
  }

  50% {
    transform: translate3d(10px, -16px, 0) scale(1.05);
  }
}

@keyframes stage-breathe {
  0%,
  100% {
    transform: scale(1);
  }

  50% {
    transform: scale(1.01);
  }
}

@keyframes character-bob-a {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(-1deg);
  }

  50% {
    transform: translate3d(-6px, -16px, 0) rotate(1.5deg);
  }
}

@keyframes character-bob-b {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(1deg);
  }

  50% {
    transform: translate3d(4px, -12px, 0) rotate(-1.2deg);
  }
}

@keyframes character-bob-c {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(0deg);
  }

  50% {
    transform: translate3d(2px, -18px, 0) rotate(1.2deg);
  }
}

@keyframes character-bob-d {
  0%,
  100% {
    transform: translate3d(0, 0, 0) rotate(-0.8deg);
  }

  50% {
    transform: translate3d(6px, -14px, 0) rotate(1.4deg);
  }
}

@media (max-width: 1180px) {
  .brand-copy h1 {
    font-size: clamp(2.3rem, 4.7vw, 4.1rem);
  }

  .character-stage {
    width: min(100%, 500px);
    margin-left: auto;
    margin-right: auto;
  }
}

@media (max-width: 1024px) {
  .login-view {
    grid-template-columns: 1fr;
  }

  .brand-side {
    min-height: 660px;
  }
}

@media (max-width: 768px) {
  .brand-side,
  .auth-side {
    padding: 20px 16px;
  }

  .login-card {
    padding: 24px 20px;
  }

  .brand-copy h1 {
    font-size: clamp(2rem, 8vw, 3rem);
  }

  .character-stage-wrap {
    min-height: 390px;
  }

  .character-stage {
    width: 100%;
    height: 280px;
    margin-left: 0;
    margin-top: 0;
  }

  .stage-halo {
    left: 44%;
    bottom: 30px;
    width: 84%;
    height: 126px;
  }

  .stage-character--purple {
    left: 56px;
    bottom: 52px;
  }

  .stage-character--purple .stage-character__inner {
    transform: scale(1.08);
  }

  .stage-character--black {
    left: 122px;
    bottom: 38px;
  }

  .stage-character--black .stage-character__inner {
    transform: scale(1.03);
  }

  .stage-character--orange {
    left: 10px;
    bottom: 34px;
  }

  .stage-character--orange .stage-character__inner {
    transform: scale(1.1);
  }

  .stage-character--yellow {
    left: 182px;
    bottom: 32px;
  }

  .stage-character--yellow .stage-character__inner {
    transform: scale(1.06);
  }

  .protecting .stage-character--purple .stage-character__inner,
  .protecting .stage-character--yellow .stage-character__inner {
    transform: scale(1.09) translateY(-2px);
  }

  .protecting .stage-character--black .stage-character__inner,
  .protecting .stage-character--orange .stage-character__inner {
    transform: scale(1.04) translateY(-3px);
  }

  .form-meta {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
