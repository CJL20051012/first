<template>
  <header class="app-header">
    <div class="header-shell">
      <button class="brand-block" type="button" @click="router.push('/')">
        <span class="brand-mark">财</span>
        <span class="brand-copy">
          <strong>财报智读</strong>
          <small>智能财报分析工作台</small>
        </span>
      </button>

      <form class="search-panel" @submit.prevent="handleSearch">
        <span class="search-label">全市场检索</span>
        <input
          v-model="searchCode"
          class="search-input"
          type="text"
          placeholder="输入 6 位股票代码或公司名称"
        />
        <button class="primary-btn search-btn" type="submit">搜索</button>
      </form>

      <nav class="header-actions">
        <router-link class="nav-link" to="/">首页</router-link>
        <router-link class="nav-link" to="/screener">智能选股</router-link>
        <router-link class="nav-link" to="/compare">对比分析</router-link>
        <router-link v-if="userStore.isLoggedIn" class="nav-link" to="/reports">报告中心</router-link>
        <router-link v-if="userStore.isLoggedIn" class="nav-link" to="/system">系统状态</router-link>
        <template v-if="userStore.isLoggedIn">
          <div
            class="account-menu"
            @mouseenter="openAccountMenu"
            @mouseleave="closeAccountMenu"
            @focusin="openAccountMenu"
            @focusout="handleAccountMenuFocusOut"
          >
            <button
              class="user-chip account-trigger"
              type="button"
              :aria-expanded="String(accountMenuOpen)"
              aria-haspopup="menu"
              @click="toggleAccountMenu"
            >
              <span class="avatar">{{ avatarText }}</span>
              <span class="user-meta">
                <strong>{{ userStore.userInfo?.name || '我的账户' }}</strong>
                <small>查看观察池、报告与历史</small>
              </span>
              <span class="menu-caret" :class="{ open: accountMenuOpen }" aria-hidden="true"></span>
            </button>

            <transition name="account-pop">
              <div v-show="accountMenuOpen" class="account-dropdown" role="menu">
                <button class="account-dropdown-item profile-item" type="button" role="menuitem" @click="goToUserCenter">
                  <strong>进入研究空间</strong>
                  <small>查看观察池、历史、报告与账号信息</small>
                </button>
                <button class="account-dropdown-item" type="button" role="menuitem" @click="goToReports">
                  研究报告中心
                </button>
                <button class="account-dropdown-item" type="button" role="menuitem" @click="goToSystem">
                  系统状态页
                </button>
                <button
                  class="account-dropdown-item switch-account-btn"
                  type="button"
                  role="menuitem"
                  @click="handleSwitchAccount"
                >
                  切换账户
                </button>
                <button
                  class="account-dropdown-item danger logout-btn"
                  type="button"
                  role="menuitem"
                  @click="handleLogout"
                >
                  退出登录
                </button>
              </div>
            </transition>
          </div>
        </template>
        <template v-else>
          <button class="soft-btn auth-btn" type="button" @click="router.push('/login')">
            登录 / 注册
          </button>
        </template>
      </nav>
    </div>
  </header>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user.js'
import { notifyInfo } from '@/utils/notify.js'

const router = useRouter()
const userStore = useUserStore()
const searchCode = ref('')
const accountMenuOpen = ref(false)
const exactCodePattern = /^[0-9]{6}$/
const avatarText = computed(() => userStore.userInfo?.name?.charAt(0) || '我')

function handleSearch() {
  const keyword = searchCode.value.trim()
  if (!keyword) {
    return
  }

  if (exactCodePattern.test(keyword)) {
    router.push(`/stock/${keyword}`)
    return
  }

  router.push(`/search?q=${encodeURIComponent(keyword)}`)
}

function openAccountMenu() {
  accountMenuOpen.value = true
}

function closeAccountMenu() {
  accountMenuOpen.value = false
}

function toggleAccountMenu() {
  accountMenuOpen.value = !accountMenuOpen.value
}

function handleAccountMenuFocusOut(event) {
  if (!event.currentTarget.contains(event.relatedTarget)) {
    closeAccountMenu()
  }
}

async function goToUserCenter() {
  closeAccountMenu()
  await router.push('/user')
}

async function goToReports() {
  closeAccountMenu()
  await router.push('/reports')
}

async function goToSystem() {
  closeAccountMenu()
  await router.push('/system')
}

async function handleSwitchAccount() {
  closeAccountMenu()
  userStore.logout()
  await router.push('/login')
  notifyInfo('已退出当前账号，请登录其他账户')
}

async function handleLogout() {
  closeAccountMenu()
  userStore.logout()
  await router.push('/')
  notifyInfo('已退出登录')
}
</script>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 40;
  padding: 18px 20px 0;
}

.header-shell {
  width: min(100%, var(--page-width));
  margin: 0 auto;
  display: grid;
  grid-template-columns: auto minmax(360px, 1fr) auto;
  gap: 18px;
  align-items: center;
  padding: 16px 20px;
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 26px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(18px);
  box-shadow: var(--shadow-soft);
}

