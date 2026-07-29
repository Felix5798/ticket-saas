<template>
  <div class="login-page">
    <div class="login-card">
      <h1>客服工单系统</h1>
      <p class="sub">租户登录（主账号 / 子账号）</p>

      <el-form :model="form" @submit.prevent>
        <el-form-item label="企业邮箱">
          <el-input v-model="form.email" placeholder="name@company.com" clearable />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
        </el-form-item>
        <el-button type="primary" class="btn" :loading="loading" @click="onLogin">登录</el-button>
      </el-form>

      <div class="tips">
        <div>演示账号（密码均为 123456）：</div>
        <div>主账号：boss@youyicang.com（优衣仓）</div>
        <div>子账号：staff@youyicang.com（优衣仓）</div>
        <div>主账号：boss@chaoliu.com（潮流服饰）</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { setAuth } from '../api/auth'

const router = useRouter()
const loading = ref(false)
const form = reactive({
  email: 'boss@youyicang.com',
  password: '123456',
})

async function onLogin() {
  if (!form.email || !form.password) {
    ElMessage.warning('请输入邮箱和密码')
    return
  }
  loading.value = true
  try {
    const { data } = await http.post('/api/auth/login', {
      email: form.email.trim(),
      password: form.password,
    })
    setAuth(data)
    ElMessage.success('登录成功')
    router.replace('/orders')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background:
    radial-gradient(circle at 20% 20%, rgba(37, 99, 235, 0.18), transparent 40%),
    radial-gradient(circle at 80% 0%, rgba(16, 185, 129, 0.16), transparent 35%),
    linear-gradient(180deg, #eef2f7 0%, #f7f8fa 100%);
}

.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 28px 28px 22px;
  box-shadow: 0 10px 30px rgba(15, 23, 42, 0.06);
}

.login-card h1 {
  margin: 0;
  font-size: 24px;
  color: #111827;
}

.sub {
  margin: 8px 0 20px;
  color: #6b7280;
  font-size: 14px;
}

.btn {
  width: 100%;
  margin-top: 4px;
}

.tips {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed #e5e7eb;
  color: #6b7280;
  font-size: 12px;
  line-height: 1.7;
}
</style>
