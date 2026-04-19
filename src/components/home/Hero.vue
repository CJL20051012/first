<template>
  <section class="relative bg-primary-container rounded-xl p-12 overflow-hidden shadow-lg">
    <div class="absolute right-0 top-0 w-1/3 h-full opacity-10 pointer-events-none">
      <TrendingUp class="w-80 h-80 absolute -right-10 -top-10 text-white" />
    </div>
    <div class="relative z-10 max-w-2xl">
      <h1
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0 }"
        class="text-3xl font-extrabold text-white mb-2 leading-tight font-headline"
      >
        挖掘财务数据背后的真实价值
      </h1>
      <p
        v-motion
        :initial="{ opacity: 0, y: 20 }"
        :enter="{ opacity: 1, y: 0, transition: { delay: 100 } }"
        class="text-white/80 mb-8 font-medium"
      >
        利用AI驱动的智能分析，重塑您的投资研究流
      </p>
      <form
        class="flex bg-white/10 backdrop-blur-md rounded-lg p-1.5 focus-within:bg-white transition-all group shadow-2xl border border-white/20"
        @submit.prevent="handleSearch"
      >
        <Search class="self-center ml-4 text-white group-focus-within:text-primary w-5 h-5" />
        <input
          v-model.trim="searchQuery"
          class="flex-1 bg-transparent border-none text-white focus:ring-0 placeholder-white/60 focus:text-slate-900 px-4 py-3 text-sm outline-none"
          placeholder="输入股票代码或名称，如：600519 贵州茅台"
          type="text"
        />
        <button
          class="bg-white text-primary px-8 font-bold text-sm rounded-lg hover:bg-slate-100 transition-colors"
          type="submit"
        >
          智能搜索
        </button>
      </form>
    </div>
    <div class="mt-8 pt-8 border-t border-white/10 flex flex-wrap gap-6 items-center">
      <span class="text-white/60 text-xs font-bold tracking-widest">今日焦点 DAILY FOCUS</span>
      <div class="flex flex-wrap gap-4">
        <button
          v-for="(tag, i) in tags"
          :key="i"
          type="button"
          class="px-3 py-1 bg-white/5 rounded-sm text-xs text-white hover:bg-white/10 cursor-pointer transition-colors"
          @click="searchByTag(tag)"
        >
          {{ tag }}
        </button>
      </div>
    </div>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Search, TrendingUp } from 'lucide-vue-next'
import { notifyInfo } from '@/utils/notify.js'
import { routeBySearchKeyword } from '@/utils/search-navigation.js'

const router = useRouter()
const searchQuery = ref('')
const tags = ['半导体设备订单放缓', '锂电产业链回暖', '某龙头药企年报解读']
function handleSearch() {
  routeBySearchKeyword(router, searchQuery.value, notifyInfo)
}

function searchByTag(tag) {
  searchQuery.value = tag
  handleSearch()
}
</script>
