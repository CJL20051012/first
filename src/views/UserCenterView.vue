<template>
  <main class="page page--wide layout-with-sidebar user-view">
    <WorkspaceSidebar>
      <div class="workspace-section">
        <div class="workspace-section__head">
          <div>
            <p class="workspace-section__eyebrow">User Hub</p>
            <strong>个人研究台</strong>
          </div>
          <span class="workspace-section__badge">{{ draftWorks.length ? '草稿持续同步' : '等待新建草稿' }}</span>
        </div>

        <div class="workspace-metrics">
          <article class="workspace-metric">
            <strong>{{ userStore.favoriteCount }}</strong>
            <span>自选标的</span>
          </article>
          <article class="workspace-metric">
            <strong>{{ timeline.length }}</strong>
            <span>研究动态</span>
          </article>
        </div>

        <ul class="workspace-list">
          <li>
            <strong>最近关注</strong>
            <span>{{ latestFavoriteLabel }}</span>
          </li>
          <li>
            <strong>最新草稿</strong>
            <span>{{ latestDraftLabel }}</span>
          </li>
          <li>
            <strong>最新动态</strong>
            <span>{{ latestActivityLabel }}</span>
          </li>
        </ul>
      </div>
    </WorkspaceSidebar>

    <section>
      <header class="user-head">
        <div>
          <h1>欢迎回来，{{ userName }}</h1>
          <p>{{ workspaceSummary }}</p>
        </div>
        <div class="user-actions">
          <button class="btn btn-ghost" type="button" :disabled="importLoading" @click="triggerImport">
            {{ importLoading ? '导入中...' : '导入自选' }}
          </button>
          <button class="btn btn-primary" type="button" @click="createResearchDraft">新建草稿</button>
          <input ref="fileInput" class="visually-hidden" type="file" accept=".csv" @change="handleImport" />
        </div>
      </header>

      <section v-if="importResult" class="card card-pad import-feedback">
        <strong>导入完成</strong>
        <p>
          共 {{ importResult.total }} 条，成功 {{ importResult.success }} 条，跳过 {{ importResult.skipped }} 条，
          失败 {{ importResult.errors.length }} 条。
        </p>
      </section>

      <section class="dashboard-grid">
        <article class="card card-pad dashboard-panel">
          <div class="panel-title">
            <h2 class="section-title">我的自选</h2>
            <button class="panel-link" type="button" @click="openFavoritePanel">查看全部</button>
          </div>

          <div v-if="userStore.favoritesLoading" class="loading-state">正在同步自选列表...</div>
          <div v-else-if="!hasUserSession" class="state-card">
            <strong>登录后可同步自选</strong>
            <p>登录后会从后端同步收藏标的、浏览记录和研报草稿。</p>
          </div>
          <div v-else-if="!favoriteRows.length" class="state-card">
            <strong>暂无自选股票</strong>
            <p>从搜索页、详情页或选股器中添加关注后，这里会自动更新。</p>
          </div>
          <div v-else class="favorite-list dashboard-panel__scroll">
            <article v-for="stock in favoriteRows" :key="stock.code" class="favorite-row">
              <RouterLink class="favorite-main" :to="`/stock/${stock.code}`">
                <span class="ticker">{{ stock.short }}</span>
                <span>
                  <strong>{{ stock.name }}</strong>
                  <small>{{ stock.code }} · {{ stock.industry || '--' }}</small>
                </span>
              </RouterLink>
              <strong>{{ stock.price }}</strong>
              <em :class="stock.change == null || stock.change >= 0 ? 'text-success' : 'text-danger'">
                {{ formatChange(stock.change) }}
              </em>
              <button class="btn btn-ghost favorite-remove" type="button" @click="removeFavoriteItem(stock.code)">
                移除
              </button>
            </article>

            <div v-if="favoriteTotalPages > 1" class="favorite-pagination">
              <button
                class="btn btn-muted"
                type="button"
                :disabled="userStore.favoritesPagination.page <= 1"
                @click="changeFavoritePage(userStore.favoritesPagination.page - 1)"
              >
                上一页
              </button>
              <span>{{ userStore.favoritesPagination.page }} / {{ favoriteTotalPages }}</span>
              <button
                class="btn btn-muted"
                type="button"
                :disabled="userStore.favoritesPagination.page >= favoriteTotalPages"
                @click="changeFavoritePage(userStore.favoritesPagination.page + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </article>

        <article class="card card-pad dashboard-panel">
          <div class="panel-title">
            <h2 class="section-title">研究动态</h2>
            <RouterLink to="/reports">查看研报</RouterLink>
          </div>

          <div v-if="userStore.historyLoading" class="loading-state">正在同步研究动态...</div>
          <div v-else-if="!hasUserSession" class="state-card">
            <strong>登录后可查看动态</strong>
            <p>搜索、详情浏览和研报操作会在这里形成时间线记录。</p>
          </div>
          <div v-else-if="!timeline.length" class="state-card">
            <strong>暂无研究动态</strong>
            <p>开始搜索、查看个股或保存研报后，这里会自动记录最新动作。</p>
          </div>
          <div v-else class="timeline-list dashboard-panel__scroll">
            <div v-for="item in timeline" :key="item.time + item.text" class="timeline-row">
              <span></span>
              <div>
                <time>{{ item.time }}</time>
                <p>{{ item.text }}</p>
                <small>{{ item.meta }}</small>
              </div>
            </div>
          </div>
        </article>
      </section>

      <section class="recent-work">
        <div class="panel-title panel-title--top">
          <div>
            <h2 class="section-title">近期研究内容</h2>
            <p class="section-hint">{{ workListNotice }}</p>
          </div>
          <div class="work-filter-group">
            <button
              class="btn"
              :class="workFilter === 'latest' ? 'btn-primary' : 'btn-muted'"
              type="button"
              @click="setWorkFilter('latest')"
            >
              已完成
            </button>
            <button
              class="btn"
              :class="workFilter === 'draft' ? 'btn-primary' : 'btn-muted'"
              type="button"
              @click="setWorkFilter('draft')"
            >
              草稿
            </button>
          </div>
        </div>

        <div v-if="activeWorkLoading" class="state-card">
          <strong>数据同步中</strong>
          <p>正在加载当前筛选下的研究内容。</p>
        </div>
        <div v-else-if="activeWorkError && !pagedWorks.length" class="state-card state-card--error">
          <strong>加载失败</strong>
          <p>{{ activeWorkError }}</p>
        </div>
        <div v-else-if="!pagedWorks.length" class="state-card">
          <strong>{{ workFilter === 'draft' ? '暂无草稿' : '暂无已完成研报' }}</strong>
          <p>{{ emptyWorkMessage }}</p>
        </div>
        <div v-else class="work-grid">
          <article v-for="work in pagedWorks" :key="`${work.type}-${work.id}`" class="work-card card">
            <div class="work-visual" :class="work.tone">
              <img
                v-if="getReportShowcase(work.stockCode)?.image"
                :src="getReportShowcase(work.stockCode).image"
                :alt="work.stockCode"
                class="work-visual__img"
              >
              <span v-else>{{ work.stockCode || 'RESEARCH' }}</span>
            </div>
            <div class="work-card__header">
              <h3>{{ work.title }}</h3>
              <span class="work-pill" :class="work.statusClass">{{ work.statusLabel }}</span>
            </div>
            <p class="work-summary">{{ work.summary }}</p>
            <footer>
              <div>
                <strong>{{ work.categoryLabel }}</strong>
                <span>{{ work.meta }}</span>
              </div>
              <div v-if="work.type === 'draft'" class="work-actions">
                <button class="btn btn-muted" type="button" @click="openDraftEditor(work.id)">编辑</button>
                <button class="btn btn-ghost" type="button" @click="removeDraft(work.id)">删除</button>
              </div>
              <RouterLink v-else class="btn btn-ghost" :to="`/reports?id=${work.id}`">查看</RouterLink>
            </footer>
          </article>
        </div>

        <div v-if="totalWorkPages > 1" class="work-pagination">
          <button class="btn btn-muted" type="button" :disabled="currentWorkPage <= 1" @click="changeWorkPage(currentWorkPage - 1)">
            上一页
          </button>
          <span>{{ currentWorkPage }} / {{ totalWorkPages }}</span>
          <button class="btn btn-muted" type="button" :disabled="currentWorkPage >= totalWorkPages" @click="changeWorkPage(currentWorkPage + 1)">
            下一页
          </button>
        </div>
      </section>
    </section>

    <div v-if="favoritePanelOpen" class="favorite-dialog">
      <div class="favorite-dialog__backdrop" @click="closeFavoritePanel"></div>
      <div class="favorite-dialog__panel card">
        <header class="favorite-dialog__head">
          <div>
            <h2>我的自选全览</h2>
            <p>这里保留可弹性展开的管理窗口，支持翻页查看和直接移除自选。</p>
          </div>
          <button class="btn btn-ghost" type="button" @click="closeFavoritePanel">关闭</button>
        </header>

        <div class="favorite-dialog__body">
          <div v-if="userStore.favoritesLoading" class="loading-state">正在同步自选列表...</div>
          <div v-else-if="!favoriteRows.length" class="state-card">
            <strong>暂无自选股票</strong>
            <p>从搜索页、详情页或选股器中添加关注后，这里会自动更新。</p>
          </div>
          <div v-else class="favorite-list favorite-list--dialog">
            <article v-for="stock in favoriteRows" :key="`dialog-${stock.code}`" class="favorite-row">
              <RouterLink class="favorite-main" :to="`/stock/${stock.code}`">
                <span class="ticker">{{ stock.short }}</span>
                <span>
                  <strong>{{ stock.name }}</strong>
                  <small>{{ stock.code }} · {{ stock.industry || '--' }}</small>
                </span>
              </RouterLink>
              <strong>{{ stock.price }}</strong>
              <em :class="stock.change == null || stock.change >= 0 ? 'text-success' : 'text-danger'">
                {{ formatChange(stock.change) }}
              </em>
              <button class="btn btn-ghost favorite-remove" type="button" @click="removeFavoriteItem(stock.code)">
                移除
              </button>
            </article>

            <div v-if="favoriteTotalPages > 1" class="favorite-pagination">
              <button
                class="btn btn-muted"
                type="button"
                :disabled="userStore.favoritesPagination.page <= 1"
                @click="changeFavoritePage(userStore.favoritesPagination.page - 1)"
              >
                上一页
              </button>
              <span>{{ userStore.favoritesPagination.page }} / {{ favoriteTotalPages }}</span>
              <button
                class="btn btn-muted"
                type="button"
                :disabled="userStore.favoritesPagination.page >= favoriteTotalPages"
                @click="changeFavoritePage(userStore.favoritesPagination.page + 1)"
              >
                下一页
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="draftEditorOpen" class="draft-dialog">
      <div class="draft-dialog__backdrop" @click="closeDraftEditor"></div>
      <div class="draft-dialog__panel card">
        <header class="draft-dialog__head">
          <div>
            <h2>{{ draftForm.id ? '编辑草稿' : '新建草稿' }}</h2>
            <p>支持补充标题、标的代码和正文内容，保存后会立即同步到列表。</p>
          </div>
          <button class="btn btn-ghost" type="button" @click="closeDraftEditor">关闭</button>
        </header>

        <div class="draft-dialog__body">
          <label>
            <span>标题</span>
            <input v-model.trim="draftForm.title" class="field" type="text" placeholder="输入草稿标题" />
          </label>
          <label>
            <span>股票代码</span>
            <input v-model.trim="draftForm.stockCode" class="field" type="text" maxlength="6" placeholder="如 600519" />
          </label>
          <label>
            <span>正文</span>
            <textarea v-model.trim="draftForm.content" class="field" rows="12" placeholder="补充你的研究框架、假设、跟踪要点和风险提示"></textarea>
          </label>
        </div>

        <footer class="draft-dialog__foot">
          <button class="btn btn-muted" type="button" :disabled="draftSaving" @click="saveDraftEditor">
            {{ draftSaving ? '保存中...' : '保存草稿' }}
          </button>
          <button
            v-if="draftForm.id"
            class="btn btn-ghost"
            type="button"
            :disabled="draftSaving || draftDeleting"
            @click="removeDraft(draftForm.id)"
          >
            {{ draftDeleting ? '删除中...' : '删除草稿' }}
          </button>
        </footer>
      </div>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import WorkspaceSidebar from '@/components/WorkspaceSidebar.vue'
