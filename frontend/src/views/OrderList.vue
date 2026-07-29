<template>
  <div>
    <div class="page-header">
      <div>
        <h1>订单列表</h1>
        <p>待付款/待发货不可开单；已发货仅补发；已签收/已完结开单进入售后中</p>
      </div>
    </div>

    <el-form :inline="true" :model="query" class="filter-form" @submit.prevent>
      <el-form-item label="单号">
        <el-input v-model="query.orderId" clearable placeholder="订单ID" style="width: 140px" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.orderStatus" clearable placeholder="全部" style="width: 120px">
          <el-option label="待付款" value="待付款" />
          <el-option label="待发货" value="待发货" />
          <el-option label="已发货" value="已发货" />
          <el-option label="已签收" value="已签收" />
          <el-option label="售后中" value="售后中" />
          <el-option label="已完结" value="已完结" />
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

    <el-table v-loading="loading" :data="orders" stripe border row-key="orderId" style="width: 100%">
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand-wrap">
            <h4>订单明细</h4>
            <el-table :data="row.items || []" size="small" border>
              <el-table-column prop="orderItemId" label="明细ID" width="100" />
              <el-table-column prop="parentId" label="父体ID" min-width="120" />
              <el-table-column prop="parentName" label="父体" min-width="140" />
              <el-table-column prop="skuId" label="SKU ID" min-width="150" />
              <el-table-column prop="skuName" label="SKU名称" min-width="200" />
              <el-table-column prop="quantity" label="数量" width="80" />
              <el-table-column prop="unitPrice" label="单价" width="100">
                <template #default="{ row: item }">¥{{ formatMoney(item.unitPrice) }}</template>
              </el-table-column>
            </el-table>
            <div class="meta">
              <span>地址：{{ row.buyerAddress }}</span>
              <span v-if="row.reason">原因：{{ row.reason }}</span>
              <span v-if="row.remark">备注：{{ row.remark }}</span>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="orderId" label="订单ID" width="100" />
      <el-table-column prop="platformName" label="平台" width="90" />
      <el-table-column prop="shopId" label="店铺ID" width="100" />
      <el-table-column prop="shopName" label="店铺名称" min-width="160" />
      <el-table-column prop="buyerName" label="买家" width="90" />
      <el-table-column prop="buyerMobile" label="手机号" width="130" />
      <el-table-column prop="amount" label="金额" width="100">
        <template #default="{ row }">¥{{ formatMoney(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="orderStatus" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.orderStatus)" size="small">{{ row.orderStatus }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderedAt" label="下单时间" min-width="170">
        <template #default="{ row }">{{ formatTime(row.orderedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="canCreateTicket(row)"
            type="primary"
            link
            @click="openCreate(row)"
          >
            创建工单
          </el-button>
          <span v-else class="disabled-tip">{{ createTicketTip(row) }}</span>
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
        @current-change="fetchOrders"
        @size-change="onSizeChange"
      />
    </div>

    <el-dialog v-model="dialogVisible" title="创建工单" width="760px" destroy-on-close>
      <el-form :model="form" label-width="96px">
        <el-form-item label="订单ID">
          <el-input :model-value="form.orderId" disabled />
        </el-form-item>
        <el-form-item label="工单类型" required>
          <el-select v-model="form.ticketType" placeholder="请选择" style="width: 100%" @change="syncPaymentAmount">
            <el-option
              v-for="opt in availableTicketTypes"
              :key="opt"
              :label="opt"
              :value="opt"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关联SKU">
          <div class="sku-picker">
            <el-table
              :data="skuRows"
              size="small"
              border
              max-height="280"
              @selection-change="onSkuSelectionChange"
            >
              <el-table-column type="selection" width="48" />
              <el-table-column label="父体" min-width="110">
                <template #default="{ row }">{{ row.parentName || '-' }}</template>
              </el-table-column>
              <el-table-column label="SKU" min-width="180">
                <template #default="{ row }">
                  <div>{{ row.skuName }}</div>
                  <div class="sku-id">{{ row.skuId }}</div>
                </template>
              </el-table-column>
              <el-table-column label="订单数量" width="90" align="center">
                <template #default="{ row }">{{ row.maxQuantity }}</template>
              </el-table-column>
              <el-table-column label="单价" width="90" align="right">
                <template #default="{ row }">¥{{ formatMoney(row.unitPrice) }}</template>
              </el-table-column>
              <el-table-column label="工单数量" width="130" align="center">
                <template #default="{ row }">
                  <el-input-number
                    v-model="row.quantity"
                    :min="1"
                    :max="row.maxQuantity"
                    :disabled="!selectedSkuMap[row.orderItemId]"
                    size="small"
                    controls-position="right"
                    style="width: 110px"
                    @change="syncPaymentAmount"
                  />
                </template>
              </el-table-column>
              <el-table-column label="金额" width="100" align="right">
                <template #default="{ row }">
                  ¥{{ formatMoney(row.unitPrice * (selectedSkuMap[row.orderItemId] ? row.quantity : 0)) }}
                </template>
              </el-table-column>
            </el-table>
            <div class="sku-tip">
              勾选 SKU 后可调整数量；金额=数量×单价
              <span v-if="form.ticketType === '打款'">；打款默认金额 ¥{{ formatMoney(selectedSkuTotal) }}</span>
            </div>
          </div>
        </el-form-item>
        <el-form-item v-if="form.ticketType === '打款'" label="金额">
          <el-input-number v-model="form.amount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="原因">
          <el-input v-model="form.reason" placeholder="请输入原因" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitTicket">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const router = useRouter()
