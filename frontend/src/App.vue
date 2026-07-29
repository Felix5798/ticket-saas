<template>
  <div v-if="isLoginPage" class="login-wrap">
    <router-view />
  </div>
  <div v-else class="layout">
    <aside class="sidebar">
      <div class="brand">乐播ERP</div>
      <nav class="side-nav">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: isActive(item.path) }"
        >
          <span class="nav-label">{{ item.label }}</span>
        </router-link>
      </nav>
    </aside>

    <div class="content">
      <header class="topbar">
        <div class="page-crumb">{{ currentMenuLabel }}</div>
        <div class="user-box">
          <div class="user-meta">
            <div class="name">账号：{{ accountName }}</div>
            <div class="tenant">租户：{{ tenantName }}</div>
          </div>
          <button type="button" class="logout-btn" @click="onLogout">退出</button>
        </div>
      </header>
      <main class="main">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from './api/http'
import { clearAuth, getUser } from './api/auth'

const route = useRoute()
const router = useRouter()

const menus = computed(() => {
  const base = [
    { path: '/orders', label: '订单' },
    { path: '/tickets', label: '工单' },
    { path: '/logistics', label: '物流' },
    { path: '/finance', label: '财务' },
  ]
  if (user.value?.accountType === 'MAIN') {
    base.push({ path: '/settings', label: '设置' })
  }
  return base
})

const user = ref(getUser())

const isLoginPage = computed(() => route.path === '/login')
const accountName = computed(() => user.value?.displayName || user.value?.email || '-')
const tenantName = computed(() => user.value?.tenantName || '-')
const currentMenuLabel = computed(() => {
  const hit = menus.value.find((m) => route.path === m.path || route.path.startsWith(m.path + '/'))
  return hit?.label || ''
})

function refreshUser() {
  user.value = getUser()
}

watch(
  () => route.path,
  () => {
    if (!isLoginPage.value) {
      refreshUser()
    }
  },
  { immediate: true },
)

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}

async function onLogout() {
  try {
    await http.post('/api/auth/logout')
  } catch (e) {
    // ignore
  }
  clearAuth()
  user.value = null
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
}

.layout {
  display: flex;
  min-height: 100vh;
  background: #f3f4f6;
}

.sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #111827;
  color: #fff;
  display: flex;
  flex-direction: column;
}

.brand {
  padding: 22px 20px 18px;
  font-size: 17px;
  font-weight: 650;
  letter-spacing: 0.02em;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.side-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 10px;
}

.nav-item {
  display: block;
  padding: 11px 14px;
  border-radius: 8px;
  color: #9ca3af;
  text-decoration: none;
  font-size: 14px;
  transition: background 0.15s ease, color 0.15s ease;
}

.nav-item:hover {
  color: #e5e7eb;
  background: rgba(255, 255, 255, 0.06);
}

.nav-item.active {
  color: #fff;
  background: rgba(37, 99, 235, 0.9);
}

.content {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 56px;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
}

.page-crumb {
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.user-box {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-meta {
  text-align: right;
  line-height: 1.35;
}

.name {
  font-size: 13px;
  font-weight: 600;
  color: #111827;
}

.tenant {
  font-size: 12px;
  color: #6b7280;
}

.logout-btn {
  border: 1px solid #e5e7eb;
  background: #fff;
  color: #4b5563;
  font-size: 13px;
  padding: 6px 12px;
  border-radius: 6px;
  cursor: pointer;
  line-height: 1.2;
}

.logout-btn:hover {
  border-color: #d1d5db;
  color: #111827;
  background: #f9fafb;
}

.main {
  flex: 1;
  padding: 20px 24px 28px;
  max-width: 1400px;
  width: 100%;
  box-sizing: border-box;
}
</style>
