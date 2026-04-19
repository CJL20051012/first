<template>
  <header ref="headerRef" class="app-header">
    <div class="app-header__inner">
      <RouterLink class="brand" to="/" @click="closePanels">财报智读</RouterLink>

      <nav class="nav-links" aria-label="主导航">
        <RouterLink v-for="item in navItems" :key="item.to" :to="item.to">
          {{ item.label }}
        </RouterLink>
      </nav>

      <form class="search-box" @submit.prevent="handleSearch">
        <Search class="search-icon" aria-hidden="true" />
        <input
          v-model.trim="keyword"
          class="search-input"
          type="search"
          placeholder="搜索股票代码、研报或主题..."
        />
      </form>

      <div class="header-actions">
        <div class="header-popover-wrap">
          <button
            class="icon-btn notification-trigger"
            type="button"
            aria-label="通知"
            :aria-expanded="String(isPopoverOpen('notification'))"
            @click="togglePopover('notification')"
          >
            <Bell class="header-icon" aria-hidden="true" />
            <span v-if="showUnreadBadge" class="notification-badge">{{ unreadCountLabel }}</span>
          </button>

          <div v-if="isPopoverOpen('notification')" class="header-popover notification-popover">
            <strong>通知中心</strong>

            <template v-if="!userStore.isLoggedIn">
              <p class="notification-popover__state">登录后可查看研报保存、同步完成和价格提醒等通知。</p>
              <button class="notification-login-btn" type="button" @click="goLogin">登录 / 注册</button>
            </template>

            <template v-else-if="notificationPanelLoading">
              <p class="notification-popover__state">通知加载中...</p>
            </template>

            <template v-else>
              <p class="notification-preview-note">仅展示未读消息，已读记录可在“查看全部通知”中查看。</p>

              <div v-if="notificationStore.previewNotifications.length" class="notification-list">
                <div
                  v-for="item in notificationStore.previewNotifications"
                  :key="item.id"
                  class="notification-item"
                >
                  <div class="notification-item__meta">
                    <span class="notification-item__type">{{ formatNotificationType(item.type) }}</span>
                    <span class="notification-item__time">{{ formatNotificationTime(item.createTime) }}</span>
                  </div>
                  <div class="notification-item__title-row">
                    <strong class="notification-item__title">{{ item.title }}</strong>
                    <span class="notification-item__pill">未读</span>
                  </div>
                  <p>{{ item.content || '暂无通知详情' }}</p>
                  <button class="notification-action" type="button" @click="handleNotificationMarkAsRead(item.id)">
                    标记已读
                  </button>
                </div>
              </div>

              <p v-else class="notification-popover__state">暂无未读通知</p>
            </template>

            <div v-if="userStore.isLoggedIn" class="popover-links">
              <RouterLink class="popover-link" to="/notifications" @click="closePanels">查看全部通知</RouterLink>
              <RouterLink class="popover-link" to="/reports" @click="closePanels">查看研报中心</RouterLink>
            </div>
          </div>
        </div>

        <div class="header-popover-wrap">
          <button
            class="icon-btn"
            type="button"
            aria-label="设置"
            :aria-expanded="String(isPopoverOpen('settings'))"
            @click="togglePopover('settings')"
          >
            <Settings class="header-icon" aria-hidden="true" />
          </button>

          <div v-if="isPopoverOpen('settings')" class="header-popover">
            <button type="button" @click="goProfile">账号设置</button>

            <template v-if="!userStore.isLoggedIn">
              <p class="notification-popover__state">登录后可同步紧凑模式和图表偏好。</p>
              <button class="notification-login-btn" type="button" @click="goLogin">登录 / 注册</button>
            </template>

            <template v-else-if="settingsLoading">
              <p class="notification-popover__state">偏好加载中...</p>
            </template>

            <template v-else>
              <label class="settings-row settings-row--toggle">
                <span>
                  <strong>紧凑模式</strong>
                  <small>减少信息密度，便于快速浏览。</small>
                </span>
                <input
                  v-model="settingsForm.compactMode"
                  class="settings-toggle"
                  type="checkbox"
                  :disabled="settingsBusy"
                  @change="handleCompactModeChange"
                />
              </label>

              <label class="settings-field">
                <span>图表偏好</span>
                <select
                  v-model="settingsForm.chartPreference"
                  class="settings-select"
                  :disabled="settingsBusy"
                  @change="handleChartPreferenceChange"
                >
                  <option value="line">折线图</option>
                  <option value="bar">柱状图</option>
                </select>
              </label>

              <p class="settings-meta">{{ settingsMeta }}</p>
              <p v-if="settingsError" class="settings-error">{{ settingsError }}</p>
            </template>
          </div>
        </div>

        <div class="account-menu">
          <button
            class="avatar account-trigger"
            type="button"
            :aria-expanded="String(isPopoverOpen('account'))"
            @click="togglePopover('account')"
          >
            <span>{{ avatarText }}</span>
          </button>

          <div v-if="isPopoverOpen('account')" class="account-popover">
            <template v-if="userStore.isLoggedIn">
              <button class="profile-item" type="button" @click="goProfile">个人中心</button>
              <button class="switch-account-btn" type="button" @click="switchAccount">切换账号</button>
              <button class="logout-btn" type="button" @click="logout">退出登录</button>
            </template>
            <template v-else>
              <button class="login-btn" type="button" @click="goLogin">登录 / 注册</button>
            </template>
          </div>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { Bell, Search, Settings } from 'lucide-vue-next'
