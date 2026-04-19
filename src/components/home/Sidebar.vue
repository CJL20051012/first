<template>
  <aside class="space-y-8">
    <div class="rounded-xl border border-outline-variant/10 bg-surface-container-low p-6 shadow-sm">
      <div class="mb-6 flex items-center justify-between">
        <h2 class="font-headline text-sm font-bold uppercase tracking-widest">自选股实时行情</h2>
        <button
          aria-label="管理自选列表"
          class="text-secondary transition-colors hover:text-primary"
          type="button"
          @click="goWatchlist"
        >
          <MoreHorizontal class="h-4 w-4" />
        </button>
      </div>
      <div class="space-y-4">
        <RouterLink
          v-for="stock in stocks"
          :key="stock.code"
          v-motion
          :initial="{ opacity: 1, scale: 1 }"
          :hover="{ scale: 1.02 }"
          :to="`/stock/${stock.detailCode}`"
          class="block cursor-pointer rounded-lg border border-outline-variant/5 bg-white p-3 shadow-sm transition-all hover:shadow-md"
        >
          <div class="flex items-start justify-between">
            <div>
              <div class="text-sm font-bold">{{ stock.name }}</div>
              <div class="text-secondary text-[0.625rem] tracking-wider">{{ stock.code }}</div>
            </div>
            <div class="text-right">
              <div :class="['text-sm font-bold', stock.up ? 'text-green-600' : 'text-tertiary']">{{ stock.price }}</div>
              <div :class="['text-[0.625rem]', stock.up ? 'text-green-600' : 'text-tertiary']">{{ stock.change }}</div>
            </div>
          </div>
        </RouterLink>
      </div>
      <button
        class="mt-6 w-full rounded-lg border-2 border-outline-variant/30 py-2.5 text-xs font-bold text-secondary transition-all hover:border-primary/50 hover:bg-white hover:text-primary"
        type="button"
        @click="goWatchlist"
      >
        管理自选列表
      </button>
    </div>

    <div class="relative overflow-hidden rounded-xl bg-primary p-8 text-white shadow-lg">
      <div class="absolute -bottom-4 -right-4 opacity-10">
        <TrendingUp class="h-32 w-32" />
      </div>
      <div class="mb-4 flex items-center space-x-3">
        <div class="h-10 w-10 overflow-hidden rounded-full border-2 border-white/20 shadow-inner">
          <img
            alt="分析师头像"
            class="h-full w-full object-cover"
            crossorigin="anonymous"
            referrerpolicy="no-referrer"
            src="https://lh3.googleusercontent.com/aida-public/AB6AXuBX4arL3-d0aaECrUrEioNDWKTJIkMMJQ19HRxW1BeUxgSH8P-kklFN3yaq-XSMWggFDG-quFETgXF7lAI7e0TH-nsDNQQeRPcLOIUjJyfmKKBN3XnopI0VIbXhchjUJiIqtLaTg9L1dMdSPhS3YtkK-njMlCqFTdVtp4hIXJWFjNXN2Pn8dK1_PjYmvtflI8zCCHwJf-vDZwn_0L5CLYBbicXiaAUCQPOAWLdBWEo0zijpq14K3r8oWlDqp_S9nwFDlF1UFbZeMFcZ"
          />
        </div>
        <div>
          <div class="text-xs font-bold">高级分析师</div>
          <div class="text-xs opacity-70">智读专业版</div>
        </div>
      </div>

      <h3 class="mb-3 text-base font-bold leading-snug">解锁 500+ A 股公司核心财务数据透视</h3>
      <p class="membership-caption mb-5 text-xs text-white/75">会员方案和支付方式将在弹窗中选择，避免占用首页卡片空间。</p>

      <button
        class="w-full rounded-lg bg-white py-3 text-xs font-bold uppercase tracking-widest text-primary shadow-sm transition-colors hover:bg-slate-100"
        type="button"
        @click="openMembershipDialog"
      >
        立即申请会员
      </button>

      <div v-if="upgradeOrder" class="membership-order mt-4 rounded-lg border border-white/20 bg-white/10 p-4 text-xs">
        <div class="mb-2 flex items-center justify-between gap-3">
          <strong class="text-sm">{{ upgradeOrder.planTitle }}</strong>
          <span class="membership-order__status">{{ upgradeOrder.status }}</span>
        </div>
        <p>订单号：{{ upgradeOrder.orderNo }}</p>
        <p>支付方式：{{ paymentChannelLabel(upgradeOrder.paymentChannel) }}</p>
        <p>金额：{{ formatCurrency(upgradeOrder.amount) }}</p>
        <p>有效期至：{{ formatExpireTime(upgradeOrder.expiresAt) }}</p>
      </div>
    </div>

    <div>
      <div class="mb-6 flex items-center justify-between border-b border-outline-variant/20 pb-2">
        <h2 class="font-headline text-sm font-bold uppercase tracking-widest">财经快讯</h2>
        <button class="text-xs font-bold text-primary transition-colors hover:text-primary-dark" type="button" @click="goNewsCenter">
          查看全部
        </button>
      </div>

      <div class="space-y-6">
        <button
          v-for="news in newsList"
          :key="news.id || `${news.publishTime || ''}-${news.title || ''}`"
          class="group relative block w-full cursor-pointer border-l-2 border-surface-container-high pl-4 text-left transition-colors hover:border-primary"
          type="button"
          @click="openNews(news)"
        >
          <div class="mb-1 text-[0.625rem] text-secondary transition-colors group-hover:text-primary">{{ formatNewsMeta(news) }}</div>
          <p class="line-clamp-2 text-xs font-bold leading-relaxed text-slate-700 transition-colors group-hover:text-slate-900">{{ news.title }}</p>
        </button>
      </div>
    </div>
  </aside>

  <div v-if="membershipDialogOpen" class="membership-dialog">
    <div class="membership-dialog__backdrop" @click="closeMembershipDialog"></div>

    <div class="membership-dialog__panel card">
      <header class="membership-dialog__head">
        <div>
          <p class="membership-dialog__eyebrow">Membership Upgrade</p>
          <h3>选择会员方案</h3>
          <p>确认方案和支付方式后会创建待支付订单。</p>
        </div>
        <button class="btn btn-ghost" type="button" :disabled="upgradeLoading" @click="closeMembershipDialog">关闭</button>
      </header>

      <div class="membership-dialog__body">
        <label class="membership-field">
          <span>会员方案</span>
          <select v-model="upgradeForm.planCode" :disabled="upgradeLoading">
            <option value="pro_monthly">月卡 39 元</option>
            <option value="pro_quarterly">季卡 99 元</option>
            <option value="pro_yearly">年卡 299 元</option>
          </select>
        </label>

        <label class="membership-field">
          <span>支付方式</span>
          <select v-model="upgradeForm.paymentChannel" :disabled="upgradeLoading">
            <option value="alipay">支付宝</option>
            <option value="wechat">微信支付</option>
            <option value="bank">对公转账</option>
          </select>
        </label>

        <div v-if="upgradeOrder" class="membership-order membership-order--dialog rounded-lg border border-slate-200 bg-slate-50 p-4 text-xs text-slate-700">
          <div class="mb-2 flex items-center justify-between gap-3">
            <strong class="text-sm text-slate-900">{{ upgradeOrder.planTitle }}</strong>
            <span class="membership-order__status membership-order__status--dialog">{{ upgradeOrder.status }}</span>
          </div>
          <p>订单号：{{ upgradeOrder.orderNo }}</p>
          <p>支付方式：{{ paymentChannelLabel(upgradeOrder.paymentChannel) }}</p>
          <p>金额：{{ formatCurrency(upgradeOrder.amount) }}</p>
          <p>有效期至：{{ formatExpireTime(upgradeOrder.expiresAt) }}</p>
        </div>
      </div>

      <footer class="membership-dialog__foot">
        <button
          class="btn btn-primary"
          type="button"
          :disabled="upgradeLoading"
          @click="submitMembershipUpgrade"
        >
          {{ upgradeLoading ? '正在创建订单...' : '确认创建订单' }}
        </button>
      </footer>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MoreHorizontal, TrendingUp } from 'lucide-vue-next'
