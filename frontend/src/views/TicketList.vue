<template>
  <div>
    <div class="page-header">
      <div>
        <h1>工单列表</h1>
        <p>打款 / 瑕疵 / 补发 / 退货 · 客服处理队列</p>
      </div>
    </div>

    <el-form :inline="true" :model="query" class="filter-form" @submit.prevent>
      <el-form-item label="单号">
        <el-input v-model="query.ticketNo" clearable placeholder="工单号" style="width: 180px" />
      </el-form-item>
      <el-form-item label="订单ID">
        <el-input v-model="query.orderId" clearable placeholder="订单ID" style="width: 120px" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.ticketStatus" clearable placeholder="全部" style="width: 120px">
          <el-option label="待处理" value="待处理" />
          <el-option label="处理中" value="处理中" />
          <el-option label="已完成" value="已完成" />
          <el-option label="已关闭" value="已关闭" />
        </el-select>
      </el-form-item>
      <el-form-item label="平台">
        <el-select v-model="query.platformName" clearable placeholder="全部" style="width: 120px">
          <el-option label="淘宝" value="淘宝" />
          <el-option label="抖音" value="抖音" />
          <el-option label="小红书" value="小红书" />
          <el-option label="视频号" value="视频号" />
        </el-select>
      </el-form-item>
      <el-form-item label="店铺">
        <el-input v-model="query.shopKeyword" clearable placeholder="店铺ID/名称" style="width: 160px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="onSearch">查询</el-button>
        <el-button @click="onReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="mb-16" />

    <el-table v-loading="loading" :data="tickets" stripe border style="width: 100%">
      <el-table-column prop="ticketId" label="工单ID" width="90" />
      <el-table-column prop="ticketNo" label="工单号" min-width="170" />
      <el-table-column prop="ticketType" label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.ticketType)" size="small">{{ row.ticketType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ticketStatus" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.ticketStatus)" size="small">{{ row.ticketStatus }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderId" label="订单ID" width="110">
        <template #default="{ row }">
          <el-popover
            placement="right"
            :width="420"
            trigger="hover"
            @show="loadOrderDetail(row.orderId)"
          >
            <template #reference>
              <span class="order-id-link">{{ row.orderId }}</span>
            </template>
            <div v-loading="detailLoadingMap[row.orderId]" class="detail-pop">
              <template v-if="orderDetailMap[row.orderId]">
                <div class="detail-title">订单详情 #{{ orderDetailMap[row.orderId].orderId }}</div>
                <div class="detail-row"><span>金额</span><b>¥{{ formatMoney(orderDetailMap[row.orderId].amount) }}</b></div>
                <div class="detail-row"><span>运费</span><b>¥{{ formatMoney(orderDetailMap[row.orderId].shippingFee) }}</b></div>
                <div class="detail-row"><span>买家</span><b>{{ orderDetailMap[row.orderId].buyerName || '-' }}</b></div>
                <div class="detail-row"><span>手机号</span><b>{{ orderDetailMap[row.orderId].buyerMobile || '-' }}</b></div>
                <div class="detail-row"><span>地址</span><b class="wrap">{{ orderDetailMap[row.orderId].buyerAddress || '-' }}</b></div>
                <div class="detail-row"><span>平台</span><b>{{ orderDetailMap[row.orderId].platformName || '-' }}</b></div>
                <div class="detail-row"><span>店铺ID</span><b>{{ orderDetailMap[row.orderId].shopId || '-' }}</b></div>
                <div class="detail-row"><span>店铺</span><b>{{ orderDetailMap[row.orderId].shopName || '-' }}</b></div>
                <div class="detail-row"><span>状态</span><b>{{ orderDetailMap[row.orderId].orderStatus || '-' }}</b></div>
                <div class="detail-row"><span>下单时间</span><b>{{ formatTime(orderDetailMap[row.orderId].orderedAt) }}</b></div>
                <div v-if="orderDetailMap[row.orderId].reason" class="detail-row"><span>原因</span><b class="wrap">{{ orderDetailMap[row.orderId].reason }}</b></div>
                <div v-if="orderDetailMap[row.orderId].remark" class="detail-row"><span>备注</span><b class="wrap">{{ orderDetailMap[row.orderId].remark }}</b></div>
                <div class="detail-sku-title">SKU 列表</div>
                <ul class="sku-list">
                  <li v-for="item in orderDetailMap[row.orderId].items || []" :key="item.orderItemId">
                    {{ item.skuName }}（{{ item.skuId }}）× {{ item.quantity }} · ¥{{ formatMoney(item.unitPrice) }}
                  </li>
                  <li v-if="!(orderDetailMap[row.orderId].items || []).length" class="empty">暂无明细</li>
                </ul>
              </template>
              <div v-else-if="detailErrorMap[row.orderId]" class="empty">{{ detailErrorMap[row.orderId] }}</div>
              <div v-else class="empty">加载中...</div>
            </div>
          </el-popover>
        </template>
      </el-table-column>
      <el-table-column prop="platformName" label="平台" width="90" />
      <el-table-column prop="shopId" label="店铺ID" width="100" />
      <el-table-column prop="shopName" label="店铺名称" min-width="160" />
      <el-table-column prop="amount" label="金额" width="100">
        <template #default="{ row }">
          {{ row.amount == null ? '-' : `¥${formatMoney(row.amount)}` }}
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="140" show-overflow-tooltip />
      <el-table-column prop="handlerName" label="处理人" width="100">
        <template #default="{ row }">{{ row.handlerName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="170">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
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
        @current-change="fetchTickets"
        @size-change="onSizeChange"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import axios from 'axios'

