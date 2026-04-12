<template>
  <div class="login-view">
    <div class="login-left">
      <div class="characters-container">
        <GeometricCharacter shape="purple-rect" />
        <GeometricCharacter shape="black-rect" />
        <GeometricCharacter shape="orange-semi" />
        <GeometricCharacter shape="yellow-round" />
      </div>
    </div>

    <div class="login-right">
      <div class="login-card">
        <h1 class="login-title">欢迎回来</h1>
        <p class="login-subtitle">登录后查看你的财报分析、收藏与历史记录</p>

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

        <form @submit.prevent="handleSubmit" novalidate>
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
            />
            <button
              type="button"
              class="toggle-password"
              aria-label="切换密码可见状态"
              @click="showPassword = !showPassword"
            >
              <svg v-if="showPassword" viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z" />
                <circle cx="12" cy="12" r="3" />
              </svg>
              <svg v-else viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94" />
                <path d="M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19" />
                <path d="M14.12 14.12a3 3 0 1 1-4.24-4.24" />
                <line x1="1" y1="1" x2="23" y2="23" />
              </svg>
            </button>
          </div>

          <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

          <label v-if="activeTab === 'login'" class="remember-me">
            <input v-model="rememberMe" type="checkbox" />
            <span>记住我 30 天</span>
          </label>

          <button type="submit" class="submit-btn" :disabled="loading">
            {{ loading ? '处理中...' : activeTab === 'login' ? '登录' : '注册' }}
          </button>
        </form>

        <p v-if="activeTab === 'login'" class="switch-link">
          还没有账号？
          <a href="#" @click.prevent="switchTab('register')">立即注册</a>
        </p>
        <p v-else class="switch-link">
          已有账号？
          <a href="#" @click.prevent="switchTab('login')">立即登录</a>
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user.js'
import { register } from '@/api/auth.js'
import GeometricCharacter from '@/components/GeometricCharacter.vue'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const username = ref('')
const password = ref('')
const showPassword = ref(false)
const rememberMe = ref(false)
const errorMessage = ref('')
const loading = ref(false)

function switchTab(tab) {
  activeTab.value = tab
  errorMessage.value = ''
}

async function handleSubmit() {
  if (!username.value.trim() || !password.value.trim()) {
    errorMessage.value = '请输入账号和密码'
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
    errorMessage.value = error?.response?.data?.message || error?.message || '操作失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-view {
  display: flex;
  min-height: 100vh;
  width: 100%;
}

.login-left {
  flex: 0 0 55%;
  background: linear-gradient(135deg, #f5f7fa, #e5e7eb);
  display: flex;
  align-items: center;
  justify-content: center;
}

.characters-container {
  display: flex;
  gap: 24px;
  align-items: flex-end;
}

.login-right {
  flex: 0 0 45%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
}

.login-card {
  width: 400px;
  padding: 0 20px;
}

.login-title {
  font-size: 28px;
  font-weight: 700;
  color: #1f2937;
  margin: 0 0 8px;
}

.login-subtitle {
  font-size: 14px;
  color: #6b7280;
  margin: 0 0 32px;
}

.tab-container {
  display: flex;
  gap: 0;
  margin-bottom: 24px;
  border-bottom: 2px solid #e5e7eb;
}

.tab-btn {
  flex: 1;
  padding: 10px 0;
  font-size: 15px;
  font-weight: 500;
  color: #9ca3af;
  background: none;
  border: none;
  border-bottom: 2px solid transparent;
  margin-bottom: -2px;
  cursor: pointer;
  transition: color 0.2s, border-color 0.2s;
}

.tab-btn.active {
  color: #2d6aff;
  border-bottom-color: #2d6aff;
}

.input-group {
  position: relative;
  margin-bottom: 16px;
}

.input-icon {
  position: absolute;
  left: 14px;
  top: 50%;
  transform: translateY(-50%);
  color: #9ca3af;
  display: flex;
  align-items: center;
}

.form-input {
  width: 100%;
  height: 48px;
  padding: 0 44px;
  font-size: 14px;
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  outline: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
  background: #fff;
}

.form-input:focus {
  border-color: #2d6aff;
}

.form-input::placeholder {
  color: #9ca3af;
}

.toggle-password {
  position: absolute;
  right: 14px;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  cursor: pointer;
  color: #9ca3af;
  display: flex;
  align-items: center;
  padding: 0;
}

.error-message {
  color: #ef4444;
  font-size: 13px;
  margin: 0 0 12px;
}

.remember-me {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 20px;
  font-size: 14px;
  color: #6b7280;
  cursor: pointer;
}

.remember-me input[type='checkbox'] {
  width: 16px;
  height: 16px;
  accent-color: #2d6aff;
}

.submit-btn {
  width: 100%;
  height: 48px;
  background: #2d6aff;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  border: none;
  border-radius: 40px;
  cursor: pointer;
  transition: opacity 0.2s;
}

.submit-btn:hover {
  opacity: 0.9;
}

.submit-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.switch-link {
  text-align: center;
  font-size: 14px;
  color: #6b7280;
  margin-top: 20px;
}

.switch-link a {
  color: #2d6aff;
  text-decoration: none;
  font-weight: 500;
}

.switch-link a:hover {
  text-decoration: underline;
}
</style>
