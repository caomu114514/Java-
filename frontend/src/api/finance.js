import request from '@/utils/request'

/**
 * 前端所有后端 REST 接口集中定义模块
 *
 * 【文件作用】：
 * 将前端页面与具体 URL 字符串解耦，按后端的三个 Controller 划分为 categoryApi、transactionApi、statsApi 三组方法，
 * 底层统一通过 src/utils/request.js 发起 Axios 请求。
 */

/**
 * 一、收支分类管理接口 —— 一一对应后端 CategoryController.java (/api/categories)
 */
export const categoryApi = {
  /**
   * 查询分类列表（含各分类关联账单数）
   * - 对应后端：CategoryController.list(type) -> GET /api/categories?type=...
   * - 前端调用方：CategoryView.vue (fetchCategories)、TransactionView.vue (loadCategories)、QuickRecordDialog.vue (loadCategories)
   */
  list(type) {
    return request.get('/categories', { params: type ? { type } : {} })
  },

  /**
   * 新增自定义收支分类
   * - 对应后端：CategoryController.create(CategoryRequest) -> POST /api/categories
   * - 前端调用方：CategoryView.vue (handleSave 新增分支)
   */
  create(data) {
    return request.post('/categories', data)
  },

  /**
   * 修改指定 ID 的收支分类
   * - 对应后端：CategoryController.update(id, CategoryRequest) -> PUT /api/categories/{id}
   * - 前端调用方：CategoryView.vue (handleSave 编辑分支)
   */
  update(id, data) {
    return request.put(`/categories/${id}`, data)
  },

  /**
   * 删除指定 ID 的收支分类
   * - 对应后端：CategoryController.delete(id) -> DELETE /api/categories/{id}
   * - 前端调用方：CategoryView.vue (handleDelete)
   */
  remove(id) {
    return request.delete(`/categories/${id}`)
  }
}

/**
 * 二、收支账单明细接口 —— 一一对应后端 TransactionController.java (/api/transactions)
 */
export const transactionApi = {
  /**
   * 多条件组合筛选分页查询账单列表 + 筛选收支总额统计
   * - 对应后端：TransactionController.page(TransactionQuery) -> GET /api/transactions
   * - 前端调用方：TransactionView.vue (fetchTransactions)
   */
  page(params) {
    return request.get('/transactions', { params })
  },

  /**
   * 新增记账记录
   * - 对应后端：TransactionController.create(TransactionRequest) -> POST /api/transactions
   * - 前端调用方：QuickRecordDialog.vue (handleSubmit 新增分支)
   */
  create(data) {
    return request.post('/transactions', data)
  },

  /**
   * 修改指定 ID 的账单记录
   * - 对应后端：TransactionController.update(id, TransactionRequest) -> PUT /api/transactions/{id}
   * - 前端调用方：QuickRecordDialog.vue (handleSubmit 编辑分支)
   */
  update(id, data) {
    return request.put(`/transactions/${id}`, data)
  },

  /**
   * 删除指定 ID 的账单记录
   * - 对应后端：TransactionController.remove(id) -> DELETE /api/transactions/{id}
   * - 前端调用方：TransactionView.vue (handleDelete)
   */
  remove(id) {
    return request.delete(`/transactions/${id}`)
  }
}

/**
 * 三、收支统计汇总看板接口 —— 对应后端 StatsController.java (/api/stats)
 */
export const statsApi = {
  /**
   * 按指定年月（year, month）获取月度统计汇总全量数据
   * - 对应后端：StatsController.dashboard(year, month) -> GET /api/stats/dashboard
   * - 前端调用方：DashboardView.vue (fetchDashboard)
   */
  dashboard(params) {
    return request.get('/stats/dashboard', { params })
  }
}