import {
  createResearchDraft as createResearchDraftRequest,
  deleteResearchDraft,
  getResearchDraft,
  getResearchDrafts,
  getResearchReports,
  updateResearchDraft
} from '@/api/research.js'
import { importUserData } from '@/api/user.js'
import { useUserStore } from '@/stores/user.js'
import { formatDateTime } from '@/utils/format.js'
import { notifyError, notifySuccess } from '@/utils/notify.js'
import { getReportShowcase } from '@/constants/report-showcase.js'

const WORKS_PER_PAGE = 4

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const fileInput = ref(null)
const workFilter = ref('latest')
const currentWorkPage = ref(1)
const researchDrafts = ref([])
const researchReports = ref([])
const draftLoading = ref(false)
const draftError = ref('')
const reportLoading = ref(false)
const reportError = ref('')
const importLoading = ref(false)
const importResult = ref(null)
const favoritePanelOpen = ref(false)
const draftEditorOpen = ref(false)
const draftSaving = ref(false)
const draftDeleting = ref(false)
const draftForm = reactive({
  id: null,
  title: '',
  stockCode: '',
  content: '',
  source: 'manual'
})

const hasUserSession = computed(() => userStore.isLoggedIn || Boolean(userStore.userInfo))
const userName = computed(() => userStore.userInfo?.name || (hasUserSession.value ? '研究员' : '未登录用户'))
const favoriteRows = computed(() => {
  return (Array.isArray(userStore.favorites) ? userStore.favorites : []).map((stock) => ({
    ...stock,
    short: stock.short || stock.name?.slice(0, 2) || stock.code?.slice(0, 2) || '--',
    price: formatDisplayPrice(stock.price),
    change: Number.isFinite(Number(stock.change)) ? Number(stock.change) : null
  }))
})
const favoriteTotalPages = computed(() => {
  const total = Number(userStore.favoritesPagination.total || 0)
  const size = Number(userStore.favoritesPagination.size || 20)
  return Math.max(1, Math.ceil(total / size))
})
const timeline = computed(() => {
  return (Array.isArray(userStore.history) ? userStore.history : []).map((item) => ({
    time: item.time || item.createTime || '--',
    text: item.keyword
      ? `搜索了“${item.keyword}”相关内容`
      : `查看了 ${item.name || item.code || '一条研究记录'}`,
    meta: item.code ? `相关标的：${item.code}` : ''
  }))
})
const draftWorks = computed(() => {
  return researchDrafts.value
    .map((draft) => mapDraftToWorkCard(draft))
    .sort((left, right) => right.sortTime - left.sortTime)
})
const reportWorks = computed(() => {
  return researchReports.value
    .map((report) => mapReportToWorkCard(report))
    .sort((left, right) => right.sortTime - left.sortTime)
})
const latestFavoriteLabel = computed(() => {
  if (!favoriteRows.value.length) {
    return '还没有同步中的重点标的'
  }

  return `${favoriteRows.value[0].name} · 最新价 ${favoriteRows.value[0].price}`
})
const latestDraftLabel = computed(() => {
  if (!draftWorks.value.length) {
    return '当前没有保存草稿'
  }

  return `${draftWorks.value[0].title} · ${draftWorks.value[0].meta}`
})
const latestActivityLabel = computed(() => {
  return timeline.value.length ? timeline.value[0].text : '最近还没有新的研究动作'
})
const filteredWorks = computed(() => (workFilter.value === 'draft' ? draftWorks.value : reportWorks.value))
const totalWorkPages = computed(() => Math.max(1, Math.ceil(filteredWorks.value.length / WORKS_PER_PAGE)))
const pagedWorks = computed(() => {
  const start = (currentWorkPage.value - 1) * WORKS_PER_PAGE
  return filteredWorks.value.slice(start, start + WORKS_PER_PAGE)
})
const activeWorkLoading = computed(() => (workFilter.value === 'draft' ? draftLoading.value : reportLoading.value))
const activeWorkError = computed(() => (workFilter.value === 'draft' ? draftError.value : reportError.value))
const emptyWorkMessage = computed(() => {
  return workFilter.value === 'draft'
    ? '创建一份研究草稿后，可以在这里继续编辑、删除和同步。'
    : '保存一份研究报告快照后，可以在这里查看最近完成的内容。'
})
const workspaceSummary = computed(() => {
  if (!hasUserSession.value) {
    return '登录后将同步自选股、浏览记录和研报草稿。'
  }

  return `已同步 ${userStore.favoriteCount} 只自选股、${timeline.value.length} 条研究动态、${draftWorks.value.length} 份草稿和 ${reportWorks.value.length} 份已完成研报。`
})
const workListNotice = computed(() => {
  if (workFilter.value === 'draft') {
    return draftWorks.value.length ? `当前共 ${draftWorks.value.length} 份草稿，可直接继续编辑。` : '这里只显示仍在进行中的研究草稿。'
  }

  return reportWorks.value.length ? `当前共 ${reportWorks.value.length} 份已完成研报。` : '这里只显示已保存的研究报告快照。'
})

