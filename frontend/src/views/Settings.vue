<template>
  <div>
    <div class="page-header">
      <div>
        <h1>设置</h1>
      </div>
      <el-button type="primary" :loading="saving" @click="onSave">保存</el-button>
    </div>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="mb-16" />

    <div v-loading="loading" class="settings-body">
      <section class="block">
        <h2>子账号审批</h2>
        <el-form label-width="200px">
          <el-form-item label="允许子账号自行审批">
            <el-switch v-model="form.subCanApprove" />
            <span class="hint">关闭时全部工单均需主账号审批；开启后可按类型配置金额阈值</span>
          </el-form-item>
        </el-form>
      </section>

      <template v-if="form.subCanApprove">
        <section class="block">
          <h2>瑕疵工单</h2>
          <el-form label-width="200px">
            <el-form-item label="主账号审批">
              <el-radio-group v-model="form.defectMainRequired">
                <el-radio :label="false">不需要主账号审批</el-radio>
                <el-radio :label="true">关联 SKU 金额大于阈值时需主账号审批</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="form.defectMainRequired" label="金额阈值（元）">
              <el-input-number
                v-model="form.defectThreshold"
                :min="0"
                :precision="2"
                :step="10"
                controls-position="right"
              />
            </el-form-item>
          </el-form>
        </section>

        <section class="block">
          <h2>补发工单</h2>
          <el-form label-width="200px">
            <el-form-item label="主账号审批">
              <el-radio-group v-model="form.reshipMainRequired">
                <el-radio :label="false">不需要主账号审批</el-radio>
                <el-radio :label="true">关联 SKU 金额大于阈值时需主账号审批</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="form.reshipMainRequired" label="金额阈值（元）">
              <el-input-number
                v-model="form.reshipThreshold"
                :min="0"
                :precision="2"
                :step="10"
                controls-position="right"
              />
            </el-form-item>
          </el-form>
        </section>

        <section class="block">
          <h2>打款工单</h2>
          <el-form label-width="200px">
            <el-form-item label="主账号审批">
              <el-radio-group v-model="form.paymentMainRequired">
                <el-radio :label="false">不需要主账号审批</el-radio>
                <el-radio :label="true">打款金额大于阈值时需主账号审批</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item v-if="form.paymentMainRequired" label="金额阈值（元）">
              <el-input-number
                v-model="form.paymentThreshold"
                :min="0"
                :precision="2"
                :step="10"
                controls-position="right"
              />
            </el-form-item>
          </el-form>
        </section>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { getUser } from '../api/auth'

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const error = ref('')

const form = reactive({
  subCanApprove: false,
  defectMainRequired: true,
  defectThreshold: 0,
  reshipMainRequired: true,
  reshipThreshold: 0,
  paymentMainRequired: true,
  paymentThreshold: 0,
})

function ensureMain() {
  if (getUser()?.accountType !== 'MAIN') {
    ElMessage.warning('仅主账号可访问设置')
    router.replace('/orders')
    return false
  }
  return true
}

async function fetchSettings() {
  if (!ensureMain()) return
  loading.value = true
  error.value = ''
  try {
    const { data } = await http.get('/api/settings/approval')
    form.subCanApprove = !!data?.subCanApprove
    form.defectMainRequired = data?.defectMainRequired !== false
    form.defectThreshold = Number(data?.defectThreshold ?? 0)
    form.reshipMainRequired = data?.reshipMainRequired !== false
    form.reshipThreshold = Number(data?.reshipThreshold ?? 0)
    form.paymentMainRequired = data?.paymentMainRequired !== false
    form.paymentThreshold = Number(data?.paymentThreshold ?? 0)
  } catch (e) {
    error.value = e?.response?.data?.message || e.message || '加载设置失败'
  } finally {
    loading.value = false
  }
}

async function onSave() {
  if (!ensureMain()) return
  saving.value = true
  error.value = ''
  try {
    await http.put('/api/settings/approval', {
      subCanApprove: form.subCanApprove,
      defectMainRequired: form.defectMainRequired,
      defectThreshold: form.defectThreshold,
      reshipMainRequired: form.reshipMainRequired,
      reshipThreshold: form.reshipThreshold,
      paymentMainRequired: form.paymentMainRequired,
      paymentThreshold: form.paymentThreshold,
    })
    ElMessage.success('设置已保存')
  } catch (e) {
    error.value = e?.response?.data?.message || e.message || '保存失败'
    ElMessage.error(error.value)
  } finally {
    saving.value = false
  }
}

onMounted(fetchSettings)
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.page-header h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 650;
  color: #111827;
}

.mb-16 {
  margin-bottom: 16px;
}

.settings-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.block {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 18px 20px 6px;
}

.block h2 {
  margin: 0 0 12px;
  font-size: 15px;
  font-weight: 600;
  color: #111827;
}

.hint {
  margin-left: 12px;
  font-size: 12px;
  color: #6b7280;
}

:deep(.el-form-item) {
  margin-bottom: 16px;
}
</style>
