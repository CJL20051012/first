<template>
  <nav class="fixed top-0 z-50 w-full border-b border-outline-variant/10 bg-surface/85 shadow-sm backdrop-blur-xl">
    <div class="mx-auto flex h-16 max-w-[1920px] items-center justify-between px-8">
      <div class="flex items-center space-x-12">
        <RouterLink to="/" class="text-xl font-bold tracking-tight text-primary">财报智读</RouterLink>
        <div class="hidden space-x-8 text-sm font-medium md:flex">
          <RouterLink to="/" class="border-b-2 border-primary pb-1 font-semibold text-primary">首页</RouterLink>
          <RouterLink to="/screener" class="text-secondary transition-all hover:text-primary">选股器</RouterLink>
          <RouterLink to="/reports" class="text-secondary transition-all hover:text-primary">研报中心</RouterLink>
          <RouterLink to="/compare" class="text-secondary transition-all hover:text-primary">财务对比</RouterLink>
          <RouterLink to="/user" class="text-secondary transition-all hover:text-primary">个人中心</RouterLink>
        </div>
      </div>
      <div class="flex items-center space-x-6">
        <button class="text-secondary transition-colors hover:text-primary" type="button" aria-label="查看研报提醒" @click="goReports">
          <Bell class="h-5 w-5" />
        </button>

        <div class="settings-popover-anchor relative">
          <button
            class="text-secondary transition-colors hover:text-primary"
            type="button"
            aria-label="设置偏好"
            :aria-expanded="String(settingsOpen)"
            @click="toggleSettingsPanel"
          >
            <Settings class="h-5 w-5" />
          </button>

          <div
            v-if="settingsOpen"
            class="absolute right-0 top-10 grid w-72 gap-3 rounded-2xl border border-outline-variant/20 bg-white p-4 shadow-xl"
          >
            <button class="rounded-xl px-3 py-2 text-left text-sm text-secondary transition-colors hover:bg-surface hover:text-primary" type="button" @click="goProfile">
              账号设置
            </button>

            <p v-if="!userStore.isLoggedIn" class="text-sm leading-6 text-secondary">登录后可同步紧凑模式和图表偏好，跨设备保持一致。</p>
            <button
              v-if="!userStore.isLoggedIn"
              class="rounded-xl bg-primary px-3 py-2 text-sm font-medium text-white transition-opacity hover:opacity-90"
              type="button"
              @click="goLogin"
            >
              登录 / 注册
            </button>

            <template v-else-if="settingsLoading">
              <p class="text-sm text-secondary">偏好加载中...</p>
            </template>

            <template v-else>
              <label class="grid gap-2 rounded-xl border border-outline-variant/15 bg-surface-container p-3">
                <span class="text-sm font-medium text-primary">紧凑模式</span>
                <span class="text-xs leading-5 text-secondary">减少信息密度，便于快速浏览。</span>
                <input
                  v-model="settingsForm.compactMode"
                  class="h-4 w-4 accent-primary"
                  type="checkbox"
                  :disabled="settingsBusy"
                  @change="handleCompactModeChange"
                />
              </label>

              <label class="grid gap-2 rounded-xl border border-outline-variant/15 bg-surface-container p-3">
                <span class="text-sm font-medium text-primary">图表偏好</span>
                <select
                  v-model="settingsForm.chartPreference"
                  class="rounded-xl border border-outline-variant/20 bg-white px-3 py-2 text-sm text-primary outline-none"
                  :disabled="settingsBusy"
                  @change="handleChartPreferenceChange"
                >
                  <option value="line">折线图</option>
                  <option value="bar">柱状图</option>
                </select>
              </label>

              <p class="text-xs text-secondary">{{ settingsMeta }}</p>
              <p v-if="settingsError" class="text-xs text-red-600">{{ settingsError }}</p>
            </template>
          </div>
        </div>

        <RouterLink
          class="h-8 w-8 overflow-hidden rounded-full border border-outline-variant/20 bg-surface-container-high"
          to="/user"
          aria-label="进入个人中心"
        >
          <img
            alt="用户头像"
            class="h-full w-full object-cover"
            src="https://lh3.googleusercontent.com/aida-public/AB6AXuCe9i6e2vJX2Um5ZQ53n7kWwxNRVDrD1ee01hzro3GVXLPghiE2U7kGT4vVkdJZvYphqAmJX03R8UDCBK224Z1vuTIkuq4jM1dGO6AQ0bHWBB21A47POaHUn1FdFJKnn50QHDot_-FjtvS77NH_oH35e2TaVPHuSQp_wttqAbpCi2k65xkbNtmEZwhCzjilJUEZCD0BAtYUahPrWaWbi5CffjZzEYpyh9qAi8OTUzBLaOZBoDxbvtXa7XlhL_Y7rYkgs3BRMaNb34yx"
            referrerpolicy="no-referrer"
            crossorigin="anonymous"
          />
        </RouterLink>
      </div>
    </div>
  </nav>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Bell, Settings } from 'lucide-vue-next'
import { useUserStore } from '@/stores/user.js'
import { formatDateTime } from '@/utils/format.js'
import { notifyInfo } from '@/utils/notify.js'

function createSettingsForm() {
  return {
    compactMode: false,
    chartPreference: 'line'
  }
}

const router = useRouter()
const userStore = useUserStore()
const settingsOpen = ref(false)
const settingsForm = ref(createSettingsForm())
const settingsLoading = ref(false)
const settingsBusy = ref(false)
const settingsError = ref('')

const settingsMeta = computed(() => {
  if (settingsBusy.value) {
    return '偏好保存中...'
  }

  if (userStore.preferences?.updateTime) {
    return `最近同步：${formatDateTime(userStore.preferences.updateTime)}`
  }

  return '尚未同步到后端'
})

function syncSettingsForm(preferences = userStore.preferences) {
  settingsForm.value = {
    compactMode: Boolean(preferences?.compactMode),
    chartPreference: preferences?.chartPreference || 'line'
  }
}

function goReports() {
  router.push('/reports')
}

function goProfile() {
  settingsOpen.value = false
  router.push('/user')
}

function goLogin() {
  settingsOpen.value = false
  router.push('/login')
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

async function toggleSettingsPanel() {
  const opening = !settingsOpen.value
  settingsOpen.value = opening

  if (opening) {
    await openSettingsPanel()
  }
}

function handleDocumentPointerDown(event) {
  if (!settingsOpen.value) {
    return
  }

  if (event.target?.closest?.('.settings-popover-anchor')) {
    return
  }

  settingsOpen.value = false
}

onMounted(() => {
  document.addEventListener('pointerdown', handleDocumentPointerDown)
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', handleDocumentPointerDown)
})
</script>
