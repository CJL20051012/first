<template>
  <header class="app-header">
    <button class="logo-btn" type="button" @click="router.push('/')">财报智读</button>

    <form class="search-form" @submit.prevent="handleSearch">
      <input
        v-model="searchCode"
        class="search-input"
        type="text"
        placeholder="输入股票代码或公司名称"
      />
      <button class="search-btn" type="submit">搜索</button>
    </form>

    <nav class="header-actions">
      <router-link class="nav-link" to="/compare">对比</router-link>
      <template v-if="userStore.isLoggedIn">
        <button class="user-chip" type="button" @click="router.push('/user')">
          <span class="avatar">{{ avatarText }}</span>
          <span class="username">{{ userStore.userInfo?.name || '我的' }}</span>
        </button>
      </template>
      <template v-else>
        <button class="login-btn" type="button" @click="router.push('/login')">登录 / 注册</button>
      </template>
    </nav>
  </header>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user.js'

const router = useRouter()
const userStore = useUserStore()
const searchCode = ref('')
const exactCodePattern = /^[0-9]{6}$/
const avatarText = computed(() => userStore.userInfo?.name?.charAt(0) || '?')

function handleSearch() {
  const keyword = searchCode.value.trim()
  if (!keyword) {
    return
  }

  if (exactCodePattern.test(keyword)) {
    router.push(`/stock/${keyword}`)
    return
  }

  router.push(`/search?q=${encodeURIComponent(keyword)}`)
}
</script>

<style scoped>
.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 64px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid var(--color-border-light);
}

.logo-btn {
  font-size: 20px;
  font-weight: 700;
  color: var(--color-primary);
}

.search-form {
  flex: 1;
  max-width: 520px;
  display: flex;
  align-items: center;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  overflow: hidden;
  background: #fff;
}

.search-input {
  flex: 1;
  padding: 10px 14px;
}

.search-btn {
  padding: 10px 18px;
  background: var(--color-primary);
  color: #fff;
  font-weight: 600;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.nav-link,
.login-btn {
  color: var(--color-text-secondary);
  font-size: 14px;
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.avatar {
  width: 32px;
  height: 32px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--color-primary);
  color: #fff;
  font-weight: 600;
}

.username {
  font-size: 14px;
}

@media (max-width: 768px) {
  .app-header {
    height: auto;
    padding: 12px 16px;
    flex-wrap: wrap;
  }

  .search-form {
    order: 3;
    width: 100%;
    max-width: none;
  }
}
</style>
