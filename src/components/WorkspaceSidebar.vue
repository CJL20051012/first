<template>
  <aside class="workspace-sidebar" aria-label="工作区辅助信息">
    <section class="analyst-card">
      <div class="analyst">
        <div class="analyst__avatar">{{ initials }}</div>
        <div>
          <strong>{{ userName }}</strong>
          <span>{{ roleLabel }}</span>
        </div>
      </div>
      <p>{{ summaryText }}</p>
    </section>

    <section class="context-card">
      <slot>
        <div class="workspace-default">
          <div class="workspace-default__head">
            <div>
              <p class="workspace-section__eyebrow">Workspace</p>
              <strong>研究台概览</strong>
            </div>
            <span class="workspace-default__badge">{{ defaultBadge }}</span>
          </div>

          <div class="workspace-metrics">
            <article v-for="item in defaultMetrics" :key="item.label" class="workspace-metric">
              <strong>{{ item.value }}</strong>
              <span>{{ item.label }}</span>
            </article>
          </div>

          <ul class="workspace-list">
            <li v-for="item in defaultHighlights" :key="item.label">
              <strong>{{ item.label }}</strong>
              <span>{{ item.value }}</span>
            </li>
          </ul>
        </div>
      </slot>
    </section>
  </aside>
</template>

<script setup>
import { computed } from 'vue'
import { getActivePinia } from 'pinia'
import { useUserStore } from '@/stores/user.js'

const userStore = getActivePinia() ? useUserStore() : null

const userName = computed(() => userStore?.userInfo?.name || userStore?.userInfo?.username || '高级分析师')
const initials = computed(() => String(userName.value).slice(0, 1).toUpperCase())
const roleLabel = computed(() => (userStore?.isAdmin ? '管理员工作区' : '智读专业版'))
const summaryText = computed(() =>
  userStore?.isLoggedIn
    ? '你的收藏、历史和研报快照会在相关页面自动同步。'
    : '登录后可同步收藏、历史和研报快照。'
)
const favoriteCount = computed(() => (Array.isArray(userStore?.favorites) ? userStore.favorites.length : 0))
const historyCount = computed(() => (Array.isArray(userStore?.history) ? userStore.history.length : 0))
const defaultBadge = computed(() => (userStore?.isLoggedIn ? '实时同步中' : '登录后可同步'))
const defaultMetrics = computed(() => [
  { label: '关注标的', value: favoriteCount.value },
  { label: '近期动作', value: historyCount.value }
])
const defaultHighlights = computed(() => {
  if (userStore?.isLoggedIn) {
    return [
      { label: '当前模式', value: userStore?.isAdmin ? '管理员联动面板' : '个人投研工作台' },
      { label: '侧栏作用', value: '展示当前页面的关键摘要，不再重复顶部导航。' }
    ]
  }

  return [
    { label: '登录后可见', value: '自选、历史、研报草稿和偏好设置会在这里聚合。' },
    { label: '当前状态', value: '可先浏览页面结构，登录后会替换成真实业务摘要。' }
  ]
})
</script>

<style scoped>
.workspace-sidebar {
  position: sticky;
  top: calc(var(--header-height) + 24px);
  display: grid;
  align-content: start;
  gap: 16px;
}

.analyst-card,
.context-card {
  background: linear-gradient(180deg, #f8fafc 0%, #eef3f8 100%);
  border-radius: 14px;
  border: 1px solid rgba(192, 199, 211, 0.28);
  box-shadow: 0 16px 30px rgba(15, 23, 42, 0.04);
}

.analyst-card {
  padding: 22px;
}

.analyst {
  display: flex;
  gap: 14px;
  align-items: center;
}

.analyst__avatar {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: linear-gradient(135deg, #005ea1, #1786d6);
  color: #fff;
  font-size: 17px;
  font-weight: 800;
  box-shadow: 0 10px 18px rgba(0, 94, 161, 0.18);
}

.analyst strong,
.analyst span {
  display: block;
}

.analyst span {
  margin-top: 3px;
  color: var(--color-text-secondary);
  font-size: 12px;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.analyst-card p {
  margin: 16px 0 0;
  color: var(--color-text-secondary);
  line-height: 1.65;
}

.context-card {
  padding: 18px 18px 20px;
}

:deep(.workspace-section),
.workspace-default {
  display: grid;
  gap: 16px;
}

:deep(.workspace-section__head),
.workspace-default__head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: start;
}

:deep(.workspace-section__eyebrow),
.workspace-section__eyebrow {
  margin: 0 0 6px;
  color: var(--color-primary);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

:deep(.workspace-section__badge),
.workspace-default__badge {
  display: inline-flex;
  align-items: center;
  min-height: 28px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(0, 94, 161, 0.08);
  color: var(--color-primary);
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}

:deep(.workspace-metrics),
.workspace-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

:deep(.workspace-metric),
.workspace-metric {
  padding: 14px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(192, 199, 211, 0.2);
}

:deep(.workspace-metric strong),
.workspace-metric strong {
  display: block;
  color: var(--color-text-primary);
  font-size: 22px;
  line-height: 1;
}

:deep(.workspace-metric span),
.workspace-metric span {
  display: block;
  margin-top: 6px;
  color: var(--color-text-secondary);
  font-size: 12px;
}

:deep(.workspace-list),
.workspace-list {
  display: grid;
  gap: 12px;
  margin: 0;
  padding: 0;
  list-style: none;
}

:deep(.workspace-list li),
.workspace-list li {
  display: grid;
  gap: 4px;
  padding: 0 0 12px;
  border-bottom: 1px solid rgba(192, 199, 211, 0.22);
}

:deep(.workspace-list li:last-child),
.workspace-list li:last-child {
  padding-bottom: 0;
  border-bottom: 0;
}

:deep(.workspace-list strong),
.workspace-list strong {
  color: var(--color-text-primary);
  font-size: 13px;
}

:deep(.workspace-list span),
.workspace-list span {
  color: var(--color-text-secondary);
  line-height: 1.55;
}

:deep(.workspace-chip-list) {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

:deep(.workspace-chip-list li) {
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(0, 94, 161, 0.08);
  color: var(--color-primary);
  font-size: 12px;
  font-weight: 600;
}

:deep(.quota-card) {
  margin: 0;
}

@media (max-width: 960px) {
  .workspace-sidebar {
    position: static;
    grid-template-columns: 1fr;
  }

  :deep(.workspace-metrics),
  .workspace-metrics {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 520px) {
  :deep(.workspace-metrics),
  .workspace-metrics {
    grid-template-columns: 1fr;
  }
}
</style>
