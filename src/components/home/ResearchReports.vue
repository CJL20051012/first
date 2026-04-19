<template>
  <section>
    <div class="flex justify-between items-end mb-8">
      <h2 class="text-xl font-bold tracking-tight font-headline">精选深度研报</h2>
      <RouterLink class="text-sm font-bold text-primary hover:underline decoration-2 flex items-center gap-1" to="/reports">
        查看更多报告 <ChevronRight class="w-4 h-4" />
      </RouterLink>
    </div>
    <div class="grid grid-cols-1 md:grid-cols-2 gap-10">
      <RouterLink
        v-for="report in reports"
        :key="report.id || report.title"
        class="group cursor-pointer"
        :to="reportLink(report)"
      >
        <div class="aspect-[16/9] bg-surface-container overflow-hidden rounded-xl mb-4 shadow-sm">
          <img
            v-if="report.image"
            :alt="report.alt"
            class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
            :src="report.image"
            referrerpolicy="no-referrer"
            crossorigin="anonymous"
          >
          <div
            v-else
            class="w-full h-full grid place-items-center bg-primary/10 text-primary p-6 text-center font-bold"
          >
            {{ report.alt }}
          </div>
        </div>
        <div class="flex items-center space-x-2 mb-2">
          <span :class="report.tagClass">{{ report.tag }}</span>
          <span class="text-xs text-secondary">{{ report.date }}</span>
        </div>
        <h3 class="text-lg font-bold leading-tight group-hover:text-primary transition-colors font-headline">
          {{ report.title }}
        </h3>
        <p v-if="report.analyst" class="text-xs text-secondary mt-2 tracking-wide">
          {{ report.analyst }}
        </p>
        <p class="text-sm text-secondary mt-2 line-clamp-2 leading-relaxed">
          {{ report.summary }}
        </p>
      </RouterLink>
    </div>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ChevronRight } from 'lucide-vue-next'
import { getResearchReports } from '@/api/research.js'
import { getReportShowcase } from '@/constants/report-showcase.js'
import { useUserStore } from '@/stores/user.js'

const tagBaseClass = 'px-2 py-0.5 text-[0.625rem] font-bold uppercase tracking-wider rounded'
const userStore = useUserStore()
const realReports = ref([])
const loading = ref(false)

const defaultReports = [
  {
    tag: '行业深度',
    date: '2024.03.22',
    title: '新能源汽车出海专题：供应链全球化布局的机会与挑战',
    summary: '头部车企加速海外产能建设，报告中心会优先承接已保存的真实研报快照。',
    alt: '数据图表展示',
    image:
      'https://lh3.googleusercontent.com/aida-public/AB6AXuAoEEtbiROrkohLFeTsaGlS9CIOymlbCvTCUZOPFPbj4WqNnUZ6fG6vvE9akTUjbE73S1WZSl76hKh095lLC1yQjzx8kEUl4yBBNKyijBYduDpW2K26ifV71EDVktN_HacxYQ85rfff91AQj0s-xhrLtJW5s33By0dioHdQ-wEXUYRL0kPs2B_SiCSrjq5oZ1qtyyzCA5KLFRrZ_L0S90zn7U-pz9yqKcA5U94sNEcuRyZtWlX9pI--5NAp6lXVzL_hT1lHAg4IEnO2',
    tagClass: `${tagBaseClass} bg-primary/10 text-primary`
  },
  {
    tag: '财务预警',
    date: '2024.03.21',
    title: '零售行业存货周转率下行：识别资产负债表中的风险信号',
    summary: '通过研报中心查看已同步快照，避免在首页注入无来源的静态结论。',
    alt: '研报分析',
    image:
      'https://lh3.googleusercontent.com/aida-public/AB6AXuAkV3aEoAtTfD9cTZNznEiu9rCaYvJfV8SW1njnPVVMu9Gnu3teMCISPN9beTodyoLn3HhE5gxBMpXSQG9MvhubfgRctpBFKkcd83-_ug9GGFGsa5KJXt3VV_PuYkUORvFXq4ObYyfzcCrDId7Rd498P4NuNWz5cT0de78evmf-uX4gHws3Cl9Q8bJE32_1lUZXSLDYObatmkZ3_m6p9AuHKTry9I0qKmlZ7xsckgwfRdv51CEHBHlB_DkOrgYW7jRqvixSwTUbn5Ye',
    analyst: '研报中心 · 演示封面',
    tagClass: `${tagBaseClass} bg-red-100 text-tertiary`
  }
]

const reports = computed(() => {
  if (!realReports.value.length) {
    return defaultReports
  }

  return realReports.value.map((report) => {
    const showcase = getReportShowcase(report.stockCode)

    return {
      tag: showcase?.tag || '深度研报',
      date: formatReportDate(report.createTime),
      title: `${report.stockName}（${report.stockCode}）${report.year}年度研究报告`,
      summary: report.summary || '点击查看完整研报内容',
      alt: report.stockName || report.stockCode,
      image: showcase?.image || null,
      analyst: showcase?.analyst || '投研团队 · 深度覆盖',
      tagClass: `${tagBaseClass} bg-primary/10 text-primary`,
      id: report.id
    }
  })
})

onMounted(async () => {
  if (!userStore.isLoggedIn) {
    return
  }

  loading.value = true

  try {
    const result = await getResearchReports({ page: 1, size: 2, sort: 'latest' })
    realReports.value = Array.isArray(result?.records) ? result.records : []
  } catch {
    realReports.value = []
  } finally {
    loading.value = false
  }
})

function formatReportDate(createTime) {
  if (!createTime) {
    return ''
  }

  return new Date(createTime).toLocaleDateString('zh-CN')
}

function reportLink(report) {
  return report.id ? `/reports?id=${report.id}` : '/reports'
}
</script>
