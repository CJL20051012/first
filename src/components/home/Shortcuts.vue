<template>
  <section class="grid grid-cols-2 lg:grid-cols-4 gap-6">
    <RouterLink
      v-for="(item, i) in items"
      :key="i"
      :to="item.to"
      v-motion
      :initial="{ opacity: 1, y: 0 }"
      :hover="{ y: -4 }"
      class="bg-surface-container-low p-6 rounded-xl flex items-center space-x-4 hover:bg-surface-container-high transition-colors cursor-pointer border border-outline-variant/10 shadow-sm"
    >
      <div class="w-12 h-12 bg-primary/10 rounded-lg flex items-center justify-center">
        <component :is="item.icon" class="w-6 h-6 text-primary" />
      </div>
      <div>
        <div class="font-bold text-sm">{{ item.title }}</div>
        <div class="text-xs text-secondary mt-1">{{ item.desc }}</div>
      </div>
    </RouterLink>
  </section>
</template>

<script setup>
import { Filter, ArrowLeftRight, FileText, Zap } from 'lucide-vue-next'

const items = [
  { icon: Filter, title: '智能选股器', desc: '150+ 选股因子', to: '/screener' },
  { icon: ArrowLeftRight, title: '财务对比', desc: '多维数据透视', to: '/compare' },
  { icon: FileText, title: '研报中心', desc: '机构核心观点', to: '/reports' },
  { icon: Zap, title: 'AI 智库', desc: '秒级深度解析', to: '/compare' }
]
</script>
