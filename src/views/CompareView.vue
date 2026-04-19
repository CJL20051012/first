<template>
  <main class="page page--wide layout-with-sidebar compare-view">
    <WorkspaceSidebar>
      <div class="workspace-section compare-sidebar-card">
        <div class="workspace-section__head">
          <div>
            <p class="workspace-section__eyebrow">Compare Workspace</p>
            <strong>本次对比焦点</strong>
          </div>
          <span
            :class="[
              'compare-sidebar__badge',
              compareStore.aiMeta.fallback
                ? 'compare-sidebar__badge--fallback'
                : 'compare-sidebar__badge--live'
            ]"
          >
            {{ aiProviderLabel }}
          </span>
        </div>

        <div class="compare-sidebar__pair-grid">
          <article class="compare-sidebar__target compare-sidebar__target--a">
            <span>公司 A</span>
            <strong>{{ companyAName }}</strong>
            <small>{{ compareStore.companyA?.code || '--' }}</small>
          </article>
          <article class="compare-sidebar__target compare-sidebar__target--b">
            <span>公司 B</span>
            <strong>{{ companyBName }}</strong>
            <small>{{ compareStore.companyB?.code || '--' }}</small>
          </article>
        </div>

        <div class="workspace-metrics">
          <article class="workspace-metric">
            <strong>{{ compareStore.selectedYear }}</strong>
            <span>报告年度</span>
          </article>
          <article class="workspace-metric">
            <strong>{{ compareModuleState }}</strong>
            <span>模块就绪</span>
          </article>
        </div>

        <ul class="workspace-list">
          <li>
            <strong>AI 来源</strong>
            <span>{{ aiStatusText }}</span>
          </li>
          <li>
            <strong>行业基准</strong>
            <span>{{ benchmarkName }}</span>
          </li>
          <li>
            <strong>工作建议</strong>
            <span>{{ sidebarGuidance }}</span>
          </li>
        </ul>

        <ul class="workspace-chip-list">
          <li>{{ companyAName }}</li>
          <li>{{ companyBName }}</li>
          <li>{{ compareStore.selectedYear }} FY</li>
        </ul>
      </div>
    </WorkspaceSidebar>

    <section>
      <header class="compare-head">
        <div>
          <h1>多维财务对比报告</h1>
          <p>{{ compareHeadline }}</p>
        </div>
        <div class="compare-actions">
          <button class="btn btn-muted" type="button" @click="compareStore.swapCompanies()">交换公司</button>
          <button class="btn btn-primary" type="button" @click="exportCompareReport">导出报告</button>
        </div>
      </header>

      <section class="selector-bar card card-pad">
        <label>
          <span>公司 A</span>
          <div class="stock-search" ref="searchAContainer">
            <input
              class="select stock-search__input"
              type="text"
              :value="searchA"
              placeholder="输入名称或代码搜索..."
              autocomplete="off"
              @input="onSearchA"
              @focus="showDropdownA = true"
            />
            <ul v-if="showDropdownA && filteredOptionsA.length" class="stock-dropdown">
              <li
                v-for="stock in filteredOptionsA"
                :key="stock.code"
                class="stock-dropdown__item"
                @mousedown.prevent="selectCompanyA(stock)"
              >
                <span class="stock-dropdown__name">{{ stock.name }}</span>
                <span class="stock-dropdown__code">{{ stock.code }}</span>
              </li>
            </ul>
            <p v-if="showDropdownA && !filteredOptionsA.length" class="stock-dropdown stock-dropdown--empty">
              无匹配股票
            </p>
          </div>
        </label>

        <label>
          <span>公司 B</span>
          <div class="stock-search" ref="searchBContainer">
            <input
              class="select stock-search__input"
              type="text"
              :value="searchB"
              placeholder="输入名称或代码搜索..."
              autocomplete="off"
              @input="onSearchB"
              @focus="showDropdownB = true"
            />
            <ul v-if="showDropdownB && filteredOptionsB.length" class="stock-dropdown">
              <li
                v-for="stock in filteredOptionsB"
                :key="stock.code"
                class="stock-dropdown__item"
                @mousedown.prevent="selectCompanyB(stock)"
              >
                <span class="stock-dropdown__name">{{ stock.name }}</span>
                <span class="stock-dropdown__code">{{ stock.code }}</span>
              </li>
            </ul>
            <p v-if="showDropdownB && !filteredOptionsB.length" class="stock-dropdown stock-dropdown--empty">
              无匹配股票
            </p>
          </div>
        </label>

        <label>
          <span>报告年份</span>
          <select class="select" :value="compareStore.selectedYear" @change="onYearChange">
            <option v-for="year in compareStore.yearOptions" :key="year" :value="year">
              {{ year }} FY
            </option>
          </select>
        </label>

        <button
          class="btn btn-primary"
          type="button"
          :disabled="compareStore.loading || compareSyncLoading"
          @click="generateDetailedCompareReportV2"
        >
          {{ compareActionText }}
        </button>
      </section>

      <section class="insight-grid">
        <article class="card card-pad ai-summary">
          <div class="section-head">
            <div>
              <h2>AI 对比总结</h2>
              <p>{{ aiMetaText }}</p>
            </div>
            <span
              :class="[
                'ai-pill',
                compareStore.aiMeta.fallback ? 'ai-pill--fallback' : 'ai-pill--live'
              ]"
            >
              {{ aiProviderLabel }}
            </span>
          </div>

          <p class="ai-summary__lead">{{ summaryText }}</p>

          <div class="ai-summary__grid">
            <article class="ai-summary__block">
              <span>谁更占优</span>
              <p>{{ aiWinnerText }}</p>
            </article>
            <article class="ai-summary__block">
              <span>判断依据</span>
              <p>{{ aiReasonText }}</p>
            </article>
          </div>

          <ul class="ai-summary__tags">
            <li>盈利质量：{{ profitabilityWinner }}</li>
            <li>成长弹性：{{ growthWinner }}</li>
            <li>行业基准：{{ benchmarkName }}</li>
          </ul>
        </article>

        <article class="card card-pad radar-card">
          <div class="section-head">
            <div>
              <h2>核心指标雷达</h2>
              <p>蓝色代表 {{ companyAName }}，橙色代表 {{ companyBName }}</p>
            </div>
          </div>
          <ChartWrapper :option="radarOption" height="320px" />
        </article>
      </section>

      <section class="metric-table card">
        <div class="table-title">
          <div>
            <h2>财务指标详情</h2>
            <p>采用分列底色和强弱提示，快速识别领先项、落后项与行业基准位置。</p>
          </div>
          <div>
            <span>单位：亿元 / 百分比</span>
            <span>{{ compareStore.selectedYear }} FY</span>
          </div>
        </div>

        <div v-if="!metricRows.length" class="state-card">
          <strong>暂无对比数据</strong>
          <p>选择两只股票并生成对比后，这里会展示公司 A、公司 B 和行业基准三列数据。</p>
        </div>
        <div v-else class="surface-table">
          <table class="compare-matrix">
            <thead>
              <tr>
                <th>指标</th>
                <th class="column-head column-head--a">{{ companyAName }}</th>
                <th class="column-head column-head--b">{{ companyBName }}</th>
                <th class="column-head column-head--benchmark">{{ benchmarkName }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in metricRows" :key="row.label">
                <td class="metric-label-cell">
                  <strong>{{ row.label }}</strong>
                  <small>{{ row.hint }}</small>
                </td>
                <td :class="metricCellClass(row, 0)">
                  <div class="metric-cell__value">{{ row.values[0] }}</div>
                  <small class="metric-cell__note">{{ metricCellNote(row, 0) }}</small>
                </td>
                <td :class="metricCellClass(row, 1)">
                  <div class="metric-cell__value">{{ row.values[1] }}</div>
                  <small class="metric-cell__note">{{ metricCellNote(row, 1) }}</small>
                </td>
                <td :class="metricCellClass(row, 2)">
                  <div class="metric-cell__value">{{ row.values[2] }}</div>
                  <small class="metric-cell__note">{{ metricCellNote(row, 2) }}</small>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="compare-bottom-grid">
        <article class="card card-pad">
          <div class="section-head">
            <div>
              <h2>增长与盈利摘要</h2>
              <p>用卡片方式查看收入和净利润的对照强弱。</p>
            </div>
          </div>

          <div v-if="!hasRealCompareData" class="state-card">
            <strong>暂无摘要</strong>
            <p>对比接口返回后，这里会同步展示收入、利润和增长速度的对照结果。</p>
          </div>
          <div v-else class="summary-grid">
            <div class="summary-card summary-card--a">
              <span>{{ companyAName }}</span>
              <strong>{{ formatSummaryMoney(compareStore.companyAData?.revenue) }}</strong>
              <small>净利润 {{ formatSummaryMoney(compareStore.companyAData?.netProfit) }}</small>
            </div>
            <div class="summary-card summary-card--b">
              <span>{{ companyBName }}</span>
              <strong>{{ formatSummaryMoney(compareStore.companyBData?.revenue) }}</strong>
              <small>净利润 {{ formatSummaryMoney(compareStore.companyBData?.netProfit) }}</small>
            </div>
            <div class="summary-card summary-card--benchmark">
              <span>{{ benchmarkName }}</span>
              <strong>{{ formatSummaryMoney(compareStore.benchmarkData?.revenue) }}</strong>
              <small>净利润 {{ formatSummaryMoney(compareStore.benchmarkData?.netProfit) }}</small>
            </div>
          </div>
        </article>

        <article class="card card-pad conclusion-card">
          <div class="section-head">
            <div>
              <h2>结论参考</h2>
              <p>{{ conclusionMetaText }}</p>
            </div>
            <span class="reference-pill">{{ conclusionSourceLabel }}</span>
          </div>

          <div class="conclusion-stack">
            <article class="conclusion-block">
              <strong>适用场景</strong>
              <p>{{ aiScenarioText }}</p>
            </article>
            <article class="conclusion-block">
              <strong>风险提示</strong>
              <p>{{ aiRiskText }}</p>
            </article>
            <article class="conclusion-block">
              <strong>待验证项</strong>
              <p>{{ aiQuestionsText }}</p>
            </article>
          </div>
        </article>
      </section>
    </section>

    <div v-if="compareReportDialog.open" class="compare-report-dialog">
      <div class="compare-report-dialog__backdrop" @click="closeCompareReportDialog"></div>
      <div class="compare-report-dialog__panel card">
        <header class="compare-report-dialog__head">
          <div>
            <p class="workspace-section__eyebrow">Compare Report</p>
            <h2>详细对比报告已生成</h2>
            <p>{{ compareReportDialog.message }}</p>
          </div>
          <button class="btn btn-ghost" type="button" @click="closeCompareReportDialog">稍后查看</button>
        </header>

        <div class="compare-report-dialog__body">
          <div class="compare-report-dialog__meta">
            <article>
              <span>报告标题</span>
              <strong>{{ compareReportDialog.title }}</strong>
            </article>
            <article>
              <span>同步位置</span>
              <strong>{{ compareReportDialog.saved ? '个人中心 > 近期研究内容 > 草稿' : '当前仅保留在本页' }}</strong>
            </article>
            <article>
              <span>AI 来源</span>
              <strong>{{ compareReportProviderLabel }}</strong>
            </article>
          </div>

          <div class="compare-report-dialog__preview">
            <strong>本次报告包含</strong>
            <ul>
              <li>{{ comparePreviewSummary }}</li>
              <li>{{ comparePreviewReason }}</li>
              <li>{{ comparePreviewScenario }}</li>
            </ul>
          </div>
        </div>

        <footer class="compare-report-dialog__foot">
          <button class="btn btn-muted" type="button" @click="closeCompareReportDialog">稍后查看</button>
          <button
            class="btn btn-primary"
            type="button"
            :disabled="!compareReportDialog.draftId"
            @click="openDetailedCompareReport"
          >
            查看详细报告
          </button>
        </footer>
      </div>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import ChartWrapper from '@/components/ChartWrapper.vue'
import WorkspaceSidebar from '@/components/WorkspaceSidebar.vue'
import { getDetailedCompareReport } from '@/api/compare.js'
import { createResearchDraft, updateResearchDraft } from '@/api/research.js'
import { useCompareStore } from '@/stores/compare.js'
import { downloadText, toCsv } from '@/utils/download.js'
import { formatCompactNumber, formatPercent } from '@/utils/format.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

const compareStore = useCompareStore()
const router = useRouter()
const compareSyncLoading = ref(false)
const compareDraftId = ref(null)
const compareDraftSignature = ref('')
const compareReportDialog = reactive({
  open: false,
  draftId: null,
  saved: false,
  title: '',
  message: '',
  provider: '',
  fallback: false
})

const searchA = ref('')
const searchB = ref('')
const showDropdownA = ref(false)
const showDropdownB = ref(false)
const searchAContainer = ref(null)
const searchBContainer = ref(null)

const filteredOptionsA = computed(() => {
  const query = searchA.value.trim().toLowerCase()
  if (!query) return compareStore.stockOptions.slice(0, 50)
  return compareStore.stockOptions
    .filter((s) => s.name.toLowerCase().includes(query) || s.code.includes(query))
    .slice(0, 50)
})

const filteredOptionsB = computed(() => {
  const query = searchB.value.trim().toLowerCase()
  if (!query) return compareStore.stockOptions.slice(0, 50)
  return compareStore.stockOptions
    .filter((s) => s.name.toLowerCase().includes(query) || s.code.includes(query))
    .slice(0, 50)
})

watch(
  () => compareStore.companyA,
  (company) => {
    searchA.value = company ? `${company.name}（${company.code}）` : ''
  },
  { immediate: true }
)

watch(
  () => compareStore.companyB,
  (company) => {
    searchB.value = company ? `${company.name}（${company.code}）` : ''
  },
  { immediate: true }
)

function onSearchA(event) {
  searchA.value = event.target.value
  showDropdownA.value = true
}

function onSearchB(event) {
  searchB.value = event.target.value
  showDropdownB.value = true
}

function selectCompanyA(stock) {
  compareStore.setCompanyA(stock)
  showDropdownA.value = false
}

function selectCompanyB(stock) {
  compareStore.setCompanyB(stock)
  showDropdownB.value = false
}

function handleClickOutside(event) {
  if (searchAContainer.value && !searchAContainer.value.contains(event.target)) {
    showDropdownA.value = false
    if (compareStore.companyA) {
      searchA.value = `${compareStore.companyA.name}（${compareStore.companyA.code}）`
    }
  }
  if (searchBContainer.value && !searchBContainer.value.contains(event.target)) {
    showDropdownB.value = false
    if (compareStore.companyB) {
      searchB.value = `${compareStore.companyB.name}（${compareStore.companyB.code}）`
    }
  }
}

const companyAName = computed(() => compareStore.companyA?.name || '公司 A')
const companyBName = computed(() => compareStore.companyB?.name || '公司 B')
const benchmarkName = computed(() => compareStore.benchmarkName || '行业基准')
const hasRealCompareData = computed(() => {
  return Boolean(compareStore.companyAData && compareStore.companyBData && compareStore.benchmarkData)
})

const compareHeadline = computed(() => {
  if (!hasRealCompareData.value) {
    return '选择两只股票后即可生成真实对比结果。'
  }

  return `${companyAName.value} vs ${companyBName.value} · ${compareStore.selectedYear} FY`
})

const loadedModules = computed(() => {
  return [
    hasRealCompareData.value,
    Boolean(compareStore.radarData),
    Boolean(compareStore.aiContent)
  ].filter(Boolean).length
})

const compareModuleState = computed(() => `${loadedModules.value}/3`)
const compareActionText = computed(() => {
  return compareStore.loading || compareSyncLoading.value ? '生成中...' : '生成对比'
})
const compareSignature = computed(() => {
  return [compareStore.companyA?.code || '', compareStore.companyB?.code || '', compareStore.selectedYear].join(':')
})

const aiProviderLabel = computed(() => {
  return resolveProviderLabel(compareStore.aiMeta.provider, compareStore.aiMeta.fallback, compareStore.aiContent)
})

const aiStatusText = computed(() => {
  if (!compareStore.aiContent) {
    return '点击“生成对比”后会返回对比结论、依据与适用场景。'
  }
  if (compareStore.aiMeta.fallback) {
    return '当前后端未接入可用的大模型密钥，已自动回退为模板生成结果。'
  }
  return `当前由 ${aiProviderLabel.value} 实时生成，可直接用于页面展示与导出。`
})

const sidebarGuidance = computed(() => {
  if (!hasRealCompareData.value) {
    return '建议先固定两家公司与年份，再生成完整对比。'
  }
  return '先看表格里的领先项与落后项，再看 AI 总结和行业基准位置。'
})

const summaryText = computed(() => {
  return (
    compareStore.aiSections.summary ||
    compareStore.aiContent ||
    (hasRealCompareData.value
      ? `${companyAName.value} 与 ${companyBName.value} 已完成同页对照，可继续核对盈利、成长与杠杆结构。`
      : '当前还没有返回可用的对比数据。')
  )
})

const aiWinnerText = computed(() => {
  return (
    compareStore.aiSections.winner ||
    `盈利质量更优的是 ${profitabilityWinner.value}，成长弹性更强的是 ${growthWinner.value}。`
  )
})

const aiReasonText = computed(() => {
  return (
    compareStore.aiSections.reason ||
    '当前主要比较营收规模、ROE、增长速度以及现金流与债务结构。'
  )
})

const aiScenarioText = computed(() => {
  return (
    compareStore.aiSections.scenario ||
    `建议继续结合 ${benchmarkName.value} 的相对位置，复核估值、现金流和行业周期。`
  )
})

const aiRiskText = computed(() => {
  return (
    compareStore.aiSections.risk ||
    '需继续关注估值波动、行业景气度切换以及单一年度财报对结论的扰动。'
  )
})

const aiQuestionsText = computed(() => {
  return (
    compareStore.aiSections.questions ||
    compareStore.aiSections.indicators ||
    '优先复核最新财报、经营现金流覆盖质量、负债结构与行业竞争格局。'
  )
})

const aiMetaText = computed(() => {
  if (!compareStore.aiContent) {
    return '生成后会显示当前对比的结论、依据和适用场景。'
  }

  const generatedAt = formatGeneratedTime(compareStore.aiMeta.generatedAt)
  if (compareStore.aiMeta.fallback) {
    return generatedAt
      ? `当前未接入可用大模型密钥，已模板回退 · ${generatedAt}`
      : '当前未接入可用大模型密钥，已模板回退。'
  }

  return generatedAt ? `当前由 ${aiProviderLabel.value} 生成 · ${generatedAt}` : `当前由 ${aiProviderLabel.value} 生成`
})

const conclusionMetaText = computed(() => {
  if (!compareStore.aiContent) {
    return '未生成 AI 内容时，这里会保留规则化参考。'
  }
  return compareStore.aiMeta.fallback
    ? '当前内容来自模板回退后的 AI 结论拆解。'
    : '当前内容由 AI 输出拆解成适用场景、风险与待验证项。'
})

const conclusionSourceLabel = computed(() => {
  if (!compareStore.aiContent) {
    return '规则参考'
  }
  return compareStore.aiMeta.fallback ? '模板衍生' : 'AI 衍生'
})
const compareReportProviderLabel = computed(() => {
  return resolveProviderLabel(
    compareReportDialog.provider || compareStore.aiMeta.provider,
    compareReportDialog.fallback || compareStore.aiMeta.fallback,
    compareReportDialog.provider || compareStore.aiContent
  )
})
const compareReportTitle = computed(() => {
  return `${companyAName.value} vs ${companyBName.value} ${compareStore.selectedYear} 财务对比报告`
})
const comparePreviewSummary = computed(() => {
  return `AI 对比摘要：${truncateText(summaryText.value, 70)}`
})
const comparePreviewReason = computed(() => {
  return `判断依据：${truncateText(aiReasonText.value, 68)}`
})
const comparePreviewScenario = computed(() => {
  return `适用场景与风险：${truncateText(`${aiScenarioText.value}；${aiRiskText.value}`, 72)}`
})

const profitabilityWinner = computed(() => winnerBy('roe'))
const growthWinner = computed(() => winnerBy('yoyRevenue'))

const metricRows = computed(() => {
  if (!hasRealCompareData.value) {
    return []
  }

  const companyA = compareStore.companyAData
  const companyB = compareStore.companyBData
  const benchmark = compareStore.benchmarkData

  return [
    metricRow('营业收入', companyA.revenue, companyB.revenue, benchmark.revenue, 'money', {
      hint: '规模越高，通常说明收入体量越强。'
    }),
    metricRow('净利润', companyA.netProfit, companyB.netProfit, benchmark.netProfit, 'money', {
      hint: '体现当期利润贡献与盈利兑现能力。'
    }),
    metricRow('ROE', companyA.roe, companyB.roe, benchmark.roe, 'percent', {
      hint: '越高通常代表股东回报效率越好。'
    }),
    metricRow('资产负债率', companyA.debtRatio, companyB.debtRatio, benchmark.debtRatio, 'percent', {
      lowerIsBetter: true,
      hint: '该指标通常越低越稳健。'
    }),
    metricRow('营收同比', companyA.yoyRevenue, companyB.yoyRevenue, benchmark.yoyRevenue, 'percent', {
      hint: '反映收入扩张速度。'
    }),
    metricRow('净利润同比', companyA.yoyNetProfit, companyB.yoyNetProfit, benchmark.yoyNetProfit, 'percent', {
      hint: '反映利润增长弹性。'
    })
  ]
})

const radarOption = computed(() => {
  const data = compareStore.radarData || {
    dimensions: ['盈利能力', '成长能力', '资产质量', '现金流', '杠杆'],
    companyA: [0, 0, 0, 0, 0],
    companyB: [0, 0, 0, 0, 0]
  }

  return {
    tooltip: {},
    legend: {
      bottom: 0,
      itemWidth: 12,
      itemHeight: 12,
      textStyle: { color: '#607086' }
    },
    radar: {
      radius: '62%',
      indicator: data.dimensions.map((name) => ({ name, max: 100 })),
      splitNumber: 4,
      splitArea: {
        areaStyle: {
          color: ['rgba(15,23,42,0.015)', 'rgba(15,23,42,0.03)']
        }
      },
      splitLine: { lineStyle: { color: 'rgba(140,156,176,0.28)' } },
      axisLine: { lineStyle: { color: 'rgba(140,156,176,0.28)' } },
      axisName: { color: '#5f6b7a', fontSize: 12 }
    },
    series: [
      {
        type: 'radar',
        symbol: 'circle',
        symbolSize: 6,
        data: [
          {
            value: data.companyA,
            name: companyAName.value,
            areaStyle: { color: 'rgba(16,108,221,0.18)' },
            lineStyle: { color: '#106cdd', width: 2.5 },
            itemStyle: { color: '#106cdd' }
          },
          {
            value: data.companyB,
            name: companyBName.value,
            areaStyle: { color: 'rgba(235,120,37,0.16)' },
            lineStyle: { color: '#eb7825', width: 2.5 },
            itemStyle: { color: '#eb7825' }
          }
        ]
      }
    ]
  }
})

async function refreshCompare(options = {}) {
  if (!compareStore.companyA || !compareStore.companyB) {
    notifyInfo('请先选择两只股票')
    return
  }

  try {
    await compareStore.fetchCompareData()
    if (!options.silent && !hasRealCompareData.value) {
      notifyError(compareStore.error || '对比数据加载失败')
    }
  } catch (error) {
    if (!options.silent) {
      notifyError(error?.message || '对比数据加载失败')
    }
    throw error
  }
}

function onYearChange(event) {
  compareStore.setSelectedYear(event.target.value)
}

function metricRow(label, valueA, valueB, valueBenchmark, type, options = {}) {
  const lowerIsBetter = Boolean(options.lowerIsBetter)
  const numericValues = [Number(valueA), Number(valueB), Number(valueBenchmark)]
  const validIndexes = numericValues
    .map((value, index) => ({ value, index }))
    .filter((item) => Number.isFinite(item.value))

  let bestIndex = -1
  let worstIndex = -1

  if (validIndexes.length) {
    const sorted = [...validIndexes].sort((left, right) => {
      return lowerIsBetter ? left.value - right.value : right.value - left.value
    })
    bestIndex = sorted[0].index
    worstIndex = sorted[sorted.length - 1].index
  }

  return {
    label,
    hint: options.hint || '',
    values: [
      formatMetricValue(valueA, type),
      formatMetricValue(valueB, type),
      formatMetricValue(valueBenchmark, type)
    ],
    bestIndex,
    worstIndex,
    lowerIsBetter
  }
}

function formatMetricValue(value, type) {
  if (value === null || value === undefined || value === '' || Number.isNaN(Number(value))) {
    return '--'
  }

  if (type === 'percent') {
    return formatPercent(normalizePercent(value))
  }

  return formatMoney(value)
}

function formatMoney(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return '--'
  }

  return `${formatCompactNumber(amount)} 亿`
}

