<template>
  <footer class="bg-surface-container-low border-t border-outline-variant/15 mt-20">
    <div class="max-w-7xl mx-auto py-16 px-8 flex flex-col items-center space-y-8">
      <div class="font-bold text-primary text-xl tracking-tight font-headline">财报智读 FINANCIAL INTELLIGENCE</div>
      <div class="flex flex-wrap justify-center gap-8 text-xs font-medium text-slate-500">
        <button
          v-for="link in links"
          :key="link"
          class="hover:text-primary transition-colors"
          type="button"
          @click="showFooterNotice(link)"
        >
          {{ link }}
        </button>
      </div>
      <div class="text-center space-y-2">
        <p class="text-[10px] text-secondary uppercase tracking-[0.2em] opacity-60 font-bold">Professional Data Intelligence for Elite Investors</p>
        <p class="text-xs text-slate-400">© 2024 财报智读 Financial Intelligence Editorial. All rights reserved.</p>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { notifyInfo } from '@/utils/notify.js'

const links = ['关于我们', '免责声明', '研究方法', '联系我们', 'API 文档']

function showFooterNotice(link) {
  notifyInfo(`${link}页面暂未开放，可先使用选股、对比和研报中心`)
}
</script>
