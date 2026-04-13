<template>
  <div id="layout" :class="currentLayoutClass">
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
const currentLayoutClass = computed(() =>
  currentLayout.value === 'blank' ? 'layout-blank' : 'layout-application'
)
</script>

<style scoped>
#layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.layout-application {
  background:
    radial-gradient(circle at top, rgba(36, 87, 245, 0.08), transparent 32%),
    linear-gradient(180deg, #f7faff 0%, #eef3fb 100%);
}

.app-main {
  flex: 1;
}
</style>
