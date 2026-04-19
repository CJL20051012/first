<template>
  <main class="page page--wide notifications-view">
    <section class="notifications-shell">
      <header class="notifications-head">
        <div>
          <p class="notifications-head__eyebrow">Notifications</p>
          <h1>通知中心</h1>
          <p>集中查看历史通知、筛选未读消息并按页管理已读状态。</p>
        </div>

        <div class="notifications-actions">
          <button
            class="btn"
            :class="notificationStore.unreadOnly ? 'btn-primary' : 'btn-muted'"
            type="button"
            @click="changeUnreadOnly(!notificationStore.unreadOnly)"
          >
            {{ notificationStore.unreadOnly ? '仅看未读中' : '切换仅看未读' }}
          </button>
          <button class="btn btn-muted" type="button" @click="reloadNotifications">刷新列表</button>
        </div>
      </header>

      <div class="notifications-summary card card-pad">
        <article>
          <strong>{{ notificationStore.pagination.total }}</strong>
          <span>当前条件结果</span>
        </article>
        <article>
          <strong>{{ notificationStore.unreadCount }}</strong>
          <span>未读通知</span>
        </article>
        <article>
          <strong>{{ notificationStore.pagination.page }}</strong>
          <span>当前页码</span>
        </article>
      </div>

      <div v-if="notificationStore.loading" class="state-card">
        <strong>正在加载通知</strong>
        <p>请稍候，正在同步你的通知列表。</p>
      </div>
      <div v-else-if="error" class="state-card state-card--error">
        <strong>通知加载失败</strong>
        <p>{{ error }}</p>
        <button class="btn btn-primary" type="button" @click="reloadNotifications">重新加载</button>
      </div>
      <div v-else-if="!notificationStore.notifications.length" class="state-card">
        <strong>{{ notificationStore.unreadOnly ? '暂无未读通知' : '暂无通知' }}</strong>
        <p>当前筛选条件下没有更多通知。</p>
      </div>
      <div v-else class="notification-list">
        <article
          v-for="item in notificationStore.notifications"
          :key="item.id"
          class="notification-card card"
          :class="{ 'notification-card--read': item.isRead }"
        >
          <div class="notification-card__meta">
            <span class="tag">{{ formatNotificationType(item.type) }}</span>
            <time>{{ formatNotificationTime(item.createTime) }}</time>
          </div>
          <div class="notification-card__title">
            <h2>{{ item.title }}</h2>
            <span v-if="!item.isRead" class="notification-pill">未读</span>
          </div>
          <p>{{ item.content || '暂无通知详情' }}</p>
          <footer>
            <button
              v-if="!item.isRead"
              class="btn btn-primary"
              type="button"
              @click="markAsRead(item.id)"
            >
              标记已读
            </button>
            <RouterLink class="btn btn-muted" to="/reports">查看研报中心</RouterLink>
          </footer>
        </article>
      </div>

      <div v-if="notificationStore.pagination.total > 0" class="notifications-pagination">
        <button
          class="btn btn-muted"
          type="button"
          :disabled="notificationStore.pagination.page <= 1"
          @click="goPage(notificationStore.pagination.page - 1)"
        >
          上一页
        </button>
        <button
          class="btn btn-muted"
          type="button"
          :disabled="notificationStore.pagination.page >= totalPages"
          @click="goPage(notificationStore.pagination.page + 1)"
        >
          下一页
        </button>
      </div>
    </section>
  </main>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useNotificationStore } from '@/stores/notification.js'
import { notifyError } from '@/utils/notify.js'

const PAGE_SIZE = 10

const notificationStore = useNotificationStore()
const error = ref('')

const totalPages = computed(() =>
  Math.max(1, Math.ceil((notificationStore.pagination.total || 0) / (notificationStore.pagination.size || PAGE_SIZE)))
)

onMounted(() => {
  reloadNotifications()
})