function toTimestamp(value) {
  const timestamp = new Date(value || 0).getTime()
  return Number.isFinite(timestamp) ? timestamp : 0
}

function trimSummary(text, maxLength = 72) {
  const normalized = String(text || '').replace(/\s+/g, ' ').trim()
  if (!normalized) {
    return ''
  }
  return normalized.length > maxLength ? `${normalized.slice(0, maxLength)}...` : normalized
}

function extractDraftSummary(draft = {}, maxLength = 82) {
  const source = String(draft.source || '').trim()
  const normalizedContent = String(draft.content || '')
    .replace(/^#+\s*/gm, '')
    .replace(/\|/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()

  if (source === 'compare') {
    return (
      trimSummary(normalizedContent, maxLength) ||
      '已同步一份财务对比报告草稿，可继续补充结论、指标和后续跟踪重点。'
    )
  }

  return (
    trimSummary(normalizedContent, maxLength) ||
    '已创建研究框架，可继续补充核心观点、财务拆解与风险提示。'
  )
}

function resolveDraftTone(stockCode = '', source = 'manual') {
  if (source === 'compare') {
    return 'work-visual--compare'
  }
  if (String(stockCode).startsWith('6')) {
    return 'work-visual--market'
  }
  if (String(stockCode).startsWith('0')) {
    return 'work-visual--paper'
  }
  return 'work-visual--city'
}

function mapDraftToWorkCard(draft = {}) {
  const isCompareDraft = draft.source === 'compare'

  return {
    id: draft.id,
    type: 'draft',
    title: String(draft.title || '未命名研究草稿').trim() || '未命名研究草稿',
    stockCode: draft.stockCode || '',
    summary: extractDraftSummary(draft, 80),
    meta: [formatDateTime(draft.updateTime || draft.createTime), draft.stockCode, '草稿'].filter(Boolean).join(' · '),
    categoryLabel: isCompareDraft ? '财务对比草稿' : '研究草稿',
    statusLabel: isCompareDraft ? '对比已同步' : '草稿进行中',
    statusClass: 'work-pill--draft',
    tone: resolveDraftTone(draft.stockCode, draft.source),
    sortTime: toTimestamp(draft.updateTime || draft.createTime)
  }
}

function mapReportToWorkCard(report = {}) {
  return {
    id: report.id,
    type: 'report',
    title: `${report.stockName || report.stockCode || '研究标的'} ${report.year || ''} 年研究报告`.trim(),
    stockCode: report.stockCode || '',
    summary: trimSummary(report.summary, 82) || '该报告已完成同步，可进入研报中心查看完整内容。',
    meta: [formatDateTime(report.updateTime || report.createTime), report.stockCode, report.year ? `${report.year} 年` : ''].filter(Boolean).join(' · '),
    categoryLabel: '已完成报告',
    statusLabel: '已完成',
    statusClass: 'work-pill--completed',
    tone: resolveDraftTone(report.stockCode),
    sortTime: toTimestamp(report.updateTime || report.createTime)
  }
}

function setWorkFilter(filter) {
  workFilter.value = filter
  currentWorkPage.value = 1
}

function changeWorkPage(page) {
  if (page < 1 || page > totalWorkPages.value || page === currentWorkPage.value) {
    return
  }

  currentWorkPage.value = page
}

function changeFavoritePage(page) {
  if (page < 1 || page > favoriteTotalPages.value) {
    return
  }

  userStore.fetchFavorites({
    page,
    size: userStore.favoritesPagination.size,
    force: true
  }).catch(() => {})
}

function openFavoritePanel() {
  favoritePanelOpen.value = true
}

function closeFavoritePanel() {
  favoritePanelOpen.value = false
}

function resetDraftForm() {
  draftForm.id = null
  draftForm.title = ''
  draftForm.stockCode = ''
  draftForm.content = ''
  draftForm.source = 'manual'
}

function fillDraftForm(draft = {}) {
  draftForm.id = draft.id || null
  draftForm.title = draft.title || ''
  draftForm.stockCode = draft.stockCode || ''
  draftForm.content = draft.content || ''
  draftForm.source = draft.source || 'manual'
}

function closeDraftEditor() {
  draftEditorOpen.value = false
  resetDraftForm()
}

async function handleDraftRouteQuery() {
  const draftId = Number(route.query.draftId)
  if (!Number.isFinite(draftId) || draftId <= 0 || !hasUserSession.value) {
    return
  }

  if (route.query.work === 'draft') {
    setWorkFilter('draft')
  }

  await openDraftEditor(draftId)

  const nextQuery = { ...route.query }
  delete nextQuery.draftId
  delete nextQuery.work
  router.replace({ query: nextQuery }).catch(() => {})
}

async function openDraftEditor(id) {
  try {
    const draft = await getResearchDraft(id)
    fillDraftForm(draft)
    draftEditorOpen.value = true
  } catch (error) {
    notifyError(error?.message || '草稿加载失败')
  }
}

async function saveDraftEditor() {
  if (draftSaving.value) {
    return
  }

  draftSaving.value = true
  try {
    await updateResearchDraft(draftForm.id, {
      title: draftForm.title,
      stockCode: draftForm.stockCode,
      content: draftForm.content,
      source: draftForm.source || 'manual'
    })
    await loadResearchDrafts()
    draftEditorOpen.value = false
    notifySuccess('草稿已保存')
  } catch (error) {
    notifyError(error?.message || '草稿保存失败')
  } finally {
    draftSaving.value = false
  }
}

async function removeDraft(id) {
  if (!id || draftDeleting.value) {
    return
  }

  draftDeleting.value = true
  try {
    await deleteResearchDraft(id)
    await loadResearchDrafts()
    if (draftForm.id === id) {
      closeDraftEditor()
    }
    notifySuccess('草稿已删除')
  } catch (error) {
    notifyError(error?.message || '草稿删除失败')
  } finally {
    draftDeleting.value = false
  }
}

async function removeFavoriteItem(code) {
  try {
    await userStore.removeFavorite(code)
    notifySuccess('已从自选列表移除')
  } catch (error) {
    notifyError(error?.message || '移除自选失败')
  }
}

async function loadResearchDrafts() {
  if (!hasUserSession.value) {
    researchDrafts.value = []
    draftError.value = ''
    return
  }

  draftLoading.value = true
  draftError.value = ''

  try {
    const pageResult = await getResearchDrafts({ page: 1, size: 20 })
    researchDrafts.value = Array.isArray(pageResult?.records) ? pageResult.records : []
  } catch (error) {
    researchDrafts.value = []
    draftError.value = error?.message || '草稿同步失败'
  } finally {
    draftLoading.value = false
  }
}

async function loadResearchReports() {
  if (!hasUserSession.value) {
    researchReports.value = []
    reportError.value = ''
    return
  }

  reportLoading.value = true
  reportError.value = ''

  try {
    const pageResult = await getResearchReports({ page: 1, size: 20, sort: 'latest' })
    researchReports.value = Array.isArray(pageResult?.records) ? pageResult.records : []
  } catch (error) {
    researchReports.value = []
    reportError.value = error?.message || '已完成研报同步失败'
  } finally {
    reportLoading.value = false
  }
}

async function createResearchDraft() {
  try {
    const draft = await createResearchDraftRequest({
      title: `新建研究草稿 ${new Date().toLocaleDateString('zh-CN')}`,
      stockCode: '',
      content: '',
      source: 'manual'
    })
    await loadResearchDrafts()
    setWorkFilter('draft')
    fillDraftForm(draft)
    draftEditorOpen.value = true
    notifySuccess('草稿已创建')
  } catch (error) {
    notifyError(error?.message || '草稿创建失败')
  }
}

function triggerImport() {
  if (importLoading.value) {
    return
  }

  fileInput.value?.click()
}

async function handleImport(event) {
  const file = event.target.files?.[0]
  if (!file) {
    return
  }

  importLoading.value = true
  try {
    importResult.value = await importUserData(file, 'favorites')
    await userStore.refreshUserData()
    notifySuccess('导入完成')
  } catch (error) {
    notifyError(error?.message || '导入失败')
  } finally {
    importLoading.value = false
    event.target.value = ''
  }
}

function formatChange(value) {
  if (value == null) {
    return '--'
  }

  const numeric = Number(value)
  return Number.isFinite(numeric) ? `${numeric >= 0 ? '+' : ''}${numeric.toFixed(2)}%` : '--'
}

function formatDisplayPrice(value) {
  if (value == null || value === '') {
    return '--'
  }

  const numeric = Number(value)
  return Number.isFinite(numeric)
    ? numeric.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
    : String(value)
}

watch(
  () => filteredWorks.value.length,
  () => {
    if (currentWorkPage.value > totalWorkPages.value) {
      currentWorkPage.value = totalWorkPages.value
    }
  }
)

watch(
  () => route.query.draftId,
  () => {
    handleDraftRouteQuery().catch(() => {})
  },
  { immediate: true }
)

onMounted(() => {
  userStore.refreshUserData().catch(() => {})
  loadResearchDrafts().catch(() => {})
  loadResearchReports().catch(() => {})
})
</script>

<style scoped>
.user-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
}

.user-head h1 {
  margin: 0 0 8px;
  font-size: 34px;
}

.user-head p {
  margin: 0;
  color: var(--color-text-secondary);
  font-size: 16px;
}

.user-actions {
  display: flex;
  gap: 14px;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  clip: rect(0 0 0 0);
}

.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
  align-items: stretch;
}

