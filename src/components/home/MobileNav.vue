<template>
  <nav class="md:hidden fixed bottom-0 left-0 right-0 bg-white/95 backdrop-blur-md border-t border-outline-variant/10 px-6 py-3 flex justify-between items-center z-50" aria-label="移动端主导航">
    <RouterLink
      v-for="item in items"
      :key="item.to"
      :to="item.to"
      class="flex flex-col items-center transition-colors"
      :class="item.active ? 'text-primary' : 'text-secondary'"
    >
      <component :is="item.icon" class="w-5 h-5" />
      <span class="text-[10px] mt-1" :class="{ 'font-bold': item.active }">{{ item.label }}</span>
    </RouterLink>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Home, LineChart, Compass, User } from 'lucide-vue-next'

const route = useRoute()

const items = computed(() => [
  { label: '首页', to: '/', icon: Home, active: route.path === '/' },
  { label: '行情', to: '/screener', icon: LineChart, active: route.path.startsWith('/screener') },
  { label: '发现', to: '/search', icon: Compass, active: route.path.startsWith('/search') },
  { label: '我的', to: '/user', icon: User, active: route.path.startsWith('/user') }
])
</script>