function formatSummaryMoney(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return '--'
  }

  if (Math.abs(amount) >= 10000) {
    return `${formatCompactNumber(amount / 10000)} 万亿`
  }

  return formatMoney(amount)
}

function normalizePercent(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return 0
  }

  return Math.abs(amount) > 1 ? amount / 100 : amount
}

function winnerBy(key) {
  if (!hasRealCompareData.value) {
    return '--'
  }

  const left = Number(compareStore.companyAData?.[key] || 0)
  const right = Number(compareStore.companyBData?.[key] || 0)
  return left >= right ? companyAName.value : companyBName.value
}

function metricCellClass(row, index) {
  return [
    'metric-cell',
    index === 0
      ? 'metric-cell--company-a'
      : index === 1
        ? 'metric-cell--company-b'
        : 'metric-cell--benchmark',
    {
      'metric-cell--best': row.bestIndex === index && row.values[index] !== '--',
      'metric-cell--lagging': row.worstIndex === index && row.values[index] !== '--',
      'metric-cell--muted': row.values[index] === '--'
    }
  ]
}

function metricCellNote(row, index) {
  if (row.values[index] === '--') {
    return '暂无数据'
  }
  if (row.bestIndex === index) {
    return row.lowerIsBetter ? '当前最优（更低）' : '当前领先'
  }
  if (row.worstIndex === index) {
    return row.lowerIsBetter ? '当前偏高' : '当前偏弱'
  }
  if (index === 2) {
    return '行业参考'
  }
  return index === 0 ? '公司 A' : '公司 B'
}