import { useNotificationStore } from '@/stores/notification.js'
import { useUserStore } from '@/stores/user.js'
import { formatDateTime } from '@/utils/format.js'
import { notifyInfo } from '@/utils/notify.js'
import { routeBySearchKeyword } from '@/utils/search-navigation.js'

function createSettingsForm() {
  return {
    compactMode: false,
    chartPreference: 'line'
  }
}

const router = useRouter()
const notificationStore = useNotificationStore()
const userStore = useUserStore()
const headerRef = ref(null)
const keyword = ref('')
const activePopover = ref('')
const settingsForm = ref(createSettingsForm())
const settingsLoading = ref(false)
const settingsBusy = ref(false)
const settingsError = ref('')

const navItems = computed(() => {
  const items = [
    { label: '首页', to: '/' },
    { label: '选股器', to: '/screener' },
    { label: '研报中心', to: '/reports' },
    { label: '财务对比', to: '/compare' },
    { label: '个人中心', to: '/user' }
  ]

  return userStore.isAdmin ? [...items, { label: '系统状态', to: '/admin/system' }] : items
})

const avatarText = computed(() => {
  const name = userStore.userInfo?.name || userStore.userInfo?.username || 'U'
  return String(name).slice(0, 1).toUpperCase()
})

const showUnreadBadge = computed(() => userStore.isLoggedIn && notificationStore.unreadCount > 0)
const unreadCountLabel = computed(() => {
  return notificationStore.unreadCount > 99 ? '99+' : String(notificationStore.unreadCount)
})
const notificationPanelLoading = computed(
  () => userStore.isLoggedIn && (notificationStore.previewLoading || notificationStore.loading)
)
const settingsMeta = computed(() => {
  if (settingsBusy.value) {
    return '偏好保存中...'
  }

  if (userStore.preferences?.updateTime) {
    return `最近同步：${formatDateTime(userStore.preferences.updateTime)}`
  }

  return '尚未同步到后端'
})

function isPopoverOpen(panel) {
  return activePopover.value === panel
}

function handleSearch() {
  const submitted = keyword.value
  const routed = routeBySearchKeyword(router, submitted, notifyInfo)
  if (routed) {
    keyword.value = ''
  }
}

function goLogin() {
  closePanels()
  router.push('/login')
}

function goProfile() {
  closePanels()
  router.push('/user')
}

function switchAccount() {
  closePanels()
  userStore.logout()
  notifyInfo('已退出当前账号，请登录其他账号')
  router.push('/login')
}

function logout() {
  closePanels()
  userStore.logout()
  notifyInfo('已退出登录')
  router.push('/')
}

function syncSettingsForm(preferences = userStore.preferences) {
  settingsForm.value = {
    compactMode: Boolean(preferences?.compactMode),
    chartPreference: preferences?.chartPreference || 'line'
  }
}

function closePanels() {
  activePopover.value = ''
}

async function togglePopover(panel) {
  const opening = activePopover.value !== panel
  activePopover.value = opening ? panel : ''

  if (opening && panel === 'notification') {
    await openNotificationPanel()
  }

  if (opening && panel === 'settings') {
    await openSettingsPanel()
  }
}

function handleDocumentPointerDown(event) {
  if (!headerRef.value || headerRef.value.contains(event.target)) {
    return
  }

  closePanels()
}

function handleDocumentKeydown(event) {
  if (event.key === 'Escape') {
    closePanels()
  }
}

async function openNotificationPanel() {
  try {
    await Promise.all([
      notificationStore.fetchPreview(10),
      notificationStore.fetchUnreadCount()
    ])
  } catch {
    // Keep the popover open and use the last known store state.
  }
}

