<template>
  <div class="page-container user-center-view">
    <section v-if="userStore.userInfo" class="card user-card">
      <span class="user-avatar">{{ userStore.userInfo.name.charAt(0) }}</span>
      <div>
        <h1>{{ userStore.userInfo.name }}</h1>
        <p>注册时间：{{ userStore.userInfo.registerDate || '--' }}</p>
      </div>
    </section>

    <section class="section-block">
      <h2>我的收藏</h2>
      <div v-if="userStore.favoritesLoading" class="status-block">正在加载收藏...</div>
      <div v-else-if="userStore.favorites.length" class="favorites-grid">
        <div v-for="item in userStore.favorites" :key="item.code" class="card favorite-card">
          <div>
            <h3>{{ item.name }}</h3>
            <p>{{ formatStockSymbol(item.code) }}</p>
          </div>
          <div class="favorite-actions">
            <button class="link-btn" type="button" @click="goToDetail(item.code)">查看详情</button>
            <button class="link-btn danger" type="button" @click="handleRemoveFavorite(item.code)">取消收藏</button>
          </div>
        </div>
      </div>
      <p v-else class="status-block">暂无收藏</p>
    </section>

    <section class="section-block">
      <h2>历史查询</h2>
      <div class="card">
        <div v-if="userStore.historyLoading" class="status-block">正在加载历史记录...</div>
        <div v-else-if="!historyData.length" class="status-block">暂无历史记录</div>
        <table v-else class="history-table">
          <thead>
            <tr>
              <th>查询时间</th>
              <th>股票名称</th>
              <th>股票代码</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in historyData" :key="record.code + record.time + (record.keyword || '')">
              <td>{{ record.time }}</td>
              <td>{{ record.name }}</td>
              <td>{{ formatStockSymbol(record.code) }}</td>
              <td><button class="link-btn" type="button" @click="goToDetail(record.code)">查看详情</button></td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <p v-if="userStore.userDataError" class="status-block error">{{ userStore.userDataError }}</p>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user.js'
import { notifyError } from '@/utils/notify.js'
import { formatStockSymbol } from '@/utils/format.js'

const router = useRouter()
const userStore = useUserStore()
const historyData = computed(() => userStore.history)

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

async function handleRemoveFavorite(code) {
  try {
    await userStore.removeFavorite(code)
  } catch (error) {
    userStore.userDataError = error?.message || '取消收藏失败'
    notifyError(userStore.userDataError)
  }
}

onMounted(() => {
  userStore.refreshUserData()
})
</script>

<style scoped>
.user-center-view {
  display: grid;
  gap: 24px;
}

.user-card {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-avatar {
  width: 64px;
  height: 64px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--color-primary);
  color: #fff;
  font-size: 24px;
  font-weight: 700;
}

.favorites-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 16px;
}

.favorite-card {
  display: grid;
  gap: 12px;
}

.favorite-actions {
  display: flex;
  gap: 12px;
}

.link-btn {
  color: var(--color-primary);
}

.link-btn.danger {
  color: var(--color-up);
}

.history-table {
  width: 100%;
}

.history-table th,
.history-table td {
  padding: 12px 16px;
  text-align: left;
  border-bottom: 1px solid var(--color-border-light);
}
</style>
