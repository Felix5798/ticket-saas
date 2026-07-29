<template>
  <div>
    <div class="page-header">
      <div>
        <h1>工单列表</h1>
        <p>瑕疵：审批后自行操作；打款联财务；补发联物流</p>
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
          <el-option label="已创建" value="已创建" />
          <el-option label="审批中" value="审批中" />
          <el-option label="审批完毕" value="审批完毕" />
          <el-option label="操作中" value="操作中" />
          <el-option label="操作完毕" value="操作完毕" />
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
      <el-table-column prop="ticketNo" label="工单号" min-width="160" />
      <el-table-column prop="ticketType" label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="typeTag(row.ticketType)" size="small">{{ row.ticketType }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="ticketStatus" label="状态" width="100">
        <template #default="{ row }">
          <el-tag
            class="status-link"
            :type="statusTag(row.ticketStatus)"
            size="small"
            @click="openTimeline(row)"
          >
            {{ row.ticketStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderId" label="订单ID" width="110">
        <template #default="{ row }">
          <el-popover placement="right" :width="420" trigger="hover" @show="loadOrderDetail(row.orderId)">
            <template #reference>
              <span class="order-id-link">{{ row.orderId }}</span>
            </template>
            <div v-loading="detailLoadingMap[row.orderId]" class="detail-pop">
              <template v-if="orderDetailMap[row.orderId]">
                <div class="detail-title">订单详情 #{{ orderDetailMap[row.orderId].orderId }}</div>
                <div class="detail-row"><span>金额</span><b>¥{{ formatMoney(orderDetailMap[row.orderId].amount) }}</b></div>
                <div class="detail-row"><span>买家</span><b>{{ orderDetailMap[row.orderId].buyerName || '-' }}</b></div>
                <div class="detail-row"><span>店铺</span><b>{{ orderDetailMap[row.orderId].shopName || '-' }}</b></div>
                <div class="detail-sku-title">SKU 列表</div>
                <ul class="sku-list">
                  <li v-for="item in orderDetailMap[row.orderId].items || []" :key="item.orderItemId">
                    <span v-if="item.parentName">{{ item.parentName }} / </span>
                    {{ item.skuName }}（{{ item.skuId }}）× {{ item.quantity }}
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
      <el-table-column label="关联SKU" min-width="220">
        <template #default="{ row }">
          <div v-if="row.items && row.items.length" class="ticket-sku-list">
            <div v-for="item in row.items" :key="item.ticketItemId || item.orderItemId" class="ticket-sku-item">
              <div class="sku-main">{{ item.skuName }}</div>
              <div class="sku-sub">
                <span v-if="item.parentName">{{ item.parentName }} · </span>
                {{ item.skuId }} × {{ item.quantity }}
                <span v-if="item.amount != null"> · ¥{{ formatMoney(item.amount) }}</span>
              </div>
            </div>
          </div>
          <span v-else class="empty">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="platformName" label="平台" width="90" />
      <el-table-column prop="shopName" label="店铺名称" min-width="140" />
      <el-table-column label="关联SKU金额" width="120">
        <template #default="{ row }">
          {{ formatSkuAmount(row) }}
        </template>
      </el-table-column>
      <el-table-column label="打款金额" width="110">
        <template #default="{ row }">
          <template v-if="row.ticketType === '打款'">
            {{ row.amount == null ? '-' : `¥${formatMoney(row.amount)}` }}
          </template>
          <span v-else class="empty">-</span>
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="120" show-overflow-tooltip />
      <el-table-column prop="handlerName" label="处理人" width="100">
        <template #default="{ row }">{{ row.handlerName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="creatorName" label="创建人" width="100">
        <template #default="{ row }">{{ row.creatorName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column prop="updatedAt" label="更新时间" min-width="160">
        <template #default="{ row }">{{ formatTime(row.updatedAt) }}</template>
      </el-table-column>
      <el-table-column label="流程操作" width="260" fixed="right">
        <template #default="{ row }">
          <div class="actions">
            <el-button type="primary" link @click="openTimeline(row)">审批时间线</el-button>
            <el-button
              v-if="row.ticketStatus === '已创建'"
              type="primary"
              link
              :loading="actionLoadingId === row.ticketId"
              @click="doAction(row, 'submit-approval', '发起审批')"
            >
              发起审批
            </el-button>
            <template v-if="row.ticketStatus === '审批中' && isMain">
              <el-button
                type="success"
                link
                :loading="actionLoadingId === row.ticketId"
                @click="doAction(row, 'approve', '审批通过')"
              >
                审批通过
              </el-button>
              <el-button
                type="danger"
                link
                :loading="actionLoadingId === row.ticketId"
                @click="doReject(row)"
              >
                驳回
              </el-button>
            </template>
            <el-button
              v-if="row.ticketStatus === '审批完毕' && row.ticketType === '瑕疵'"
              type="warning"
              link
              :loading="actionLoadingId === row.ticketId"
              @click="doAction(row, 'start-operation', '开始操作')"
            >
              开始操作
            </el-button>
            <el-button
              v-if="row.ticketStatus === '审批完毕' && row.ticketType === '打款'"
              type="warning"
              link
              :loading="actionLoadingId === row.ticketId"
              @click="startPayment(row)"
            >
              发起打款
            </el-button>
            <el-button
              v-if="row.ticketStatus === '审批完毕' && row.ticketType === '补发'"
              type="warning"
              link
              :loading="actionLoadingId === row.ticketId"
              @click="startShipment(row)"
            >
              发起发货
            </el-button>
            <el-button
              v-if="row.ticketStatus === '操作中' && row.ticketType === '瑕疵'"
              type="success"
              link
              :loading="actionLoadingId === row.ticketId"
              @click="doAction(row, 'complete-operation', '操作完毕')"
            >
              操作完毕
            </el-button>
            <span v-if="row.ticketStatus === '操作中' && row.ticketType === '打款'" class="done-text">待财务打款</span>
            <span v-if="row.ticketStatus === '操作中' && row.ticketType === '补发'" class="done-text">待物流发货</span>
            <span v-if="row.ticketStatus === '操作完毕'" class="done-text">已完结</span>
            <span v-if="row.ticketStatus === '审批中' && !isMain" class="done-text">待主账号审批</span>
          </div>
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
        @current-change="fetchTickets"
        @size-change="onSizeChange"
      />
    </div>

    <el-drawer v-model="timelineVisible" :title="timelineTitle" size="460px" destroy-on-close>
      <div v-loading="timelineLoading" class="timeline-wrap">
        <div class="flow-title">流程进度</div>
        <el-steps :active="flowActive" finish-status="success" align-center class="flow-steps">
          <el-step
            v-for="step in FLOW_STEPS"
            :key="step"
            :title="step"
            :status="stepStatus(step)"
          />
        </el-steps>

        <div class="flow-title history-title">操作时间线</div>
        <el-timeline v-if="timelineLogs.length">
          <el-timeline-item
            v-for="item in timelineLogs"
            :key="item.logId"
            :timestamp="formatTime(item.createdAt)"
            :type="timelineItemType(item.action)"
            placement="top"
          >
            <div class="tl-action">{{ item.action }}</div>
            <div class="tl-meta">
              {{ item.operatorName || '-' }}
              <span v-if="item.operatorAccountType">（{{ item.operatorAccountType === 'MAIN' ? '主账号' : '子账号' }}）</span>
            </div>
            <div class="tl-status">
              {{ item.fromStatus || '—' }} → {{ item.toStatus }}
            </div>
            <div v-if="item.remark" class="tl-remark">备注：{{ item.remark }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无审批记录" />
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { getUser } from '../api/auth'

const router = useRouter()

const tickets = ref([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)
const actionLoadingId = ref(null)
const timelineVisible = ref(false)
const timelineLoading = ref(false)
const timelineLogs = ref([])
const timelineTitle = ref('审批时间线')
const timelineCurrentStatus = ref('')

const FLOW_STEPS = ['已创建', '审批中', '审批完毕', '操作中', '操作完毕']

const flowActive = computed(() => {
  const idx = FLOW_STEPS.indexOf(timelineCurrentStatus.value)
  return idx < 0 ? 0 : idx
})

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

const isMain = computed(() => getUser()?.accountType === 'MAIN')

async function openTimeline(row) {
  timelineTitle.value = `审批流程 · ${row.ticketNo || row.ticketId}`
  timelineCurrentStatus.value = row.ticketStatus || ''
  timelineVisible.value = true
  timelineLoading.value = true
  timelineLogs.value = []
  try {
    const { data } = await http.get(`/api/tickets/${row.ticketId}/approval-logs`)
    timelineLogs.value = data || []
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '加载时间线失败')
  } finally {
    timelineLoading.value = false
  }
}

function stepStatus(step) {
  const current = timelineCurrentStatus.value
  const currentIdx = FLOW_STEPS.indexOf(current)
  const stepIdx = FLOW_STEPS.indexOf(step)
  if (currentIdx < 0) return 'wait'
  if (stepIdx < currentIdx) return 'success'
  if (stepIdx === currentIdx) return current === '操作完毕' ? 'success' : 'process'
  return 'wait'
}

function timelineItemType(action) {
  if (action === '审批通过' || action === '操作完毕') return 'success'
  if (action === '审批驳回') return 'danger'
  if (action === '发起审批' || action === '开始操作') return 'warning'
  return 'primary'
}

async function fetchTickets() {
  loading.value = true
  error.value = ''
  try {
    const { data } = await http.get('/api/tickets', {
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

async function doAction(row, action, label, remark) {
  actionLoadingId.value = row.ticketId
  try {
    await http.post(`/api/tickets/${row.ticketId}/${action}`, { remark: remark || undefined })
    ElMessage.success(`${label}成功`)
    await fetchTickets()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || `${label}失败`)
  } finally {
    actionLoadingId.value = null
  }
}

async function startPayment(row) {
  actionLoadingId.value = row.ticketId
  try {
    await http.post(`/api/tickets/${row.ticketId}/start-payment`, {})
    ElMessage.success('已发起打款，跳转财务页')
    await fetchTickets()
    router.push({
      path: '/finance',
      query: { orderId: String(row.orderId), ticketNo: row.ticketNo },
    })
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '发起打款失败')
  } finally {
    actionLoadingId.value = null
  }
}

async function startShipment(row) {
  actionLoadingId.value = row.ticketId
  try {
    await http.post(`/api/tickets/${row.ticketId}/start-shipment`, {})
    ElMessage.success('已发起发货，跳转物流页')
    await fetchTickets()
    router.push({
      path: '/logistics',
      query: { orderId: String(row.orderId), ticketNo: row.ticketNo },
    })
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e.message || '发起发货失败')
  } finally {
    actionLoadingId.value = null
  }
}

async function doReject(row) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因（可选）', '审批驳回', {
      confirmButtonText: '确认驳回',
      cancelButtonText: '取消',
      inputPlaceholder: '驳回原因',
    })
    await doAction(row, 'reject', '审批驳回', value)
  } catch (e) {
    // cancel
  }
}

async function loadOrderDetail(orderId) {
  if (orderDetailMap[orderId] || detailLoadingMap[orderId]) return
  detailLoadingMap[orderId] = true
  detailErrorMap[orderId] = ''
  try {
    const { data } = await http.get(`/api/orders/${orderId}`)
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

function formatSkuAmount(row) {
  if (row.skuAmount != null) {
    return `¥${formatMoney(row.skuAmount)}`
  }
  const items = row.items || []
  if (!items.length) return '-'
  const total = items.reduce((sum, item) => {
    if (item.amount != null) return sum + Number(item.amount)
    return sum + Number(item.unitPrice || 0) * Number(item.quantity || 0)
  }, 0)
  return `¥${formatMoney(total)}`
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
  }
  return map[type] || 'info'
}

function statusTag(status) {
  const map = {
    已创建: 'info',
    审批中: 'warning',
    审批完毕: 'primary',
    操作中: 'warning',
    操作完毕: 'success',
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

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  align-items: center;
}

.done-text {
  color: #9ca3af;
  font-size: 12px;
}

.timeline-wrap {
  min-height: 160px;
  padding: 0 8px;
}

.flow-title {
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 650;
  color: #111827;
}

.history-title {
  margin-top: 28px;
}

.flow-steps {
  margin-bottom: 8px;
}

.flow-steps :deep(.el-step__title) {
  font-size: 12px;
  line-height: 1.3;
}

.status-link {
  cursor: pointer;
}

.tl-action {
  font-weight: 650;
  color: #111827;
  margin-bottom: 4px;
}

.tl-meta,
.tl-status,
.tl-remark {
  font-size: 12px;
  color: #6b7280;
  line-height: 1.5;
}

.tl-remark {
  margin-top: 4px;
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

.ticket-sku-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 2px 0;
}

.ticket-sku-item .sku-main {
  font-size: 13px;
  color: #111827;
  line-height: 1.35;
}

.ticket-sku-item .sku-sub {
  font-size: 12px;
  color: #6b7280;
  line-height: 1.3;
}

.empty {
  color: #9ca3af;
  font-size: 13px;
}
</style>
