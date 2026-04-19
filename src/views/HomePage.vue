<template>
  <div class="min-h-screen bg-surface flex flex-col">
    <MarketStrip />

    <main class="max-w-[1920px] mx-auto w-full grid grid-cols-12 gap-8 px-8 py-10 flex-1">
      <div class="col-span-12 lg:col-span-9 space-y-12">
        <Hero />
        <Shortcuts />
        <ResearchReports />
        <BentoGrid />
      </div>

      <div class="col-span-12 lg:col-span-3">
        <Sidebar />
      </div>
    </main>

    <Footer />
    <MobileNav />
  </div>
</template>

<script setup>
import MarketStrip from '@/components/home/MarketStrip.vue'
import Hero from '@/components/home/Hero.vue'
import Shortcuts from '@/components/home/Shortcuts.vue'
import ResearchReports from '@/components/home/ResearchReports.vue'
import BentoGrid from '@/components/home/BentoGrid.vue'
import Sidebar from '@/components/home/Sidebar.vue'
import Footer from '@/components/home/Footer.vue'
import MobileNav from '@/components/home/MobileNav.vue'
</script>