import { fallbackFinancialNews, getFinancialNews } from '@/api/news.js'
import { upgradeMembership } from '@/api/user.js'
import { useUserStore } from '@/stores/user.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

const router = useRouter()
const userStore = useUserStore()

const defaultStocks = [
  { name: '贵州茅台', code: '600519.SH', detailCode: '600519', price: '1,684.20', change: '-0.85%', up: false },
  { name: '宁德时代', code: '300750.SZ', detailCode: '300750', price: '192.45', change: '+2.34%', up: true },
  { name: '工业富联', code: '601138.SH', detailCode: '601138', price: '24.12', change: '+4.58%', up: true }
]

const newsList = ref(fallbackFinancialNews.slice(0, 3))
const membershipDialogOpen = ref(false)
const upgradeLoading = ref(false)
const upgradeOrder = ref(null)
const upgradeForm = reactive({
  planCode: 'pro_yearly',
  paymentChannel: 'alipay'
})

const stocks = computed(() => {
  if (!userStore.isLoggedIn || !userStore.favorites.length) {
    return defaultStocks
  }

  return userStore.favorites.slice(0, 5).map((fav) => {
    const stockCode = fav.stockCode || fav.code || ''
    const price = Number(fav.price)
    const change = Number(fav.change)
    const hasPrice = fav.price != null && fav.price !== '' && Number.isFinite(price)
    const hasChange = fav.change != null && fav.change !== '' && Number.isFinite(change)

    return {
      name: fav.stockName || fav.name || stockCode,
      code: stockCode ? `${stockCode}${stockCode.startsWith('6') ? '.SH' : '.SZ'}` : '',
      detailCode: stockCode,
      price: hasPrice ? price.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) : '--',
      change: hasChange ? `${change >= 0 ? '+' : ''}${change.toFixed(2)}%` : '--',
      up: hasChange ? change >= 0 : true
    }
  })
})

