<template>
  <div class="layout">
    <header class="topbar">
      <div class="brand">客服工单系统</div>
      <nav class="nav">
        <router-link to="/orders">订单列表</router-link>
        <router-link to="/tickets">工单列表</router-link>
      </nav>
    </header>
    <main class="main">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout {
  min-height: 100vh;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 14px 28px;
  background: #1f2a37;
  color: #fff;
}

.brand {
  font-size: 18px;
  font-weight: 650;
  letter-spacing: 0.02em;
}

.nav {
  display: flex;
  gap: 8px;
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

.main {
  max-width: 1280px;
  margin: 0 auto;
  padding: 24px;
}
</style>