async function reloadNotifications() {
  error.value = ''

  try {
    await Promise.all([
      notificationStore.fetchNotifications({
        page: notificationStore.pagination.page || 1,
        size: notificationStore.pagination.size || PAGE_SIZE,
        unreadOnly: notificationStore.unreadOnly
      }),
      notificationStore.fetchUnreadCount()
    ])
  } catch (requestError) {
    error.value = resolveNotificationError(requestError, '通知列表加载失败')
  }
}

async function changeUnreadOnly(unreadOnly) {
  error.value = ''

  try {
    await notificationStore.fetchNotifications({
      page: 1,
      size: notificationStore.pagination.size || PAGE_SIZE,
      unreadOnly
    })
    await notificationStore.fetchUnreadCount()
  } catch (requestError) {
    error.value = resolveNotificationError(requestError, '通知筛选失败')
  }
}

async function goPage(page) {
  error.value = ''

  try {
    await notificationStore.fetchNotifications({
      page,
      size: notificationStore.pagination.size || PAGE_SIZE,
      unreadOnly: notificationStore.unreadOnly
    })
  } catch (requestError) {
    error.value = resolveNotificationError(requestError, '通知翻页失败')
  }
}

async function markAsRead(id) {
  try {
    await notificationStore.markAsRead(id)
    await notificationStore.fetchUnreadCount()

    if (
      notificationStore.unreadOnly &&
      notificationStore.notifications.length === 0 &&
      notificationStore.pagination.page > 1
    ) {
      await goPage(notificationStore.pagination.page - 1)
    }
  } catch (requestError) {
    notifyError(resolveNotificationError(requestError, '标记已读失败'))
  }
}

function resolveNotificationError(error, fallback) {
  const status = Number(error?.response?.status || error?.response?.data?.code || 0)
  const message = String(error?.response?.data?.message || error?.message || '').trim()

  if (status === 401) {
    return '当前登录状态已失效，请重新登录后再试'
  }

  if (status === 403) {
    return '当前通知操作被服务拒绝，请刷新页面后重试；如果刚切换过账号，请重新登录'
  }

  return message || fallback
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

function formatNotificationTime(value) {
  if (!value) {
    return '--'
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }

  return date.toLocaleString('zh-CN')
}
</script>

<style scoped>
.notifications-shell {
  display: grid;
  gap: 24px;
}

.notifications-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: end;
}

.notifications-head__eyebrow {
  margin: 0 0 10px;
  color: var(--color-primary);
  font-size: 12px;
  font-weight: 800;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.notifications-head h1 {
  margin: 0 0 10px;
  font-size: 34px;
}

.notifications-head p:last-child {
  margin: 0;
  color: var(--color-text-secondary);
}

.notifications-actions,
.notifications-pagination {
  display: flex;
  gap: 12px;
}

.notifications-summary {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.notifications-summary article {
  display: grid;
  gap: 6px;
}

.notifications-summary strong {
  font-size: 30px;
}

.notification-list {
  display: grid;
  gap: 18px;
}

.notification-card {
  display: grid;
  gap: 14px;
  padding: 24px;
}

.notification-card--read {
  background: #fbfcfe;
}

.notification-card__meta,
.notification-card__title,
.notification-card footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.notification-card h2 {
  margin: 0;
  font-size: 20px;
}

.notification-card p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.8;
}

.notification-pill {
  display: inline-flex;
  align-items: center;
  min-height: 28px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(37, 99, 235, 0.12);
  color: #2563eb;
  font-size: 12px;
  font-weight: 700;
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 30px;
  border: 1px dashed var(--color-border);
  border-radius: 18px;
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
}

.state-card--error {
  border-color: rgba(181, 24, 34, 0.28);
  background: #fff8f8;
}

@media (max-width: 960px) {
  .notifications-head,
  .notifications-summary {
    grid-template-columns: 1fr;
  }

  .notifications-head,
  .notifications-actions,
  .notification-card__meta,
  .notification-card__title,
  .notification-card footer {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
