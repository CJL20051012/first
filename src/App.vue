<template>
  <div id="layout">
    <AppHeader v-if="currentLayout !== 'blank'" />
    <main class="app-main">
      <router-view />
    </main>
    <AppFooter v-if="currentLayout !== 'blank'" />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import AppHeader from '@/components/AppHeader.vue'
import AppFooter from '@/components/AppFooter.vue'

const route = useRoute()
const currentLayout = computed(() => route.meta.layout || 'default')
</script>

<style scoped>
#layout {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.app-main {
  flex: 1;
}
</style>