async function handleNotificationMarkAsRead(notificationId) {
  try {
    await notificationStore.markAsRead(notificationId)
  } catch {
    // Ignore inline failures to avoid breaking header interactions.
  }
}

async function openSettingsPanel() {
  settingsError.value = ''
  syncSettingsForm()

  if (!userStore.isLoggedIn) {
    return
  }

  settingsLoading.value = true

  try {
    const preferences = await userStore.fetchPreferences()
    syncSettingsForm(preferences)
  } catch (error) {
    settingsError.value = error?.message || '偏好加载失败'
  } finally {
    settingsLoading.value = false
  }
}

async function persistSettings(message) {
  if (!userStore.isLoggedIn || settingsBusy.value) {
    return
  }

  settingsBusy.value = true
  settingsError.value = ''

  try {
    const preferences = await userStore.savePreferences({
      compactMode: settingsForm.value.compactMode,
      chartPreference: settingsForm.value.chartPreference
    })
    syncSettingsForm(preferences)
    notifyInfo(message)
  } catch (error) {
    settingsError.value = error?.message || '偏好保存失败'
    syncSettingsForm()
  } finally {
    settingsBusy.value = false
  }
}

function handleCompactModeChange() {
  const message = settingsForm.value.compactMode ? '已开启紧凑模式' : '已关闭紧凑模式'
  void persistSettings(message)
}

function handleChartPreferenceChange() {
  const label = settingsForm.value.chartPreference === 'bar' ? '柱状图' : '折线图'
  void persistSettings(`图表偏好已切换为${label}`)
}

function formatNotificationType(type) {
  switch (type) {
    case 'report_ready':
      return '研报通知'
    case 'sync_complete':
      return '同步完成'
    case 'price_alert':
      return '价格提醒'
    default:
      return '系统通知'
  }
}

function formatNotificationTime(createTime) {
  return formatDateTime(createTime) || '--'
}

function refreshUnreadCount() {
  if (userStore.isLoggedIn) {
    void notificationStore.fetchUnreadCount()
    return
  }

  notificationStore.reset()
}

onMounted(() => {
  document.addEventListener('pointerdown', handleDocumentPointerDown)
  document.addEventListener('keydown', handleDocumentKeydown)
  refreshUnreadCount()
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', handleDocumentPointerDown)
  document.removeEventListener('keydown', handleDocumentKeydown)
})

watch(
  () => userStore.isLoggedIn,
  (isLoggedIn, previous) => {
    if (isLoggedIn === previous) {
      return
    }

    if (!isLoggedIn) {
      closePanels()
      syncSettingsForm(createSettingsForm())
      settingsError.value = ''
    }

    refreshUnreadCount()
  }
)
</script>

<style scoped>
.app-header {
  position: fixed;
  inset: 0 0 auto;
  z-index: 50;
  height: var(--header-height);
  box-shadow: 0 1px 0 0 rgba(220, 227, 235, 0.35);
  background: rgba(247, 249, 252, 0.94);
  backdrop-filter: blur(18px);
}

.app-header__inner {
  width: min(100% - 48px, 1440px);
  height: 100%;
  margin: 0 auto;
  display: grid;
  grid-template-columns: auto minmax(max-content, 1fr) minmax(260px, 360px) auto;
  gap: 24px;
  align-items: center;
}

.brand {
  color: var(--color-primary);
  font-size: 22px;
  font-weight: 800;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 24px;
}

.nav-links a {
  position: relative;
  color: var(--color-text-secondary);
  font-size: 15px;
  font-weight: 600;
  padding: 25px 0 23px;
}

.nav-links a.router-link-active {
  color: var(--color-primary);
}

.nav-links a.router-link-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 17px;
  height: 2px;
  background: var(--color-primary);
}

.search-box {
  height: 42px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 14px;
  background: #eef1f5;
  color: var(--color-text-muted);
  border-radius: 8px;
}

.search-icon {
  width: 18px;
  height: 18px;
  flex: 0 0 auto;
}

