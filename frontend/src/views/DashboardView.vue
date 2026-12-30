<template>
  <div v-loading="loading" class="dashboard-page">
    <!-- 一、顶部月份选择工具栏（月份选择器 + 手动刷新按钮） -->
    <div class="page-card filter-toolbar">
      <div class="toolbar-left">
        <h2 class="page-title">{{ stats.periodLabel || '月度' }}收支统计汇总</h2>
        <p class="page-subtitle">汇总所选月份的收支总额、分类占比明细与分日收支汇总</p>
      </div>

      <div class="toolbar-controls">
        <span class="picker-label">选择统计月份：</span>
        <el-date-picker
          v-model="selectedMonth"
          type="month"
          value-format="YYYY-MM"
          :clearable="false"
          style="width: 150px"
          @change="fetchDashboard"
        />
        <el-button :icon="'Refresh'" circle title="刷新数据" @click="fetchDashboard" />
      </div>
    </div>

    <!-- 二、4 张核心财务指标卡片（当月总收入、总支出、净结余、记账总笔数与储蓄率） -->
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-header">
          <span class="kpi-label">本月总收入</span>
          <div class="kpi-icon income-icon"><el-icon><TopRight /></el-icon></div>
        </div>
        <div class="kpi-value money-font text-income">+ ¥ {{ formatMoney(stats.totalIncome) }}</div>
        <div class="kpi-foot">共记录 {{ stats.incomeCount }} 笔收入</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-header">
          <span class="kpi-label">本月总支出</span>
          <div class="kpi-icon expense-icon"><el-icon><BottomRight /></el-icon></div>
        </div>
        <div class="kpi-value money-font text-expense">- ¥ {{ formatMoney(stats.totalExpense) }}</div>
        <div class="kpi-foot">共记录 {{ stats.expenseCount }} 笔支出</div>
      </div>

      <div class="kpi-card">
        <div class="kpi-header">
          <span class="kpi-label">本月净结余</span>
          <div class="kpi-icon balance-icon"><el-icon><Wallet /></el-icon></div>
        </div>
        <div
          class="kpi-value money-font"
          :class="Number(stats.balance) >= 0 ? 'text-income' : 'text-expense'"
        >
          ¥ {{ formatMoney(stats.balance) }}
        </div>
        <div class="kpi-foot">
          <el-tag :type="Number(stats.balance) >= 0 ? 'success' : 'danger'" size="small" effect="plain">
            {{ Number(stats.balance) >= 0 ? '收大于支 · 财务健康' : '支大于收 · 注意节流' }}
          </el-tag>
        </div>
      </div>

      <div class="kpi-card">
        <div class="kpi-header">
          <span class="kpi-label">记账总笔数</span>
          <div class="kpi-icon count-icon"><el-icon><Notebook /></el-icon></div>
        </div>
        <div class="kpi-value money-font">{{ stats.transactionCount }} <small>笔</small></div>
        <div class="kpi-foot">储蓄率：{{ savingRateText }}</div>
      </div>
    </div>

    <!-- 三、支出分类汇总表 & 收入分类汇总表（对应后端 DashboardStatsVO 的 expenseCategoryStats 和 incomeCategoryStats） -->
    <div class="two-col-grid">
      <div class="page-card">
        <div class="section-head">
          <h3>支出分类统计汇总</h3>
          <span class="text-expense money-font">合计 ¥ {{ formatMoney(stats.totalExpense) }}</span>
        </div>
        <el-table
          v-if="stats.expenseCategoryStats.length > 0"
          :data="stats.expenseCategoryStats"
          stripe
          size="small"
        >
          <el-table-column prop="categoryName" label="支出分类" min-width="120">
            <template #default="{ row }">
              <span class="category-dot" :style="{ backgroundColor: row.categoryColor || '#ef4444' }" />
              <span>{{ row.categoryName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="笔数" width="80" align="center">
            <template #default="{ row }">{{ row.count }} 笔</template>
          </el-table-column>
          <el-table-column prop="amount" label="合计金额" width="130" align="right">
            <template #default="{ row }">
              <span class="text-expense money-font">¥ {{ formatMoney(row.amount) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="percentage" label="占比" width="90" align="right">
            <template #default="{ row }">
              <span class="money-font">{{ row.percentage }}%</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="所选月份暂无支出记录" :image-size="72" />
      </div>

      <div class="page-card">
        <div class="section-head">
          <h3>收入分类统计汇总</h3>
          <span class="text-income money-font">合计 ¥ {{ formatMoney(stats.totalIncome) }}</span>
        </div>
        <el-table
          v-if="stats.incomeCategoryStats.length > 0"
          :data="stats.incomeCategoryStats"
          stripe
          size="small"
        >
          <el-table-column prop="categoryName" label="收入分类" min-width="120">
            <template #default="{ row }">
              <span class="category-dot" :style="{ backgroundColor: row.categoryColor || '#10b981' }" />
              <span>{{ row.categoryName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="笔数" width="80" align="center">
            <template #default="{ row }">{{ row.count }} 笔</template>
          </el-table-column>
          <el-table-column prop="amount" label="合计金额" width="130" align="right">
            <template #default="{ row }">
              <span class="text-income money-font">¥ {{ formatMoney(row.amount) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="percentage" label="占比" width="90" align="right">
            <template #default="{ row }">
              <span class="money-font">{{ row.percentage }}%</span>
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="所选月份暂无收入记录" :image-size="72" />
      </div>
    </div>

    <!-- 四、当月分日收支汇总明细表（直接绑定后端返回的 stats.trendList，对应后端 TrendPointVO 列表） -->
    <div class="page-card">
      <div class="section-head">
        <h3>当月分日收支汇总表</h3>
        <span class="section-sub">{{ stats.periodLabel }}（仅展示有收支记录的日期）</span>
      </div>
      <el-table v-if="stats.trendList.length > 0" :data="stats.trendList" stripe size="small">
        <el-table-column prop="period" label="日期" min-width="130" />
        <el-table-column prop="income" label="收入合计" min-width="140" align="right">
          <template #default="{ row }">
            <span class="text-income money-font">+ ¥ {{ formatMoney(row.income) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="expense" label="支出合计" min-width="140" align="right">
          <template #default="{ row }">
            <span class="text-expense money-font">- ¥ {{ formatMoney(row.expense) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="balance" label="当日净结余" min-width="140" align="right">
          <template #default="{ row }">
            <span
              class="money-font"
              :class="Number(row.balance) >= 0 ? 'text-income' : 'text-expense'"
            >
              ¥ {{ formatMoney(row.balance) }}
            </span>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="所选月份暂无收支记录" :image-size="72" />
    </div>

    <!-- 五、本月最近 6 笔收支动态 -->
    <div class="page-card">
      <div class="section-head">
        <h3>本月最近收支动态</h3>
        <el-button type="primary" link @click="router.push('/transactions')">管理账单</el-button>
      </div>

      <div v-if="stats.recentTransactions.length > 0" class="rank-list">
        <div v-for="item in stats.recentTransactions" :key="item.id" class="rank-row">
          <div
            class="tx-icon-circle"
            :style="{ backgroundColor: (item.categoryColor || '#3b82f6') + '1f', color: item.categoryColor || '#3b82f6' }"
          >
            <el-icon><component :is="item.categoryIcon || 'Wallet'" /></el-icon>
          </div>
          <div class="rank-info">
            <div class="rank-title">
              <strong>{{ item.categoryName || '未分类' }}</strong>
              <span v-if="item.remark" class="rank-remark">· {{ item.remark }}</span>
            </div>
            <div class="rank-meta">{{ item.transactionDate }} · {{ getPaymentLabel(item.paymentMethod) }}</div>
          </div>
          <div
            class="rank-amount money-font"
            :class="item.type === 'INCOME' ? 'text-income' : 'text-expense'"
          >
            {{ item.type === 'INCOME' ? '+' : '-' }} ¥ {{ formatMoney(item.amount) }}
          </div>
        </div>
      </div>
      <el-empty v-else description="所选月份暂无记账记录" :image-size="72" />
    </div>
  </div>
</template>

<script setup>
/**
 * 系统默认首页 —— 月度收支统计汇总页面组件 (DashboardView.vue)
 *
 * 【前后端完整调用链】：
 * 本页面 fetchDashboard()
 * -> src/api/finance.js 中的 statsApi.dashboard({ year, month })
 * -> 后端 StatsController.dashboard(year, month)  [GET /api/stats/dashboard?year=...&month=...]
 * -> 后端 StatsServiceImpl.getDashboardStats(year, month)
 * -> 后端 TransactionRecordMapper.selectByDateRange(startDate, endDate) 查出该月全部账单并在 Java 中完成汇总
 * -> 返回 DashboardStatsVO JSON 给本页面的 stats 变量进行渲染。
 */
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { statsApi } from '@/api/finance'
import { formatMoney, PAYMENT_MAP } from '@/utils/constants'

const router = useRouter()
const loading = ref(false)

// 默认选中当前系统所在的年月（格式 "YYYY-MM"，如 "2026-12"）
const now = new Date()
const selectedMonth = ref(
  `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`
)

// 承载后端返回的 DashboardStatsVO 对象的响应式状态
const stats = ref({
  periodLabel: '',
  totalIncome: 0,
  totalExpense: 0,
  balance: 0,
  transactionCount: 0,
  incomeCount: 0,
  expenseCount: 0,
  trendList: [],
  expenseCategoryStats: [],
  incomeCategoryStats: [],
  recentTransactions: []
})

/**
 * 计算属性：自动计算当月储蓄率（净结余 / 总收入 * 100%）。
 */
const savingRateText = computed(() => {
  const inc = Number(stats.value.totalIncome || 0)
  const bal = Number(stats.value.balance || 0)
  if (inc <= 0) return '暂无收入基准'
  const rate = ((bal / inc) * 100).toFixed(1)
  return `${rate}%`
})

/**
 * 将支付方式代码（如 'WECHAT'）转换为中文标签（如 '微信支付'）。
 */
function getPaymentLabel(code) {
  return PAYMENT_MAP[code]?.label || code || '其他'
}

/**
 * 核心数据拉取方法：拆分所选月份的 year 和 month 参数，请求后端月度统计汇总接口。
 */
async function fetchDashboard() {
  loading.value = true
  try {
    const [y, m] = selectedMonth.value.split('-')
    const res = await statsApi.dashboard({ year: Number(y), month: Number(m) })
    stats.value = res.data
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchDashboard()
  window.addEventListener('finance-record-updated', fetchDashboard)
})

onBeforeUnmount(() => {
  window.removeEventListener('finance-record-updated', fetchDashboard)
})
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.filter-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 16px;
}

.toolbar-controls {
  display: flex;
  align-items: center;
  gap: 10px;
}

.picker-label {
  font-size: 13px;
  color: var(--text-regular);
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.kpi-card {
  background: #ffffff;
  border-radius: var(--radius-card);
  padding: 20px 22px;
  box-shadow: var(--shadow-card);
  border: 1px solid rgba(226, 232, 240, 0.85);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.kpi-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kpi-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-regular);
}

.kpi-icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
}

.income-icon {
  background: #ecfdf5;
  color: #10b981;
}

.expense-icon {
  background: #fef2f2;
  color: #ef4444;
}

.balance-icon {
  background: #eff6ff;
  color: #2563eb;
}

.count-icon {
  background: #f5f3ff;
  color: #7c3aed;
}

.kpi-value {
  font-size: 25px;
  font-weight: 800;
  color: var(--text-primary);
}

.kpi-value small {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
}

.kpi-foot {
  font-size: 12px;
  color: var(--text-secondary);
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.section-head h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
}

.section-sub {
  font-size: 12px;
  color: var(--text-secondary);
}

.two-col-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.rank-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f8fafc;
  transition: background 0.2s;
}

.rank-row:hover {
  background: #f1f5f9;
}

.tx-icon-circle {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 17px;
}

.rank-info {
  flex: 1;
  min-width: 0;
}

.rank-title {
  font-size: 14px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rank-remark {
  color: var(--text-regular);
  font-size: 13px;
  margin-left: 4px;
}

.rank-meta {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 2px;
}

.rank-amount {
  font-size: 15px;
  flex-shrink: 0;
}

@media (max-width: 1100px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .two-col-grid {
    grid-template-columns: 1fr;
  }
}
</style>
