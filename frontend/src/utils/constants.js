/**
 * 前端全局公共常量与格式化工具函数模块
 *
 * 【关联组件】：
 * - PAYMENT_METHODS / PAYMENT_MAP：被 QuickRecordDialog.vue（支付方式下拉选择）、TransactionView.vue（筛选与表格展示）、DashboardView.vue（排行与动态展示）共用；
 * - CATEGORY_ICONS / PRESET_COLORS：被 CategoryView.vue（新增/编辑分类时的图标网格点选器与预设调色盘）使用；
 * - formatMoney：被 DashboardView.vue 和 TransactionView.vue 用于将金额统一格式化为带千分位和两位小数的人民币格式（如 5,200.00）；
 * - formatDate：被 QuickRecordDialog.vue（默认当天日期）和 TransactionView.vue（计算本月/上月快捷起止日期）共用。
 */

// 系统支持的 5 种支付/收款方式枚举（与后端 TransactionRequest.java 中的 @Pattern 正则严格对应）
export const PAYMENT_METHODS = [
  { value: 'WECHAT', label: '微信支付', tagType: 'success' },
  { value: 'ALIPAY', label: '支付宝', tagType: 'primary' },
  { value: 'BANK_CARD', label: '银行卡', tagType: 'warning' },
  { value: 'CASH', label: '现金', tagType: 'info' },
  { value: 'OTHER', label: '其他方式', tagType: '' }
]

// 将数组转为以 value 为键的字典对象（如 PAYMENT_MAP['WECHAT'].label === '微信支付'），方便表格 O(1) 快速查中文名和标签颜色
export const PAYMENT_MAP = Object.fromEntries(
  PAYMENT_METHODS.map((item) => [item.value, item])
)

// 分类管理弹窗中可供用户点选的 18 个 Element Plus 图标组件名（在 main.js 中已全局注册）
export const CATEGORY_ICONS = [
  'Food',
  'Van',
  'ShoppingBag',
  'House',
  'Reading',
  'Film',
  'FirstAidKit',
  'Money',
  'Trophy',
  'Briefcase',
  'TrendCharts',
  'Coin',
  'Wallet',
  'Present',
  'Coffee',
  'Iphone',
  'Suitcase',
  'MoreFilled'
]

// 分类管理弹窗中提供的 12 种预设主题色色块
export const PRESET_COLORS = [
  '#F97316',
  '#3B82F6',
  '#EC4899',
  '#8B5CF6',
  '#06B6D4',
  '#F59E0B',
  '#EF4444',
  '#10B981',
  '#14B8A6',
  '#22C55E',
  '#0EA5E9',
  '#64748B'
]

/**
 * 金额格式化工具函数：将数字或字符串金额格式化为千分位 + 固定两位小数（例如 1200 -> "1,200.00"）。
 *
 * @param {number|string} val 原始金额
 * @returns {string} 格式化后的金额字符串
 */
export function formatMoney(val) {
  const num = Number(val || 0)
  return num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

/**
 * 日期格式化工具函数：将 JS Date 对象格式化为后端 LocalDate 所需的 "YYYY-MM-DD" 字符串（不传参时默认返回今天）。
 *
 * @param {Date} [d=new Date()] 日期对象
 * @returns {string} 形如 "2026-12-30" 的日期字符串
 */
export function formatDate(d = new Date()) {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}
