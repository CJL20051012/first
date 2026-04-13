<template>
  <div class="page-container page-shell user-center-view">
    <section v-if="userStore.userInfo" class="card user-hero">
      <span class="user-avatar">{{ userStore.userInfo.name.charAt(0) }}</span>
      <div class="user-copy">
        <span class="pill-badge">研究空间</span>
        <h1>{{ userStore.userInfo.name }}</h1>
        <p>注册时间：{{ userStore.userInfo.registerDate || '--' }}</p>
      </div>
      <div class="user-hero__aside">
        <span class="info-chip"><strong>{{ userStore.favoriteCount }}</strong> 观察池股票</span>
        <span class="info-chip"><strong>{{ userStore.historyCount }}</strong> 历史记录</span>
        <span class="info-chip"><strong>{{ reportStore.pagination.total }}</strong> 报告快照</span>
        <div class="account-action-row">
          <button class="ghost-btn account-action-btn switch-account-btn" type="button" @click="handleSwitchAccount">
            切换账户
          </button>
          <button class="soft-btn account-action-btn danger-btn logout-btn" type="button" @click="handleLogout">
            退出登录
          </button>
        </div>
      </div>
    </section>

    <section class="stats-grid">
      <article class="stats-card">
        <span>当前观察池</span>
        <strong>{{ userStore.favoriteCount }}</strong>
      </article>
      <article class="stats-card">
        <span>历史记录</span>
        <strong>{{ userStore.historyCount }}</strong>
      </article>
      <article class="stats-card">
        <span>研究报告</span>
        <strong>{{ reportStore.pagination.total }}</strong>
      </article>
      <article class="stats-card">
        <span>最近同步状态</span>
        <strong>{{ latestSyncState }}</strong>
      </article>
    </section>

    <section class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">观察池</h2>
          <p class="section-subtitle">给每只股票补上标签、备注和研究状态，形成轻量级研究池。</p>
        </div>
      </div>

      <div v-if="userStore.favoritesLoading" class="status-block">正在加载观察池...</div>
      <div v-else-if="userStore.favorites.length" class="favorites-grid">
        <article v-for="item in userStore.favorites" :key="item.code" class="favorite-card interactive-card">
          <div class="favorite-card__head">
            <div>
              <strong>{{ item.name }}</strong>
              <p>{{ formatStockSymbol(item.code) }}</p>
            </div>
            <span class="pill-badge">{{ researchStatusLabel(item.researchStatus) }}</span>
          </div>

          <label class="note-field">
            <span>标签</span>
            <input v-model="item.tags" class="surface-input" type="text" placeholder="如 高 ROE, 现金流稳健" />
          </label>

          <label class="note-field">
            <span>研究状态</span>
            <select v-model="item.researchStatus" class="surface-select">
              <option value="watching">持续观察</option>
              <option value="deep-dive">深度研究</option>
              <option value="archived">暂缓跟踪</option>
            </select>
          </label>

          <label class="note-field">
            <span>备注</span>
            <textarea v-model="item.note" class="surface-textarea" rows="3" placeholder="记录你的研究判断、估值观点或跟踪计划"></textarea>
          </label>

          <div class="favorite-actions">
            <button class="ghost-btn" type="button" @click="goToDetail(item.code)">查看详情</button>
            <button class="ghost-btn" type="button" @click="saveNote(item)">保存备注</button>
            <button class="soft-btn danger-btn" type="button" @click="handleRemoveFavorite(item.code)">
              移出观察池
            </button>
          </div>
        </article>
      </div>
      <div v-else class="empty-state-card">
        <strong>观察池还是空的</strong>
        <p>在筛选页或个股详情页点击“加入观察池”后，这里会成为你的长期研究入口。</p>
      </div>

      <div v-if="userStore.favoriteCount > userStore.favoritesPagination.size" class="pagination-bar">
        <button
          class="ghost-btn"
          type="button"
          :disabled="userStore.favoritesPagination.page <= 1"
          @click="changeFavoritePage(userStore.favoritesPagination.page - 1)"
        >
          上一页
        </button>
        <span>第 {{ userStore.favoritesPagination.page }} 页，共 {{ userStore.favoriteCount }} 条</span>
        <button
          class="ghost-btn"
          type="button"
          :disabled="userStore.favoritesPagination.page * userStore.favoritesPagination.size >= userStore.favoriteCount"
          @click="changeFavoritePage(userStore.favoritesPagination.page + 1)"
        >
          下一页
        </button>
      </div>
    </section>

    <section class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">报告快照</h2>
          <p class="section-subtitle">保存过的结构化研究报告会沉淀在这里，支持继续导出。</p>
        </div>
        <button class="ghost-btn" type="button" @click="router.push('/reports')">进入报告中心</button>
      </div>

      <div v-if="reportStore.reportsLoading" class="status-block">正在加载报告快照...</div>
      <div v-else-if="reportStore.reports.length" class="report-list">
        <article v-for="report in reportStore.reports" :key="report.id" class="report-row">
          <div>
            <strong>{{ report.stockName }}</strong>
            <p>{{ formatStockSymbol(report.stockCode) }} · {{ report.year }} 年</p>
          </div>
          <p class="report-row__summary">{{ report.summary }}</p>
          <div class="report-row__actions">
            <button class="ghost-btn" type="button" @click="goToDetail(report.stockCode)">查看股票</button>
            <button class="soft-btn" type="button" @click="exportSavedMarkdown(report)">导出 Markdown</button>
          </div>
        </article>
      </div>
      <div v-else class="empty-state-card">
        <strong>还没有保存的研究报告</strong>
        <p>个股详情页生成并保存研究报告后，这里会保留你的历史快照。</p>
      </div>
    </section>

    <section class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">历史查询</h2>
          <p class="section-subtitle">保留最近检索和访问过的公司，方便继续分析。</p>
        </div>
      </div>

      <div v-if="userStore.historyLoading" class="status-block">正在加载历史记录...</div>
      <div v-else-if="!historyData.length" class="empty-state-card">
        <strong>还没有历史记录</strong>
        <p>当你搜索或查看公司后，这里会自动保留最近的研究轨迹。</p>
      </div>
      <div v-else class="surface-table">
        <table>
          <thead>
            <tr>
              <th>查询时间</th>
              <th>股票名称</th>
              <th>股票代码</th>
              <th>关键词</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in historyData" :key="record.code + record.time + (record.keyword || '')">
              <td>{{ record.time }}</td>
              <td>{{ record.name }}</td>
              <td>{{ formatStockSymbol(record.code) }}</td>
              <td>{{ record.keyword || '--' }}</td>
              <td>
                <button class="ghost-btn history-btn" type="button" @click="goToDetail(record.code)">
                  查看详情
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="userStore.historyCount > userStore.historyPagination.size" class="pagination-bar">
        <button
          class="ghost-btn"
          type="button"
          :disabled="userStore.historyPagination.page <= 1"
          @click="changeHistoryPage(userStore.historyPagination.page - 1)"
        >
          上一页
        </button>
        <span>第 {{ userStore.historyPagination.page }} 页，共 {{ userStore.historyCount }} 条</span>
        <button
          class="ghost-btn"
          type="button"
          :disabled="userStore.historyPagination.page * userStore.historyPagination.size >= userStore.historyCount"
          @click="changeHistoryPage(userStore.historyPagination.page + 1)"
        >
          下一页
        </button>
      </div>
    </section>

    <section class="card sync-card">
      <div class="section-header">
        <div>
          <h2 class="section-title">最近同步状态</h2>
          <p class="section-subtitle">说明当前数据来自真实同步任务，并展示最近状态摘要。</p>
        </div>
        <button class="ghost-btn" type="button" @click="router.push('/system')">查看系统状态页</button>
      </div>

      <div v-if="systemStore.loading && !systemStore.snapshot" class="status-block">正在加载同步状态...</div>
      <div v-else-if="systemStore.snapshot" class="sync-summary">
        <span>数据源：{{ systemStore.snapshot.dataSource }}</span>
        <span>股票基础信息：{{ systemStore.snapshot.stockCount }}</span>
        <span>财报快照：{{ systemStore.snapshot.financialReportCount }}</span>
        <span>行情快照：{{ systemStore.snapshot.quoteSnapshotCount }}</span>
      </div>
      <div v-else class="empty-state-card">
        <strong>暂时还没拿到系统状态</strong>
        <p>你仍然可以继续浏览前台功能，后端同步状态稍后可在系统页查看。</p>
      </div>
    </section>

    <p v-if="userStore.userDataError" class="status-block error">{{ userStore.userDataError }}</p>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useResearchReportStore } from '@/stores/research-report.js'
