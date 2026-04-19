<template>
  <RouterView v-if="isBlankLayout" />
  <div v-else class="app-shell">
    <AppHeader />
    <RouterView />
    <AppFooter />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppFooter from '@/components/AppFooter.vue'
import AppHeader from '@/components/AppHeader.vue'

const route = useRoute()
const isBlankLayout = computed(() => route.meta.layout === 'blank')
</script>