const tickets = ref([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)

const orderDetailMap = reactive({})
const detailLoadingMap = reactive({})
const detailErrorMap = reactive({})

const query = reactive({
  ticketNo: '',
  orderId: '',
  ticketStatus: '',
  platformName: '',
  shopKeyword: '',
})

async function fetchTickets() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await axios.get('/api/tickets', {
      params: {
        ticketNo: query.ticketNo || undefined,
        orderId: query.orderId || undefined,
        ticketStatus: query.ticketStatus || undefined,
        platformName: query.platformName || undefined,
        shopName: query.shopKeyword || undefined,
        page: page.value,
        size: size.value,
      },
    })
    tickets.value = data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    error.value = e?.response?.data?.message || e.message || '加载工单失败，请确认后端已启动'
  } finally {
    loading.value = false
  }
}

async function loadOrderDetail(orderId) {
  if (orderDetailMap[orderId] || detailLoadingMap[orderId]) return
  detailLoadingMap[orderId] = true
  detailErrorMap[orderId] = ''
  try {
    const { data } = await axios.get(`/api/orders/${orderId}`)
    orderDetailMap[orderId] = data
  } catch (e) {
    detailErrorMap[orderId] = e?.response?.data?.message || e.message || '加载订单详情失败'
  } finally {
    detailLoadingMap[orderId] = false
  }
}

function onSearch() {
  page.value = 1
  fetchTickets()
}

function onReset() {
  query.ticketNo = ''
  query.orderId = ''
  query.ticketStatus = ''
  query.platformName = ''
  query.shopKeyword = ''
  page.value = 1
  fetchTickets()
}

function onSizeChange() {
  page.value = 1
  fetchTickets()
}

function formatMoney(v) {
  return Number(v || 0).toFixed(2)
}

function formatTime(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 19)
}

function typeTag(type) {
  const map = {
    打款: 'warning',
    瑕疵: 'danger',
    补发: 'primary',
    退货: 'info',
  }
  return map[type] || 'info'
}

function statusTag(status) {
  const map = {
    待处理: 'warning',
    处理中: 'primary',
    已完成: 'success',
    已关闭: 'info',
  }
  return map[status] || 'info'
}

onMounted(fetchTickets)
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

.order-id-link {
  color: #2563eb;
  cursor: pointer;
  border-bottom: 1px dashed #93c5fd;
}

.detail-pop {
  min-height: 72px;
}

.detail-title {
  margin-bottom: 10px;
  font-size: 14px;
  font-weight: 650;
  color: #111827;
}

.detail-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
  font-size: 13px;
  color: #4b5563;
}

.detail-row b {
  color: #111827;
  text-align: right;
  max-width: 260px;
}

.detail-row b.wrap {
  white-space: normal;
  word-break: break-all;
}

.detail-sku-title {
  margin: 10px 0 6px;
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.sku-list {
  margin: 0;
  padding-left: 18px;
  color: #4b5563;
  font-size: 13px;
  line-height: 1.6;
}

.empty {
  color: #9ca3af;
  font-size: 13px;
}
</style>