import { useSystemStatusStore } from '@/stores/system-status.js'
import { useUserStore } from '@/stores/user.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'
import { formatStockSymbol } from '@/utils/format.js'

const router = useRouter()
const userStore = useUserStore()
const reportStore = useResearchReportStore()
const systemStore = useSystemStatusStore()
const historyData = computed(() => userStore.history)
const latestSyncState = computed(() => systemStore.tasks[0]?.state || '待同步')

function researchStatusLabel(status) {
  if (status === 'deep-dive') {
    return '深度研究'
  }
  if (status === 'archived') {
    return '暂缓跟踪'
  }
  return '持续观察'
}

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

async function handleRemoveFavorite(code) {
  try {
    await userStore.removeFavorite(code)
  } catch (error) {
    userStore.userDataError = error?.message || '移出观察池失败'
    notifyError(userStore.userDataError)
  }
}

async function saveNote(item) {
  try {
    await userStore.saveResearchNote({
      stockCode: item.code,
      tags: item.tags,
      note: item.note,
      researchStatus: item.researchStatus
    })
    notifySuccess('观察池备注已保存')
  } catch (error) {
    notifyError(error?.message || '观察池备注保存失败')
  }
}

function exportSavedMarkdown(report) {
  reportStore.exportMarkdown(null, {
    stockCode: report.stockCode,
    stockName: report.stockName,
    year: report.year,
    reportMarkdown: report.reportMarkdown
  })
}

