<template>
  <!-- 顶部状态栏 -->
  <header class="app-header">
    <div class="header-left">
      <div class="level-badge">
        <span>{{ userLevel }}</span>
      </div>
      <h1 class="header-title">Zayne AI</h1>
    </div>
    <div class="header-right">
      <div class="xp-info">
        <span class="xp-icon">🏅</span>
        <span class="xp-text">{{ userXp }} / {{ (userLevel) * 500 }} XP</span>
      </div>
      <div class="xp-bar">
        <i :style="{ width: xpPct + '%' }"></i>
      </div>
    </div>
  </header>

  <!-- 路由出口 -->
  <main class="page-body">
    <router-view v-slot="{ Component }">
      <keep-alive include="Index">
        <component :is="Component" />
      </keep-alive>
    </router-view>
  </main>

  <!-- 底部导航栏 -->
  <nav class="app-tabbar">
    <router-link to="/" class="tab-item" :class="{ active: route.path === '/' }">
      <span class="tab-icon">🏠</span>
      <span class="tab-label">学习</span>
    </router-link>
    <router-link to="/profile" class="tab-item" :class="{ active: route.path === '/profile' }">
      <span class="tab-icon">👤</span>
      <span class="tab-label">我的</span>
    </router-link>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()

// 等级 / XP：取 userStore.userInfo；未登录显示 1 / 0
const userLevel = computed(() => {
  if (userStore.userInfo?.total_xp == null) return 1
  return 1 + Math.floor(userStore.userInfo.total_xp / 500)
})
const userXp = computed(() => {
  if (userStore.userInfo?.total_xp == null) return 0
  return userStore.userInfo.total_xp
})
// 单级进度：每 500 XP 升一级
const xpPct = computed(() => {
  const total = userXp.value
  const mod = total % 500
  return Math.round((mod / 500) * 100)
})
</script>

<style scoped>
/* ===== 顶部状态栏 ===== */
.app-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  max-width: 480px;
  margin: 0 auto;
  height: 56px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-bottom: 1px solid #e1e2e4;
  z-index: 200;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.level-badge {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: rgba(7, 193, 96, 0.12);
  color: #005225;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  border: 1px solid #45e17c;
}

.header-title {
  font-size: 16px;
  font-weight: 700;
  color: #191c1e;
  margin: 0;
  white-space: nowrap;
}

.header-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
  min-width: 0;
}

.xp-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  color: #005225;
  font-weight: 600;
  white-space: nowrap;
}

.xp-icon { font-size: 12px; }

.xp-text {
  font-size: 11px;
}

.xp-bar {
  width: 80px;
  height: 6px;
  background: #e1e2e4;
  border-radius: 3px;
  overflow: hidden;
}

.xp-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #07c160, #45e17c);
  border-radius: 3px;
  transition: width 0.3s;
}

/* 路由主体 */
.page-body {
  padding-top: 56px;
  padding-bottom: 64px;
  position: relative;
  z-index: 1;
  min-height: 100vh;
  background: #f8f9fb;
}

/* ===== 底部导航栏 ===== */
.app-tabbar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  max-width: 480px;
  margin: 0 auto;
  height: 64px;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border-top: 1px solid #e1e2e4;
  z-index: 100;
  display: flex;
  padding-bottom: env(safe-area-inset-bottom);
}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  color: #6c7b6c;
  text-decoration: none;
  font-size: 11px;
  transition: color 0.2s;
  cursor: pointer;
}

.tab-item.active {
  color: #07c160;
}

.tab-icon {
  font-size: 22px;
  line-height: 1;
}

.tab-label {
  font-size: 11px;
  font-weight: 500;
}

.tab-item.active .tab-label {
  font-weight: 700;
}
</style>