.user-view {
  --dashboard-panel-height: clamp(380px, 50vh, 480px);
}

.dashboard-panel {
  display: flex;
  flex-direction: column;
  height: var(--dashboard-panel-height);
  min-height: 0;
  overflow: hidden;
}

.panel-title {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: center;
}

.panel-link {
  border: 0;
  background: transparent;
  padding: 0;
  color: var(--color-primary);
  font-weight: 700;
  cursor: pointer;
}

.panel-title--top {
  align-items: flex-start;
}

.section-title {
  margin: 0;
  font-size: 18px;
}

.section-hint {
  margin: 8px 0 0;
  color: var(--color-text-secondary);
}

.dashboard-panel__scroll {
  margin-top: 18px;
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding-right: 8px;
  scrollbar-gutter: stable;
}

.dashboard-panel__scroll::-webkit-scrollbar {
  width: 8px;
}

.dashboard-panel__scroll::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(96, 112, 134, 0.28);
}

.favorite-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto auto;
  gap: 18px;
  align-items: center;
  padding: 15px 18px;
  border-radius: 18px;
  background: #f3f5f8;
  border: 1px solid rgba(192, 199, 211, 0.22);
}

.favorite-row + .favorite-row {
  margin-top: 12px;
}

.favorite-main {
  min-width: 0;
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr);
  gap: 16px;
  align-items: center;
}