function changeFavoritePage(page) {
  userStore.fetchFavorites({ page }).catch(() => {})
}

function changeHistoryPage(page) {
  userStore.fetchHistory({ page }).catch(() => {})
}

async function handleSwitchAccount() {
  userStore.logout()
  await router.push('/login')
  notifyInfo('已退出当前账号，请登录其他账户')
}

async function handleLogout() {
  userStore.logout()
  await router.push('/')
  notifyInfo('已退出登录')
}

onMounted(() => {
  userStore.refreshUserData()
  reportStore.fetchReports().catch(() => {})
  systemStore.fetchStatus().catch(() => {})
})
</script>

<style scoped>
.user-center-view {
  gap: 20px;
}

.user-hero {
  display: flex;
  align-items: center;
  gap: 16px;
  justify-content: space-between;
}

.user-avatar {
  width: 72px;
  height: 72px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 24px;
  background: linear-gradient(135deg, #2457f5, #7c3aed);
  color: #fff;
  font-size: 1.7rem;
  font-weight: 800;
}

.user-copy h1 {
  margin: 14px 0 6px;
  font-size: 2rem;
}

.user-copy p,
.favorite-card p,
.report-row p {
  color: var(--color-text-secondary);
}

.user-hero__aside,
.account-action-row,
.favorite-actions,
.report-row__actions,
.sync-summary,
.pagination-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.user-hero__aside {
  justify-content: flex-end;
}

.account-action-row {
  justify-content: flex-end;
}

.account-action-btn {
  min-height: 40px;
  padding: 0 16px;
  border-radius: 14px;
}

.favorites-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 14px;
}

.favorite-card {
  display: grid;
  gap: 14px;
}

.favorite-card__head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.note-field {
  display: grid;
  gap: 8px;
}

.note-field span {
  color: var(--color-text-secondary);
  font-size: 0.88rem;
  font-weight: 700;
}

.surface-textarea {
  width: 100%;
  min-height: 96px;
  padding: 12px 14px;
  border: 1px solid var(--color-border-light);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.72);
}

.report-list {
  display: grid;
  gap: 14px;
}

.report-row {
  display: grid;
  gap: 10px;
  padding: 16px 0;
  border-bottom: 1px solid var(--color-border-light);
}

.report-row:last-child {
  border-bottom: none;
}

.report-row__summary {
  line-height: 1.8;
}

.sync-card {
  display: grid;
  gap: 16px;
}

.sync-summary {
  color: var(--color-text-secondary);
}

.pagination-bar {
  justify-content: space-between;
  margin-top: 18px;
}

.danger-btn {
  color: var(--color-up);
}

.history-btn {
  min-height: 38px;
}

@media (max-width: 768px) {
  .user-hero {
    align-items: flex-start;
    flex-direction: column;
  }

  .user-hero__aside,
  .account-action-row,
  .pagination-bar {
    justify-content: flex-start;
  }
}
</style>