onMounted(() => {
  if (userStore.isLoggedIn && !userStore.favoritesLoaded) {
    userStore.fetchFavorites().catch(() => {
      // The store records the error; the sidebar can keep its fallback display.
    })
  }

  loadFinancialNews()
})

async function loadFinancialNews() {
  try {
    const pageResult = await getFinancialNews({ page: 1, size: 3 })
    newsList.value =
      Array.isArray(pageResult?.records) && pageResult.records.length > 0
        ? pageResult.records
        : fallbackFinancialNews.slice(0, 3)
  } catch {
    newsList.value = fallbackFinancialNews.slice(0, 3)
  }
}

async function submitMembershipUpgrade() {
  if (upgradeLoading.value) {
    return
  }

  if (!userStore.isLoggedIn) {
    closeMembershipDialog()
    notifyInfo('请先登录后再创建会员升级订单')
    router.push('/login')
    return
  }

  upgradeLoading.value = true

  try {
    upgradeOrder.value = await upgradeMembership({
      planCode: upgradeForm.planCode,
      paymentChannel: upgradeForm.paymentChannel
    })
    notifySuccess('会员升级订单已创建')
  } catch (error) {
    notifyError(resolveMembershipUpgradeError(error))
  } finally {
    upgradeLoading.value = false
  }
}

function openMembershipDialog() {
  membershipDialogOpen.value = true
}

function closeMembershipDialog() {
  membershipDialogOpen.value = false
}

function formatNewsMeta(news) {
  const timeLabel = formatNewsTime(news?.publishTime)
  return news?.source ? `${timeLabel} · ${news.source}` : timeLabel
}

function formatNewsTime(value) {
  const text = String(value || '').trim()
  if (!text) {
    return '--:--'
  }
  if (text.length >= 16) {
    return text.slice(11, 16)
  }
  return text
}

function formatExpireTime(value) {
  if (!value) {
    return '--'
  }

  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return String(value)
  }

  return date.toLocaleString('zh-CN')
}

function formatCurrency(value) {
  const amount = Number(value)
  if (!Number.isFinite(amount)) {
    return '--'
  }

  return amount.toLocaleString('zh-CN', {
    style: 'currency',
    currency: 'CNY',
    minimumFractionDigits: 2
  })
}

function paymentChannelLabel(channel) {
  switch (channel) {
    case 'wechat':
      return '微信支付'
    case 'bank':
      return '对公转账'
    default:
      return '支付宝'
  }
}

function resolveMembershipUpgradeError(error) {
  const message = String(error?.message || '').trim()

  if (message.includes('No static resource api/user/membership/upgrade')) {
    return '当前后端镜像还没有部署会员升级接口，请重新构建 Docker 服务后再试'
  }

  return message || '会员升级订单创建失败'
}

function goWatchlist() {
  router.push('/user')
}

function goNewsCenter() {
  router.push('/news')
}

function openNews(news) {
  if (news?.url && typeof window !== 'undefined' && typeof window.open === 'function') {
    window.open(news.url, '_blank', 'noopener,noreferrer')
    return
  }

  const keyword = news?.title || news?.summary || ''
  if (!keyword) {
    return
  }

  router.push(`/search?q=${encodeURIComponent(keyword)}`)
}
</script>

<style scoped>
.membership-field {
  display: grid;
  gap: 6px;
}

.membership-caption {
  line-height: 1.7;
}

.membership-field span {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #475569;
}

.membership-field select {
  width: 100%;
  border: 1px solid rgba(148, 163, 184, 0.28);
  border-radius: 10px;
  background: #fff;
  color: #172033;
  padding: 10px 12px;
}

.membership-field option {
  color: #172033;
}

.membership-dialog {
  position: fixed;
  inset: 0;
  z-index: 70;
  display: grid;
  place-items: center;
  padding: 24px;
}

.membership-dialog__backdrop {
  position: absolute;
  inset: 0;
  background: rgba(15, 23, 42, 0.42);
  backdrop-filter: blur(4px);
}

.membership-dialog__panel {
  position: relative;
  z-index: 1;
  width: min(100%, 520px);
  display: grid;
  gap: 20px;
  padding: 24px;
}

.membership-dialog__head,
.membership-dialog__foot {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.membership-dialog__eyebrow {
  margin: 0 0 8px;
  color: var(--color-primary);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}

.membership-dialog__head h3 {
  margin: 0 0 8px;
  color: var(--color-text-primary);
  font-size: 24px;
}

.membership-dialog__head p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.membership-dialog__body {
  display: grid;
  gap: 16px;
}

.membership-order {
  backdrop-filter: blur(6px);
}

.membership-order p {
  margin: 6px 0 0;
  opacity: 0.9;
}

.membership-order--dialog {
  backdrop-filter: none;
}

.membership-order__status {
  display: inline-flex;
  align-items: center;
  min-height: 24px;
  padding: 0 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  font-weight: 700;
}

.membership-order__status--dialog {
  background: rgba(37, 99, 235, 0.12);
  color: #1d4ed8;
}

@media (max-width: 720px) {
  .membership-dialog {
    padding: 16px;
  }

  .membership-dialog__head,
  .membership-dialog__foot {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