.ticker {
  width: 44px;
  height: 44px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  background: #fff;
  color: var(--color-primary);
  font-weight: 800;
}

.favorite-main small {
  display: block;
  margin-top: 4px;
  color: var(--color-text-secondary);
}

.favorite-remove {
  min-width: 72px;
}

.favorite-pagination {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
  align-items: center;
}

.timeline-row {
  display: grid;
  grid-template-columns: 14px minmax(0, 1fr);
  gap: 18px;
  padding: 18px 0;
}

.timeline-row > span {
  width: 10px;
  height: 10px;
  margin-top: 5px;
  border-radius: 50%;
  background: var(--color-primary);
  box-shadow: 0 0 0 6px rgba(0, 94, 161, 0.08);
}

.timeline-row time,
.timeline-row small {
  color: var(--color-text-secondary);
}

.timeline-row p {
  margin: 6px 0;
  line-height: 1.6;
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 26px;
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

.loading-state {
  padding: 18px 0;
  color: var(--color-text-secondary);
}

.recent-work {
  margin-top: 28px;
}

.work-filter-group {
  display: flex;
  gap: 10px;
}

.work-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  margin-top: 20px;
}

.work-card {
  display: grid;
  grid-template-rows: auto auto 1fr auto;
  gap: 0;
  padding: 18px;
}

