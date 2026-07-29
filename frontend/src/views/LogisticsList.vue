<template>
  <div>
    <div class="page-header">
      <div>
        <h1>物流</h1>
      </div>
    </div>

    <el-form :inline="true" :model="query" class="filter-form" @submit.prevent>
      <el-form-item label="订单ID">
        <el-input v-model="query.orderId" clearable placeholder="订单ID" style="width: 140px" />
      </el-form-item>
      <el-form-item label="工单号">
        <el-input v-model="query.ticketNo" clearable placeholder="工单号" style="width: 180px" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.shipmentStatus" clearable placeholder="全部" style="width: 120px">
          <el-option label="待发货" value="待发货" />
          <el-option label="发货成功" value="发货成功" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="mb-16" />

    <el-table v-loading="loading" :data="records" stripe border style="width: 100%">
      <el-table-column prop="shipmentId" label="发货ID" width="90" />
      <el-table-column prop="recordType" label="类型" width="90">
        <template #default="{ row }">
          <el-tag type="primary" size="small">{{ row.recordType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="shipmentStatus" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="row.shipmentStatus === '发货成功' ? 'success' : 'warning'" size="small">
            {{ row.shipmentStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderId" label="订单ID" width="110" />
      <el-table-column prop="ticketNo" label="工单号" min-width="160" />
      <el-table-column prop="operatorName" label="操作人" width="100">
        <template #default="{ row }">{{ row.operatorName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="shippedAt" label="发货时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.shippedAt) }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.shipmentStatus === '待发货'"
            type="primary"
            link
            :loading="actionId === row.shipmentId"
            @click="doShip(row)"
          >
            发货
          </el-button>
          <span v-else class="done-text">发货成功</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-sizes="[10, 20, 50]"
        @current-change="fetchList"
        @size-change="onSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const route = useRoute()
const records = ref([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)
const actionId = ref(null)

const query = reactive({
  orderId: '',
  ticketNo: '',
  shipmentStatus: '',
})

function applyRouteQuery() {
  if (route.query.orderId) {
    query.orderId = String(route.query.orderId)
  }
  if (route.query.ticketNo) {
    query.ticketNo = String(route.query.ticketNo)
  }
}

async function fetchList() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await http.get('/api/logistics', {
      params: {
        orderId: query.orderId || undefined,
        ticketNo: query.ticketNo || undefined,
        shipmentStatus: query.shipmentStatus || undefined,
        page: page.value,
        size: size.value,
      },
    })
    records.value = data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    error.value = e?.response?.data?.message || e.message || '加载发货记录失败'
  } finally {
    loading.value = false
  }
}

async function doShip(row) {
  actionId.value = row.shipmentId
  try {
    await http.post(`/api/logistics/${row.shipmentId}/ship`)
    ElMessage.success('发货成功，工单已完结')
    await fetchList()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '发货失败')
  } finally {
    actionId.value = null
  }
}

function onSearch() {
  page.value = 1
  fetchList()
}

function onReset() {
  query.orderId = ''
  query.ticketNo = ''
  query.shipmentStatus = ''
  page.value = 1
  fetchList()
}

function onSizeChange() {
  page.value = 1
  fetchList()
}

function formatTime(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 19)
}

watch(
  () => route.query,
  () => {
    applyRouteQuery()
    page.value = 1
    fetchList()
  },
)

onMounted(() => {
  applyRouteQuery()
  fetchList()
})
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
}
.page-header h1 {
  margin: 0 0 6px;
  font-size: 22px;
  color: #1f2a37;
}
.page-header p {
  margin: 0;
  color: #6b7280;
  font-size: 14px;
}
.filter-form {
  margin-bottom: 12px;
  padding: 12px 12px 0;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}
.mb-16 {
  margin-bottom: 16px;
}
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
.done-text {
  color: #9ca3af;
  font-size: 12px;
}
</style>