.search-input {
  width: 100%;
  border: 0;
  outline: 0;
  background: transparent;
  color: var(--color-text-primary);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-popover-wrap,
.account-menu {
  position: relative;
}

.icon-btn,
.avatar {
  display: inline-grid;
  place-items: center;
  border: 0;
  cursor: pointer;
  transition:
    background-color 160ms ease,
    color 160ms ease,
    transform 160ms ease;
}

.icon-btn {
  width: 42px;
  height: 42px;
  background: transparent;
  color: var(--color-text-secondary);
  border-radius: 8px;
}

.notification-trigger {
  position: relative;
}

.icon-btn:hover,
.icon-btn[aria-expanded='true'] {
  background: #e9eef4;
  color: var(--color-primary);
}

.header-icon {
  width: 20px;
  height: 20px;
}

.notification-badge {
  position: absolute;
  top: 5px;
  right: 4px;
  min-width: 18px;
  height: 18px;
  display: grid;
  place-items: center;
  padding: 0 5px;
  border-radius: 999px;
  background: #dc2626;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}

.avatar {
  width: 44px;
  height: 44px;
  border-radius: 8px;
  background:
    radial-gradient(circle at 70% 30%, #a66c22, transparent 35%),
    linear-gradient(135deg, #111827, #233243);
  color: #fff;
  font-size: 17px;
  font-weight: 800;
  line-height: 1;
}

.avatar:hover,
.avatar[aria-expanded='true'] {
  transform: translateY(-1px);
  box-shadow: 0 10px 22px rgba(15, 23, 42, 0.16);
}

.header-popover,
.account-popover {
  position: absolute;
  right: 0;
  top: 50px;
  z-index: 60;
  display: grid;
  gap: 8px;
  padding: 14px;
  background: #fff;
  border-radius: 8px;
  outline: 1px solid rgba(220, 227, 235, 0.55);
  box-shadow: 0 18px 45px rgba(15, 23, 42, 0.12);
}

.header-popover {
  width: 280px;
}

.notification-popover {
  width: 340px;
  max-height: 420px;
  overflow: auto;
}

.account-popover {
  width: 170px;
}

.header-popover strong {
  color: var(--color-text-primary);
}

.header-popover p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.55;
}

.popover-links {
  display: grid;
  gap: 6px;
  margin-top: 4px;
}

.popover-link {
  color: var(--color-primary);
  font-weight: 700;
}

.notification-popover__state {
  margin: 4px 0 0;
}

.notification-preview-note {
  margin: 2px 0 0 !important;
  color: var(--color-text-muted) !important;
  font-size: 12px;
}

.notification-list {
  display: grid;
  gap: 10px;
}

.notification-item {
  display: grid;
  gap: 8px;
  padding: 10px;
  border: 1px solid rgba(220, 227, 235, 0.8);
  border-radius: 8px;
  background: #f8fafc;
}

.notification-item--read {
  background: #fff;
}

.notification-item__meta,
.notification-item__title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.notification-item__type,
.notification-item__time {
  color: var(--color-text-muted);
  font-size: 12px;
}

.notification-item__title {
  font-size: 14px;
  line-height: 1.4;
}

.notification-item__pill {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.12);
  color: #2563eb;
  font-size: 11px;
  font-weight: 700;
}

.notification-action {
  padding: 0 !important;
  background: transparent !important;
  color: var(--color-primary) !important;
  font-weight: 700;
}

.notification-login-btn {
  width: 100%;
}

.settings-row,
.settings-field {
  display: grid;
  gap: 8px;
  padding: 10px 0;
}

.settings-row--toggle {
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 16px;
}

.settings-row span,
.settings-field span {
  display: grid;
  gap: 4px;
}

.settings-row small {
  color: var(--color-text-muted);
  line-height: 1.5;
}

.settings-toggle {
  width: 18px;
  height: 18px;
  accent-color: var(--color-primary);
  cursor: pointer;
}

.settings-select {
  width: 100%;
  border: 1px solid rgba(220, 227, 235, 0.9);
  border-radius: 8px;
  padding: 10px 12px;
  background: #f8fafc;
  color: var(--color-text-primary);
}

.settings-meta {
  margin-top: 2px;
  color: var(--color-text-muted);
  font-size: 12px;
}

.settings-error {
  color: #dc2626 !important;
  font-size: 12px;
}

.header-popover button,
.account-popover button {
  border: 0;
  border-radius: 6px;
  padding: 10px 12px;
  background: transparent;
  color: var(--color-text-secondary);
  text-align: left;
  cursor: pointer;
}

.header-popover button:hover,
.account-popover button:hover {
  background: var(--color-surface);
  color: var(--color-primary);
}

@media (max-width: 1120px) {
  .app-header__inner {
    grid-template-columns: auto 1fr auto;
  }

  .nav-links {
    display: none;
  }
}

@media (max-width: 720px) {
  .app-header__inner {
    width: min(100% - 24px, 1440px);
    gap: 12px;
  }

  .search-box {
    display: none;
  }

  .header-actions {
    gap: 8px;
  }
}
</style>
