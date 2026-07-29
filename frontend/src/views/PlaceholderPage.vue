<template>
  <div class="placeholder">
    <h1>{{ title }}</h1>
    <p>功能建设中，敬请期待</p>
  </div>
</template>

<script setup>
defineProps({
  title: {
    type: String,
    default: '页面',
  },
})
</script>

<style scoped>
.placeholder {
  padding: 48px 24px;
  text-align: center;
  color: #6b7280;
}

.placeholder h1 {
  margin: 0 0 8px;
  font-size: 22px;
  color: #1f2a37;
}

.placeholder p {
  margin: 0;
  font-size: 14px;
}
</style>