const orders = ref([])
const loading = ref(false)
const submitting = ref(false)
const error = ref('')
const dialogVisible = ref(false)
const currentOrder = ref(null)
const page = ref(1)
const size = ref(10)
const total = ref(0)

const query = reactive({
  orderId: '',
  orderStatus: '',
  platformName: '',
  shopKeyword: '',
})

const form = reactive({
  orderId: null,
  ticketType: '瑕疵',
  reason: '',
  remark: '',
  amount: null,
})

const skuRows = ref([])
const selectedSkuMap = reactive({})

const ALL_TICKET_TYPES = ['补发', '瑕疵', '打款']

const availableTicketTypes = computed(() => {
  const status = currentOrder.value?.orderStatus
  if (status === '已发货') return ['补发']
  if (status === '已签收' || status === '已完结' || status === '售后中') return ALL_TICKET_TYPES
  return []
})

function canCreateTicket(row) {
  const s = row?.orderStatus
  return s === '已发货' || s === '已签收' || s === '已完结' || s === '售后中'
}

function createTicketTip(row) {
  const s = row?.orderStatus
  if (s === '待付款' || s === '待发货') return '当前状态不可开单'
  return '不可开单'
}

function buildSkuRows(items) {
  return (items || []).map((item) => {
    const maxQuantity = Number(item.quantity || 1)
    return {
      orderItemId: item.orderItemId,
      skuId: item.skuId,
      skuName: item.skuName,
      parentId: item.parentId,
      parentName: item.parentName,
      unitPrice: Number(item.unitPrice || 0),
      maxQuantity,
      quantity: maxQuantity,
    }
  })
}

const selectedSkuTotal = computed(() => {
  return skuRows.value.reduce((sum, row) => {
    if (!selectedSkuMap[row.orderItemId]) return sum
    return sum + Number(row.unitPrice || 0) * Number(row.quantity || 0)
  }, 0)
})

function syncPaymentAmount() {
  if (form.ticketType !== '打款') return
  form.amount = Number(selectedSkuTotal.value.toFixed(2))
}

