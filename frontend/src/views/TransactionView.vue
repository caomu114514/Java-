<template>
  <div class="tx-page">
    <!-- 一、顶部多条件组合筛选栏 -->
    <div class="page-card">
      <div class="page-header">
        <div>
          <h2 class="page-title">收支账单明细</h2>
          <p class="page-subtitle">支持按日期范围、收支类型、分类、支付方式、金额区间与备注多条件检索</p>
        </div>
        <div class="header-actions">
          <el-button type="danger" plain @click="openAdd('EXPENSE')">
            <el-icon style="margin-right: 4px"><Minus /></el-icon>记支出
          </el-button>
          <el-button type="success" plain @click="openAdd('INCOME')">
            <el-icon style="margin-right: 4px"><Plus /></el-icon>记收入
          </el-button>
        </div>
      </div>

      <el-form :inline="true" :model="query" class="filter-form">
        <el-form-item label="快捷时间">
          <el-radio-group v-model="datePreset" size="small" @change="applyDatePreset">
            <el-radio-button value="ALL">全部</el-radio-button>
            <el-radio-button value="THIS_MONTH">本月</el-radio-button>
            <el-radio-button value="LAST_MONTH">上月</el-radio-button>
            <el-radio-button value="THIS_YEAR">本年</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="日期区间">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 240px"
            @change="onManualDateChange"
          />
        </el-form-item>

        <el-form-item label="收支类型">
          <el-select
            v-model="query.type"
            placeholder="全部类型"
            clearable
            style="width: 120px"
            @change="handleTypeFilterChange"
          >
            <el-option label="支出" value="EXPENSE" />
            <el-option label="收入" value="INCOME" />
          </el-select>
        </el-form-item>

        <el-form-item label="收支分类">
          <el-select
            v-model="query.categoryId"
            placeholder="全部分类"
            clearable
            style="width: 150px"
          >
            <el-option
              v-for="cat in filterableCategories"
              :key="cat.id"
              :label="cat.name"
              :value="cat.id"
            >
              <span class="category-dot" :style="{ backgroundColor: cat.color }" />
              <span>{{ cat.name }}</span>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="支付方式">
          <el-select
            v-model="query.paymentMethod"
            placeholder="全部方式"
            clearable
            style="width: 130px"
          >
            <el-option
              v-for="m in PAYMENT_METHODS"
              :key="m.value"
              :label="m.label"
              :value="m.value"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="金额区间">
          <div class="amount-range">
            <el-input-number
              v-model="query.minAmount"
              :min="0"
              :precision="2"
              :controls="false"
              placeholder="最低"
              style="width: 92px"
            />
            <span>~</span>
            <el-input-number
              v-model="query.maxAmount"
              :min="0"
              :precision="2"
              :controls="false"
              placeholder="最高"
              style="width: 92px"
            />
          </div>
        </el-form-item>

        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="搜索备注或分类名"
            clearable
            style="width: 175px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">查询</el-button>
          <el-button icon="RefreshLeft" @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 二、当前筛选条件下的实时收支汇总统计条（数据来自后端 PageVO 的 total / totalIncome / totalExpense） -->
    <div class="summary-strip">
      <div>当前筛选共 <strong>{{ pageData.total }}</strong> 笔账单</div>
      <div class="summary-nums money-font">
        <span>筛选收入合计：<b class="text-income">+ ¥ {{ formatMoney(pageData.totalIncome) }}</b></span>
        <span>筛选支出合计：<b class="text-expense">- ¥ {{ formatMoney(pageData.totalExpense) }}</b></span>
        <span>
          净差额：
          <b :class="netDiff >= 0 ? 'text-income' : 'text-expense'">
            ¥ {{ formatMoney(netDiff) }}
          </b>
        </span>
      </div>
    </div>

    <!-- 三、账单明细主数据表格与分页器 -->
    <div class="page-card">
      <el-table
        v-loading="loading"
        :data="pageData.list"
        stripe
        style="width: 100%"
      >
        <el-table-column prop="transactionDate" label="记账日期" width="125" />

        <el-table-column prop="type" label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.type === 'INCOME' ? 'success' : 'danger'" size="small">
              {{ row.type === 'INCOME' ? '收入' : '支出' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="categoryName" label="收支分类" width="150">
          <template #default="{ row }">
            <span class="category-dot" :style="{ backgroundColor: row.categoryColor || '#409EFF' }" />
            <span>{{ row.categoryName || '未分类' }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="amount" label="金额 (元)" width="155">
          <template #default="{ row }">
            <span
              class="money-font"
              :class="row.type === 'INCOME' ? 'text-income' : 'text-expense'"
            >
              {{ row.type === 'INCOME' ? '+' : '-' }} ¥ {{ formatMoney(row.amount) }}
            </span>
          </template>
        </el-table-column>

        <el-table-column prop="paymentMethod" label="支付/收款方式" width="130">
          <template #default="{ row }">
            <el-tag :type="PAYMENT_MAP[row.paymentMethod]?.tagType || 'info'" effect="plain" size="small">
              {{ PAYMENT_MAP[row.paymentMethod]?.label || row.paymentMethod }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="remark" label="备注说明" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.remark">{{ row.remark }}</span>
            <span v-else style="color: #94a3b8">—</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="145" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-popconfirm
              title="确定删除这条账单记录吗？"
              confirm-button-text="删 除"
              cancel-button-text="取 消"
              @confirm="handleDelete(row.id)"
            >
              <template #reference>
                <el-button type="danger" link icon="Delete">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="pageData.total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSearch"
          @current-change="fetchTransactions"
        />
      </div>
    </div>

    <!-- 复用弹窗组件：用于本页的“记支出 / 记收入”新增以及表格每行的“编辑” -->
    <QuickRecordDialog ref="recordDialogRef" />
  </div>
</template>

<script setup>
/**
 * 收支账单明细管理页面组件 (TransactionView.vue)
 *
 * 【与后端哪些类/方法有联系】：
 * 1. loadCategories()     -> categoryApi.list()          -> 后端 CategoryController.list(null)（初始化分类筛选下拉框）；
 * 2. fetchTransactions()  -> transactionApi.page(params) -> 后端 TransactionController.page(TransactionQuery)
 *                         -> TransactionServiceImpl.pageTransactions -> TransactionRecordMapper.sumByQuery & listByQuery；
 * 3. openAdd / openEdit   -> 调用子组件 QuickRecordDialog.vue 的 openCreate / openEdit -> 提交到 TransactionController.create / update；
 * 4. handleDelete(id)     -> transactionApi.remove(id)   -> 后端 TransactionController.delete(id) -> TransactionRecordMapper.deleteById。
 */
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { ElMessage } from 'element-plus'
import { categoryApi, transactionApi } from '@/api/finance'
import { PAYMENT_METHODS, PAYMENT_MAP, formatMoney, formatDate } from '@/utils/constants'
import QuickRecordDialog from '@/components/QuickRecordDialog.vue'

const loading = ref(false)
const recordDialogRef = ref(null)
const categories = ref([])
// 当前选中的快捷时间按钮（ALL / THIS_MONTH / LAST_MONTH / THIS_YEAR）
const datePreset = ref('ALL')
// 日期范围选择器的绑定数组：[startDate, endDate]
const dateRange = ref([])

// 多条件查询参数对象（字段名与后端 TransactionQuery.java 一一对应）
const query = ref({
  pageNum: 1,
  pageSize: 10,
  type: '',
  categoryId: null,
  paymentMethod: '',
  keyword: '',
  minAmount: undefined,
  maxAmount: undefined
})

// 后端返回的 PageVO<TransactionVO> 分页及筛选小计数据
const pageData = ref({
  total: 0,
  totalIncome: 0,
  totalExpense: 0,
  list: []
})

/**
 * 计算属性：当筛选栏选择了“支出”或“收入”类型时，分类筛选下拉框自动只展示对应类型的分类；未选类型时展示全部分类。
 */
const filterableCategories = computed(() => {
  if (!query.value.type) return categories.value
  return categories.value.filter((c) => c.type === query.value.type)
})

/**
 * 计算属性：当前筛选结果下的净差额（筛选总收入 - 筛选总支出）。
 */
const netDiff = computed(
  () => Number(pageData.value.totalIncome || 0) - Number(pageData.value.totalExpense || 0)
)

/**
 * 点击“全部 / 本月 / 上月 / 本年”快捷时间按钮时触发：
 * 自动计算出对应的起止日期填入 dateRange，并立即执行查询。
 */
function applyDatePreset(preset) {
  const now = new Date()
  if (preset === 'ALL') {
    dateRange.value = []
  } else if (preset === 'THIS_MONTH') {
    // 本月 1 号 ~ 本月最后一天（下个月第 0 天即本月最后一天）
    const start = new Date(now.getFullYear(), now.getMonth(), 1)
    const end = new Date(now.getFullYear(), now.getMonth() + 1, 0)
    dateRange.value = [formatDate(start), formatDate(end)]
  } else if (preset === 'LAST_MONTH') {
    // 上月 1 号 ~ 上月最后一天
    const start = new Date(now.getFullYear(), now.getMonth() - 1, 1)
    const end = new Date(now.getFullYear(), now.getMonth(), 0)
    dateRange.value = [formatDate(start), formatDate(end)]
  } else if (preset === 'THIS_YEAR') {
    dateRange.value = [`${now.getFullYear()}-01-01`, `${now.getFullYear()}-12-31`]
  }
  handleSearch()
}

/**
 * 用户手动在日期选择器中挑选日期后，取消左侧“快捷时间”按钮的高亮状态。
 */
function onManualDateChange() {
  datePreset.value = ''
}

/**
 * 当切换筛选栏的“收支类型”时，清空已选中的具体分类，避免类型与分类冲突导致查不出数据。
 */
function handleTypeFilterChange() {
  query.value.categoryId = null
}

/**
 * 初始化加载分类下拉选项列表（调用后端 GET /api/categories）。
 */
async function loadCategories() {
  const res = await categoryApi.list()
  categories.value = res.data || []
}

/**
 * 核心分页检索方法：整理所有非空的筛选条件参数，请求后端 GET /api/transactions 获取分页数据与收支小计。
 */
async function fetchTransactions() {
  loading.value = true
  try {
    const params = {
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize
    }
    if (query.value.type) params.type = query.value.type
    if (query.value.categoryId) params.categoryId = query.value.categoryId
    if (query.value.paymentMethod) params.paymentMethod = query.value.paymentMethod
    if (query.value.keyword?.trim()) params.keyword = query.value.keyword.trim()
    if (query.value.minAmount !== undefined && query.value.minAmount !== null) {
      params.minAmount = query.value.minAmount
    }
    if (query.value.maxAmount !== undefined && query.value.maxAmount !== null) {
      params.maxAmount = query.value.maxAmount
    }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const res = await transactionApi.page(params)
    pageData.value = res.data
  } finally {
    loading.value = false
  }
}

/**
 * 点击“查询”按钮或更改每页条数时触发：将页码重置回第 1 页后重新拉取列表。
 */
function handleSearch() {
  query.value.pageNum = 1
  fetchTransactions()
}

/**
 * 点击“重置”按钮时触发：清空所有筛选条件并回到第 1 页重新查询全部账单。
 */
function handleReset() {
  datePreset.value = 'ALL'
  dateRange.value = []
  query.value = {
    pageNum: 1,
    pageSize: 10,
    type: '',
    categoryId: null,
    paymentMethod: '',
    keyword: '',
    minAmount: undefined,
    maxAmount: undefined
  }
  fetchTransactions()
}

/**
 * 打开新增记账弹窗（委托给子组件 QuickRecordDialog.vue 的 openCreate）。
 */
function openAdd(type) {
  recordDialogRef.value?.openCreate(type)
}

/**
 * 打开编辑账单弹窗（委托给子组件 QuickRecordDialog.vue 的 openEdit，传入当前行数据回填）。
 */
function openEdit(row) {
  recordDialogRef.value?.openEdit(row)
}

/**
 * 确认删除单条账单：调用后端 DELETE /api/transactions/{id}，成功后刷新当前页列表。
 */
async function handleDelete(id) {
  await transactionApi.remove(id)
  ElMessage.success('账单已删除')
  fetchTransactions()
}

// 挂载时初始化分类与账单列表，并监听 QuickRecordDialog 保存成功后的全局刷新事件
onMounted(() => {
  loadCategories()
  fetchTransactions()
  window.addEventListener('finance-record-updated', fetchTransactions)
})

onBeforeUnmount(() => {
  window.removeEventListener('finance-record-updated', fetchTransactions)
})
</script>

<style scoped>
.tx-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.filter-form {
  margin-top: 8px;
}

.amount-range {
  display: flex;
  align-items: center;
  gap: 6px;
}

.summary-strip {
  background: linear-gradient(90deg, #eff6ff, #f8fafc);
  border: 1px solid #dbeafe;
  border-radius: 12px;
  padding: 12px 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 14px;
  color: var(--text-regular);
}

.summary-nums {
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.pagination-wrap {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}
</style>
