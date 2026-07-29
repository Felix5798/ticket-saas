<template>
  <div v-if="isLoginPage" class="login-wrap">
    <router-view />
  </div>
  <div v-else class="layout">
    <header class="topbar">
      <div class="brand">客服工单系统</div>
      <nav class="nav">
        <router-link to="/orders">订单列表</router-link>
        <router-link to="/tickets">工单列表</router-link>
      </nav>
      <div class="user-box">
        <div class="user-meta">
          <div class="name">{{ user?.displayName || user?.email }}</div>
          <div class="tenant">
            {{ user?.tenantName }} · {{ accountTypeLabel }} · 租户ID {{ user?.tenantId }}
          </div>
        </div>
        <el-button size="small" @click="onLogout">退出</el-button>
      </div>
    </header>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from './api/http'
import { clearAuth, getUser } from './api/auth'

const route = useRoute()
const router = useRouter()

const isLoginPage = computed(() => route.path === '/login')
const user = computed(() => getUser())
const accountTypeLabel = computed(() => (user.value?.accountType === 'MAIN' ? '主账号' : '子账号'))

async function onLogout() {
  try {
    await http.post('/api/auth/logout')
  } catch (e) {
    // ignore
  }
  clearAuth()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
}

.layout {
  min-height: 100vh;
}

.topbar {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 14px 28px;
  background: #1f2a37;
  color: #fff;
}

.brand {
  font-size: 18px;
  font-weight: 650;
  letter-spacing: 0.02em;
  white-space: nowrap;
}

.nav {
  display: flex;
  gap: 8px;
  flex: 1;
}

.nav a {
  color: #d1d5db;
  text-decoration: none;
  padding: 8px 14px;
  border-radius: 8px;
  font-size: 14px;
}

.nav a.router-link-active {
  color: #fff;
  background: rgba(255, 255, 255, 0.12);
}

.user-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.user-meta {
  text-align: right;
}

.name {
  font-size: 13px;
  font-weight: 600;
}

.tenant {
  font-size: 12px;
  color: #9ca3af;
}

.main {
  max-width: 1280px;
  margin: 0 auto;
  padding: 24px;
}
</style>