function formatGeneratedTime(value) {
  if (!value) {
    return ''
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return ''
  }

  return date.toLocaleString('zh-CN', {
    hour12: false,
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function resolveProviderLabel(provider, fallback, content) {
  if (fallback) {
    return '模板回退'
  }
  if (provider === 'deepseek') {
    return 'DeepSeek'
  }
  if (provider === 'template') {
    return '模板生成'
  }
  if (provider === 'mock') {
    return 'Mock AI'
  }
  return content ? 'AI 结果' : '待生成'
}

function truncateText(value, maxLength = 80) {
  const normalized = String(value || '').replace(/\s+/g, ' ').trim()
  if (!normalized) {
    return '暂无内容'
  }

  return normalized.length > maxLength ? `${normalized.slice(0, maxLength)}...` : normalized
}

function buildCompareMarkdown() {
  const metricTable = [
    `| 指标 | ${companyAName.value} | ${companyBName.value} | ${benchmarkName.value} |`,
    '| --- | --- | --- | --- |',
    ...metricRows.value.map(
      (row) => `| ${row.label} | ${row.values[0]} | ${row.values[1]} | ${row.values[2]} |`
    )
  ].join('\n')

  return [
    `# ${compareReportTitle.value}`,
    `生成时间：${formatGeneratedTime(compareStore.aiMeta.generatedAt || new Date()) || '刚刚'}`,
    `AI 来源：${aiProviderLabel.value}`,
    '',
    '## 对比对象',
    `- 公司 A：${companyAName.value}（${compareStore.companyA?.code || '--'}）`,
    `- 公司 B：${companyBName.value}（${compareStore.companyB?.code || '--'}）`,
    `- 报告年度：${compareStore.selectedYear} FY`,
    `- 行业基准：${benchmarkName.value}`,
    '',
    '## AI 对比总结',
    summaryText.value,
    '',
    '### 谁更占优',
    aiWinnerText.value,
    '',
    '### 判断依据',
    aiReasonText.value,
    '',
    '### 适用场景',
    aiScenarioText.value,
    '',
    '### 风险提示',
    aiRiskText.value,
    '',
    '### 待验证项',
    aiQuestionsText.value,
    '',
    '## 财务指标详情',
    metricTable,
    '',
    '## 增长与盈利摘要',
    `- ${companyAName.value}：营收 ${formatMoney(compareStore.companyAData?.revenue)}；净利润 ${formatMoney(compareStore.companyAData?.netProfit)}`,
    `- ${companyBName.value}：营收 ${formatMoney(compareStore.companyBData?.revenue)}；净利润 ${formatMoney(compareStore.companyBData?.netProfit)}`,
    `- ${benchmarkName.value}：营收 ${formatMoney(compareStore.benchmarkData?.revenue)}；净利润 ${formatMoney(compareStore.benchmarkData?.netProfit)}`
  ].join('\n')
}

function buildCompareDraftPayload() {
  return {
    title: compareReportTitle.value,
    stockCode: '',
    source: 'compare',
    content: buildCompareMarkdown()
  }
}

function buildMetricTableMarkdown() {
  return [
    `| 指标 | ${companyAName.value} | ${companyBName.value} | ${benchmarkName.value} |`,
    '| --- | --- | --- | --- |',
    ...metricRows.value.map(
      (row) => `| ${row.label} | ${row.values[0]} | ${row.values[1]} | ${row.values[2]} |`
    )
  ].join('\n')
}

function buildDetailedCompareMarkdown(report) {
  const generatedAt =
    formatGeneratedTime(report?.generatedAt || compareStore.aiMeta.generatedAt || new Date()) || '刚刚'
  const providerLabel = resolveProviderLabel(report?.provider, report?.fallback, report?.content)
  const detailedContent = String(report?.content || '').trim() || '暂无详细内容'

  return [
    `# ${compareReportTitle.value}`,
    `生成时间：${generatedAt}`,
    `AI 来源：${providerLabel}`,
    '',
    '## 当前对比对象',
    `- 公司 A：${companyAName.value}（${compareStore.companyA?.code || '--'}）`,
    `- 公司 B：${companyBName.value}（${compareStore.companyB?.code || '--'}）`,
    `- 报告年度：${compareStore.selectedYear} FY`,
    `- 行业基准：${benchmarkName.value}`,
    '',
    '## 当前页核心结论',
    summaryText.value,
    '',
    '### 谁更占优',
    aiWinnerText.value,
    '',
    '### 判断依据',
    aiReasonText.value,
    '',
    '## 当前页指标快照',
    buildMetricTableMarkdown(),
    '',
    '## DeepSeek 详细报告',
    detailedContent
  ].join('\n')
}

function buildCompareDraftPayloadFromReport(report) {
  return {
    title: compareReportTitle.value,
    stockCode: '',
    source: 'compare',
    content: buildDetailedCompareMarkdown(report)
  }
}

async function syncCompareDraft(payload) {
  if (compareDraftId.value && compareDraftSignature.value === compareSignature.value) {
    try {
      await updateResearchDraft(compareDraftId.value, payload)
      return { id: compareDraftId.value, updated: true }
    } catch {
      compareDraftId.value = null
      compareDraftSignature.value = ''
    }
  }

  const draft = await createResearchDraft(payload)
  const createdId = Number(draft?.id || 0)

  compareDraftId.value = Number.isFinite(createdId) && createdId > 0 ? createdId : null
  compareDraftSignature.value = compareSignature.value

  return {
    ...draft,
    id: compareDraftId.value
  }
}

function openCompareReportDialog({
  draftId = null,
  saved = false,
  provider = '',
  fallback = false
} = {}) {
  compareReportDialog.open = true
  compareReportDialog.draftId = draftId
  compareReportDialog.saved = saved
  compareReportDialog.title = compareReportTitle.value
  compareReportDialog.provider = provider
  compareReportDialog.fallback = fallback
  compareReportDialog.message = saved
    ? '详细对比稿已同步到个人中心的“近期研究内容”，可以现在打开，也可以稍后继续查看。'
    : '详细对比稿已生成，但暂未同步到个人中心。你可以稍后重新生成一次。'
}

function closeCompareReportDialog() {
  compareReportDialog.open = false
}

function openDetailedCompareReport() {
  if (!compareReportDialog.draftId) {
    closeCompareReportDialog()
    return
  }

  router
    .push({
      path: '/user',
      query: {
        draftId: String(compareReportDialog.draftId),
        work: 'draft'
      }
    })
    .catch(() => {})

  closeCompareReportDialog()
}

async function generateDetailedCompareReport() {
  if (!compareStore.companyA || !compareStore.companyB) {
    notifyInfo('请先选择两只股票')
    return
  }

  compareSyncLoading.value = true

  try {
    await refreshCompare({ silent: false })
    if (!hasRealCompareData.value) {
      return
    }

    const detailedReport = await getDetailedCompareReport(
      compareStore.companyA.code,
      compareStore.companyB.code,
      compareStore.selectedYear
    )
    const draft = await syncCompareDraft(buildCompareDraftPayloadFromReport(detailedReport))
    openCompareReportDialog({
      draftId: draft?.id || null,
      saved: Boolean(draft?.id),
      provider: detailedReport?.provider || '',
      fallback: Boolean(detailedReport?.fallback)
    })
    notifySuccess('详细对比报告已生成并同步')
  } catch (error) {
    openCompareReportDialog({
      draftId: null,
      saved: false
    })
    notifyInfo(error?.message || '对比稿已生成，但同步到个人中心失败')
  } finally {
    compareSyncLoading.value = false
  }
}

async function generateDetailedCompareReportV2() {
  if (!compareStore.companyA || !compareStore.companyB) {
    notifyInfo('请先选择两只股票')
    return
  }

  compareSyncLoading.value = true

  try {
    await refreshCompare({ silent: false })
    if (!hasRealCompareData.value) {
      return
    }

    const detailedReport = await getDetailedCompareReport(
      compareStore.companyA.code,
      compareStore.companyB.code,
      compareStore.selectedYear
    )
    const draft = await syncCompareDraft(buildCompareDraftPayloadFromReport(detailedReport))
    openCompareReportDialog({
      draftId: draft?.id || null,
      saved: Boolean(draft?.id),
      provider: detailedReport?.provider || '',
      fallback: Boolean(detailedReport?.fallback)
    })
    notifySuccess(
      detailedReport?.fallback
        ? '详细对比报告已生成，当前内容来自模板回退版本'
        : '详细对比报告已生成并同步'
    )
  } catch (error) {
    openCompareReportDialog({
      draftId: null,
      saved: false,
      provider: '',
      fallback: false
    })
    notifyInfo(error?.message || '详细对比报告生成失败，请稍后重试')
  } finally {
    compareSyncLoading.value = false
  }
}

function exportCompareReport() {
  if (!metricRows.value.length) {
    notifyInfo('暂无可导出的对比数据')
    return
  }

  const csv = toCsv(metricRows.value, [
    { label: '指标', value: (row) => row.label },
    { label: companyAName.value, value: (row) => row.values[0] },
    { label: companyBName.value, value: (row) => row.values[1] },
    { label: benchmarkName.value, value: (row) => row.values[2] }
  ])

  const content = `# ${companyAName.value} vs ${companyBName.value}\n\n${summaryText.value}\n\n${csv}`
  downloadText(`${companyAName.value}_vs_${companyBName.value}_compare.md`, content, 'text/markdown;charset=utf-8')
  notifySuccess('对比报告已开始下载')
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  compareStore
    .fetchOptions()
    .catch(() => {})
    .finally(() => {
      refreshCompare({ silent: true })
    })
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

<style scoped>
.stock-search {
  position: relative;
}

.stock-search__input {
  width: 100%;
}

.stock-dropdown {
  position: absolute;
  top: calc(100% + 4px);
  left: 0;
  right: 0;
  z-index: 50;
  max-height: 240px;
  overflow-y: auto;
  margin: 0;
  padding: 4px 0;
  list-style: none;
  background: var(--color-surface, #fff);
  border: 1px solid rgba(192, 199, 211, 0.4);
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.12);
}

.stock-dropdown--empty {
  padding: 12px 16px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.stock-dropdown__item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  padding: 9px 14px;
  cursor: pointer;
  font-size: 14px;
  transition: background 0.12s;
}

.stock-dropdown__item:hover {
  background: rgba(16, 108, 221, 0.07);
}

.stock-dropdown__name {
  font-weight: 600;
  color: var(--color-text-primary);
}

.stock-dropdown__code {
  font-size: 12px;
  color: var(--color-text-secondary);
  font-variant-numeric: tabular-nums;
}

.compare-head {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 28px;
}

.compare-head h1 {
  margin: 0 0 8px;
  font-size: 32px;
}

.compare-head p {
  margin: 0;
  color: var(--color-text-secondary);
}

.compare-actions {
  display: flex;
  gap: 12px;
}

.selector-bar {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr)) auto;
  gap: 18px;
  align-items: end;
  margin-bottom: 28px;
}

.selector-bar label span {
  display: block;
  margin-bottom: 8px;
  color: var(--color-text-secondary);
  font-weight: 700;
}

.insight-grid,
.compare-bottom-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
  margin-bottom: 28px;
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: start;
  margin-bottom: 18px;
}

.section-head h2 {
  margin: 0;
}

.section-head p {
  margin: 6px 0 0;
  color: var(--color-text-secondary);
  line-height: 1.6;
}

.compare-sidebar-card {
  gap: 18px;
}

.compare-sidebar__badge,
.ai-pill,
.reference-pill {
  display: inline-flex;
  align-items: center;
  min-height: 30px;
  padding: 0 12px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.compare-sidebar__badge--live,
.ai-pill--live {
  background: rgba(16, 108, 221, 0.1);
  color: #106cdd;
}

.compare-sidebar__badge--fallback,
.ai-pill--fallback,
.reference-pill {
  background: rgba(235, 120, 37, 0.12);
  color: #b65e17;
}

.compare-sidebar__pair-grid {
  display: grid;
  gap: 12px;
}

.compare-sidebar__target {
  display: grid;
  gap: 6px;
  padding: 16px;
  border-radius: 16px;
  border: 1px solid rgba(192, 199, 211, 0.22);
}

.compare-sidebar__target span,
.compare-sidebar__target small {
  color: var(--color-text-secondary);
}

.compare-sidebar__target strong {
  font-size: 18px;
  line-height: 1.25;
}

.compare-sidebar__target--a {
  background: linear-gradient(135deg, rgba(16, 108, 221, 0.1), rgba(16, 108, 221, 0.02));
}

.compare-sidebar__target--b {
  background: linear-gradient(135deg, rgba(235, 120, 37, 0.1), rgba(235, 120, 37, 0.02));
}

.ai-summary__lead {
  margin: 0 0 18px;
  color: var(--color-text-primary);
  font-size: 16px;
  line-height: 1.8;
}

.ai-summary__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.ai-summary__block,
.conclusion-block {
  padding: 16px 18px;
  border-radius: 16px;
  background: #f7f9fc;
  border: 1px solid rgba(192, 199, 211, 0.18);
}

.ai-summary__block span,
.conclusion-block strong {
  display: block;
  margin-bottom: 8px;
}

.ai-summary__block span {
  color: var(--color-text-secondary);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.ai-summary__block p,
.conclusion-block p {
  margin: 0;
  line-height: 1.75;
}

.ai-summary__tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.ai-summary__tags li {
  padding: 8px 12px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.05);
  color: var(--color-text-primary);
  font-size: 13px;
  font-weight: 600;
}

.table-title {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  padding: 24px 28px;
  border-bottom: 1px solid var(--color-border-light);
}

.table-title h2 {
  margin: 0;
}

.table-title p {
  margin: 6px 0 0;
  color: var(--color-text-secondary);
}

.table-title div:last-child {
  display: flex;
  gap: 12px;
}

.table-title span {
  padding: 5px 10px;
  background: var(--color-surface);
  color: var(--color-text-secondary);
  font-size: 12px;
}

.compare-matrix {
  width: 100%;
  border-collapse: separate;
  border-spacing: 0;
}

.compare-matrix thead th {
  background: #f5f7fb;
}

.column-head {
  position: relative;
}

.column-head--a {
  color: #106cdd;
}

.column-head--b {
  color: #eb7825;
}

.column-head--benchmark {
  color: #5b6473;
}

.metric-label-cell {
  min-width: 180px;
  background: #fbfcfe;
}

.metric-label-cell strong,
.metric-label-cell small {
  display: block;
}

.metric-label-cell small {
  margin-top: 6px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}

.metric-cell {
  min-width: 180px;
  transition: background 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.metric-cell__value {
  font-size: 28px;
  font-weight: 800;
  line-height: 1.1;
}

.metric-cell__note {
  display: inline-block;
  margin-top: 10px;
  padding: 4px 8px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 700;
}

.metric-cell--company-a {
  background: linear-gradient(180deg, rgba(16, 108, 221, 0.08), rgba(16, 108, 221, 0.02));
}

.metric-cell--company-b {
  background: linear-gradient(180deg, rgba(235, 120, 37, 0.08), rgba(235, 120, 37, 0.02));
}

.metric-cell--benchmark {
  background: linear-gradient(180deg, rgba(91, 100, 115, 0.08), rgba(91, 100, 115, 0.02));
}

.metric-cell--best {
  box-shadow: inset 0 0 0 1px rgba(42, 161, 84, 0.22);
}

.metric-cell--best .metric-cell__value,
.metric-cell--best .metric-cell__note {
  color: #198754;
}

.metric-cell--best .metric-cell__note {
  background: rgba(25, 135, 84, 0.12);
}

.metric-cell--lagging .metric-cell__value,
.metric-cell--lagging .metric-cell__note {
  color: #c4454d;
}

.metric-cell--lagging .metric-cell__note {
  background: rgba(196, 69, 77, 0.12);
}

.metric-cell--muted .metric-cell__value {
  color: #98a3b3;
}

.metric-cell--muted .metric-cell__note {
  background: rgba(152, 163, 179, 0.14);
  color: #7e8897;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  display: grid;
  gap: 8px;
  padding: 18px;
  border-radius: 18px;
  border: 1px solid rgba(192, 199, 211, 0.22);
}

.summary-card span,
.summary-card small {
  color: var(--color-text-secondary);
}

.summary-card strong {
  max-width: 100%;
  font-size: clamp(26px, 2.2vw, 34px);
  line-height: 1.02;
  overflow-wrap: anywhere;
  word-break: break-word;
  letter-spacing: -0.02em;
}

.summary-card--a {
  background: linear-gradient(180deg, rgba(16, 108, 221, 0.1), rgba(16, 108, 221, 0.02));
}

.summary-card--b {
  background: linear-gradient(180deg, rgba(235, 120, 37, 0.1), rgba(235, 120, 37, 0.02));
}

.summary-card--benchmark {
  background: linear-gradient(180deg, rgba(91, 100, 115, 0.1), rgba(91, 100, 115, 0.02));
}

.conclusion-card .section-head {
  margin-bottom: 14px;
}

.conclusion-stack {
  display: grid;
  gap: 12px;
}

.compare-report-dialog {
  position: fixed;
  inset: 0;
  z-index: 95;
  display: grid;
  place-items: center;
}

.compare-report-dialog__backdrop {
  position: absolute;
  inset: 0;
  background: rgba(15, 23, 42, 0.42);
}

.compare-report-dialog__panel {
  position: relative;
  z-index: 1;
  width: min(760px, calc(100vw - 32px));
  display: grid;
  gap: 0;
  overflow: hidden;
}

.compare-report-dialog__head,
.compare-report-dialog__foot {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 22px 24px;
}

.compare-report-dialog__head {
  border-bottom: 1px solid var(--color-border-light);
}

.compare-report-dialog__head h2 {
  margin: 8px 0;
}

.compare-report-dialog__head p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.compare-report-dialog__body {
  display: grid;
  gap: 18px;
  padding: 24px;
}

.compare-report-dialog__meta {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.compare-report-dialog__meta article,
.compare-report-dialog__preview {
  padding: 16px 18px;
  border-radius: 18px;
  background: #f7f9fc;
  border: 1px solid rgba(192, 199, 211, 0.18);
}

.compare-report-dialog__meta span {
  display: block;
  margin-bottom: 8px;
  color: var(--color-text-secondary);
  font-size: 12px;
  font-weight: 700;
}

.compare-report-dialog__meta strong {
  line-height: 1.6;
}

.compare-report-dialog__preview strong {
  display: block;
  margin-bottom: 10px;
}

.compare-report-dialog__preview ul {
  margin: 0;
  padding-left: 18px;
  color: var(--color-text-secondary);
}

.compare-report-dialog__preview li + li {
  margin-top: 8px;
}

.compare-report-dialog__foot {
  border-top: 1px solid var(--color-border-light);
}

.state-card {
  display: grid;
  gap: 10px;
  padding: 28px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
}

@media (max-width: 1120px) {
  .selector-bar,
  .insight-grid,
  .compare-bottom-grid,
  .summary-grid,
  .ai-summary__grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .compare-head,
  .compare-actions,
  .table-title,
  .table-title div:last-child,
  .section-head,
  .compare-report-dialog__head,
  .compare-report-dialog__foot {
    flex-direction: column;
  }

  .metric-cell__value {
    font-size: 22px;
  }

  .compare-report-dialog__meta {
    grid-template-columns: 1fr;
  }
}
</style>