.brand-block {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  text-align: left;
  border-radius: 18px;
}

.brand-mark {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: linear-gradient(135deg, #10213d, #2457f5);
  color: #fff;
  font-size: 1.1rem;
  font-weight: 800;
  box-shadow: 0 12px 24px rgba(16, 33, 61, 0.18);
}

.brand-copy {
  display: flex;
  flex-direction: column;
}

.brand-copy strong {
  font-size: 1rem;
  letter-spacing: -0.02em;
}

.brand-copy small {
  color: var(--color-text-secondary);
  font-size: 0.78rem;
}

.search-panel {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 12px;
  align-items: center;
  padding: 8px 8px 8px 14px;
  border: 1px solid var(--color-border-light);
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.76);
}

.search-label {
  color: var(--color-text-secondary);
  font-size: 0.82rem;
  font-weight: 600;
}

.search-input {
  min-width: 0;
}

.search-input::placeholder {
  color: var(--color-text-tertiary);
}

.search-btn {
  min-height: 40px;
  padding: 0 16px;
  border-radius: 12px;
}

.header-actions {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.account-menu {
  position: relative;
  display: inline-flex;
  justify-content: flex-end;
}

.nav-link {
  display: inline-flex;
  align-items: center;
  min-height: 40px;
  padding: 0 12px;
  border-radius: 12px;
  color: var(--color-text-secondary);
  font-size: 0.92rem;
  font-weight: 600;
}

.nav-link:hover {
  color: var(--color-text-primary);
  background: rgba(15, 23, 42, 0.05);
}

.nav-link.router-link-active {
  color: var(--color-primary);
  background: rgba(36, 87, 245, 0.1);
}

.auth-btn {
  min-width: 112px;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 6px 10px 6px 6px;
  border-radius: 18px;
  background: rgba(15, 23, 42, 0.04);
}

.account-trigger {
  min-width: 228px;
  justify-content: flex-start;
}

.user-chip:hover,
.account-trigger[aria-expanded='true'] {
  transform: translateY(-1px);
  background: rgba(36, 87, 245, 0.08);
  box-shadow: 0 14px 28px rgba(15, 23, 42, 0.08);
}

.avatar {
  width: 38px;
  height: 38px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: linear-gradient(135deg, #2457f5, #7c3aed);
  color: #fff;
  font-weight: 700;
}

.user-meta {
  display: flex;
  flex-direction: column;
  text-align: left;
}

.user-meta small {
  color: var(--color-text-secondary);
  font-size: 0.74rem;
}

.menu-caret {
  width: 10px;
  height: 10px;
  margin-left: auto;
  border-right: 2px solid rgba(71, 85, 105, 0.78);
  border-bottom: 2px solid rgba(71, 85, 105, 0.78);
  transform: rotate(45deg) translateY(-1px);
  transition: transform var(--transition-fast);
}

.menu-caret.open {
  transform: rotate(-135deg) translateX(-1px);
}

.account-dropdown {
  position: absolute;
  top: calc(100% + 12px);
  right: 0;
  width: 240px;
  padding: 10px;
  border: 1px solid rgba(148, 163, 184, 0.18);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(18px);
  box-shadow: var(--shadow-floating);
  z-index: 60;
}

.account-dropdown::before {
  content: '';
  position: absolute;
  top: -6px;
  right: 26px;
  width: 12px;
  height: 12px;
  border-top: 1px solid rgba(148, 163, 184, 0.18);
  border-left: 1px solid rgba(148, 163, 184, 0.18);
  background: rgba(255, 255, 255, 0.94);
  transform: rotate(45deg);
}

.account-dropdown-item {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  min-height: 46px;
  padding: 12px 14px;
  border-radius: 14px;
  color: var(--color-text-primary);
  text-align: left;
}

.account-dropdown-item + .account-dropdown-item {
  margin-top: 4px;
}

.account-dropdown-item:hover {
  background: rgba(15, 23, 42, 0.06);
}

.account-dropdown-item.danger {
  color: var(--color-up);
}

.account-dropdown-item.danger:hover {
  background: rgba(217, 48, 54, 0.08);
}

.profile-item {
  display: grid;
  gap: 2px;
}

.profile-item strong {
  font-size: 0.94rem;
}

.profile-item small {
  color: var(--color-text-secondary);
  font-size: 0.74rem;
}

.account-pop-enter-active,
.account-pop-leave-active {
  transition:
    opacity var(--transition-fast),
    transform var(--transition-fast);
}

.account-pop-enter-from,
.account-pop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

@media (max-width: 1180px) {
  .header-shell {
    grid-template-columns: 1fr;
  }

  .header-actions {
    justify-content: space-between;
  }
}

@media (max-width: 768px) {
  .app-header {
    padding: 12px 12px 0;
  }

  .header-shell {
    padding: 14px;
    border-radius: 22px;
  }

  .search-panel {
    grid-template-columns: 1fr;
  }

  .account-menu {
    width: 100%;
  }

  .account-trigger,
  .account-dropdown {
    width: 100%;
  }
}
</style>