.work-visual {
  height: 128px;
  display: flex;
  align-items: end;
  padding: 16px;
  margin-bottom: 18px;
  border-radius: 18px;
  background: linear-gradient(135deg, #dceef3, #6e8794);
  overflow: hidden;
  position: relative;
}

.work-visual__img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 18px;
}

.work-visual--market {
  background: linear-gradient(135deg, #e5f4ff, #8fb8d1);
}

.work-visual--city {
  background: linear-gradient(135deg, #f4fbff, #b7d7de);
}

.work-visual--paper {
  background: linear-gradient(135deg, #ffffff, #d7dde2);
}

.work-visual--compare {
  background: linear-gradient(135deg, #edf4ff, #86a9d8);
}

.work-visual span {
  display: inline-flex;
  align-items: center;
  min-height: 30px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.82);
  color: var(--color-text-primary);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.1em;
}

.work-card__header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  align-items: start;
  margin-bottom: 10px;
}

.work-card h3 {
  margin: 0;
  font-size: 16px;
  line-height: 1.5;
}

.work-summary {
  margin: 0;
  min-height: 88px;
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.work-card footer {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: end;
  margin-top: 18px;
  color: var(--color-text-secondary);
}

.work-card footer strong {
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-primary);
}

.work-pill {
  display: inline-flex;
  align-items: center;
  min-height: 28px;
  padding: 0 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.work-pill--completed {
  background: rgba(47, 157, 98, 0.12);
  color: var(--color-success);
}

.work-pill--draft {
  background: rgba(0, 94, 161, 0.12);
  color: var(--color-primary);
}

.work-actions {
  display: flex;
  gap: 8px;
}

.work-pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  margin-top: 24px;
}

.favorite-dialog,
.draft-dialog {
  position: fixed;
  inset: 0;
  z-index: 90;
  display: grid;
  place-items: center;
}

.favorite-dialog__backdrop,
.draft-dialog__backdrop {
  position: absolute;
  inset: 0;
  background: rgba(15, 23, 42, 0.42);
}

.favorite-dialog__panel,
.draft-dialog__panel {
  position: relative;
  z-index: 1;
  width: min(760px, calc(100vw - 32px));
  max-height: calc(100vh - 48px);
  display: grid;
  grid-template-rows: auto 1fr auto;
  overflow: hidden;
}

.favorite-dialog__head,
.draft-dialog__head,
.draft-dialog__foot {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 24px;
  border-bottom: 1px solid var(--color-border-light);
}

.favorite-dialog__head h2 {
  margin: 0 0 8px;
}

.favorite-dialog__head p {
  margin: 0;
  color: var(--color-text-secondary);
}

.favorite-dialog__body {
  padding: 24px;
  overflow: auto;
}

.favorite-list--dialog {
  margin-top: 0;
}

.draft-dialog__head h2 {
  margin: 0 0 8px;
}

.draft-dialog__head p {
  margin: 0;
  color: var(--color-text-secondary);
}

.draft-dialog__body {
  display: grid;
  gap: 16px;
  padding: 24px;
  overflow: auto;
}

.draft-dialog__body label {
  display: grid;
  gap: 8px;
}

.field {
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  padding: 12px 14px;
  background: #fff;
  color: var(--color-text-primary);
}

.draft-dialog__body textarea.field {
  min-height: 220px;
  resize: vertical;
}

.draft-dialog__foot {
  border-top: 1px solid var(--color-border-light);
  border-bottom: 0;
}

@media (max-width: 1360px) {
  .work-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1080px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .user-head,
  .user-actions,
  .work-card__header,
  .work-card footer,
  .favorite-dialog__head,
  .draft-dialog__head,
  .draft-dialog__foot {
    flex-direction: column;
  }

  .favorite-row,
  .work-grid {
    grid-template-columns: 1fr;
  }

  .dashboard-panel {
    height: auto;
  }

  .dashboard-panel__scroll {
    flex: none;
    overflow: visible;
    padding-right: 0;
  }
}
</style>