function onSkuSelectionChange(rows) {
  Object.keys(selectedSkuMap).forEach((key) => {
    delete selectedSkuMap[key]
  })
  ;(rows || []).forEach((row) => {
    selectedSkuMap[row.orderItemId] = true
    if (!row.quantity || row.quantity < 1) {
      row.quantity = 1
    } else if (row.quantity > row.maxQuantity) {
      row.quantity = row.maxQuantity
    }
  })
  syncPaymentAmount()
}

async function fetchOrders() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await http.get('/api/orders', {
      params: {
        orderId: query.orderId || undefined,
        orderStatus: query.orderStatus || undefined,
        platformName: query.platformName || undefined,
        shopName: query.shopKeyword || undefined,
        page: page.value,
        size: size.value,
      },
    })
    orders.value = data?.list || []
    total.value = data?.total || 0
  } catch (e) {
    error.value = e?.response?.data?.message || e.message || '加载订单失败，请确认后端已启动'
  } finally {
    loading.value = false
  }
}

function onSearch() {
  page.value = 1
  fetchOrders()
}

function onReset() {
  query.orderId = ''
  query.orderStatus = ''
  query.platformName = ''
  query.shopKeyword = ''
  page.value = 1
  fetchOrders()
}

function onSizeChange() {
  page.value = 1
  fetchOrders()
}

function openCreate(row) {
  if (!canCreateTicket(row)) {
    ElMessage.warning(createTicketTip(row))
    return
  }
  currentOrder.value = row
  form.orderId = row.orderId
  form.ticketType = row.orderStatus === '已发货' ? '补发' : '瑕疵'
  form.reason = ''
  form.remark = ''
  form.amount = null
  Object.keys(selectedSkuMap).forEach((key) => {
    delete selectedSkuMap[key]
  })
  skuRows.value = buildSkuRows(row.items || [])
  dialogVisible.value = true
}

async function submitTicket() {
  if (!form.ticketType) {
    ElMessage.warning('请选择工单类型')
    return
  }
  const selected = skuRows.value.filter((row) => selectedSkuMap[row.orderItemId])
  if (!selected.length) {
    ElMessage.warning('请至少勾选一个关联SKU')
    return
  }
  for (const row of selected) {
    const qty = Number(row.quantity)
    if (!Number.isInteger(qty) || qty < 1 || qty > row.maxQuantity) {
      ElMessage.warning(`「${row.skuName}」数量需在 1~${row.maxQuantity} 之间`)
      return
    }
  }
  submitting.value = true
  try {
    await http.post('/api/tickets', {
      orderId: form.orderId,
      items: selected.map((row) => ({
        orderItemId: row.orderItemId,
        quantity: Number(row.quantity),
      })),
      ticketType: form.ticketType,
      reason: form.reason,
      remark: form.remark,
      amount: form.amount,
    })
    ElMessage.success('工单创建成功')
    dialogVisible.value = false
    router.push('/tickets')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '创建失败')
  } finally {
    submitting.value = false
  }
}

function formatMoney(v) {
  return Number(v || 0).toFixed(2)
}

function formatTime(v) {
  if (!v) return '-'
  return String(v).replace('T', ' ').slice(0, 19)
}

function statusType(status) {
  const map = {
    待付款: 'info',
    待发货: 'warning',
    已发货: 'primary',
    已签收: 'success',
    售后中: 'danger',
    已完结: 'success',
  }
  return map[status] || 'info'
}

onMounted(fetchOrders)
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

.expand-wrap {
  padding: 8px 24px 16px;
}

.expand-wrap h4 {
  margin: 0 0 10px;
  font-size: 14px;
  color: #374151;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 12px;
  color: #6b7280;
  font-size: 13px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.sku-picker {
  width: 100%;
}

.sku-id {
  margin-top: 2px;
  font-size: 12px;
  color: #9ca3af;
}

.sku-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #6b7280;
}

.disabled-tip {
  color: #9ca3af;
  font-size: 12px;
}
</style>
