<template>
  <!-- 公共复用弹窗组件：同时支持“新增一笔账单”和“编辑已有账单”两种模式 -->
  <el-dialog
    v-model="visible"
    :title="isEdit ? '编辑收支账单' : '记一笔新账单'"
    width="500px"
    destroy-on-close
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-width="88px"
      status-icon
    >
      <!-- 收支类型切换：改变时会触发 handleTypeChange 自动重置并过滤下方的分类下拉选项 -->
      <el-form-item label="收支类型" prop="type">
        <el-radio-group v-model="form.type" @change="handleTypeChange">
          <el-radio-button value="EXPENSE">支出</el-radio-button>
          <el-radio-button value="INCOME">收入</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <!-- 收支分类下拉框：只展示与上方所选 type 一致的分类（计算属性 filteredCategories） -->
      <el-form-item label="收支分类" prop="categoryId">
        <el-select
          v-model="form.categoryId"
          placeholder="请选择收支分类"
          style="width: 100%"
        >
          <el-option
            v-for="cat in filteredCategories"
            :key="cat.id"
            :label="cat.name"
            :value="cat.id"
          >
            <span class="category-dot" :style="{ backgroundColor: cat.color || '#409EFF' }" />
            <span>{{ cat.name }}</span>
          </el-option>
        </el-select>
      </el-form-item>

      <el-form-item label="账单金额" prop="amount">
        <el-input-number
          v-model="form.amount"
          :min="0.01"
          :max="99999999"
          :precision="2"
          :step="10"
          controls-position="right"
          placeholder="请输入金额"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="记账日期" prop="transactionDate">
        <el-date-picker
          v-model="form.transactionDate"
          type="date"
          value-format="YYYY-MM-DD"
          placeholder="选择日期"
          style="width: 100%"
          :clearable="false"
        />
      </el-form-item>

      <el-form-item label="支付方式" prop="paymentMethod">
        <el-select v-model="form.paymentMethod" style="width: 100%">
          <el-option
            v-for="m in PAYMENT_METHODS"
            :key="m.value"
            :label="m.label"
            :value="m.value"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="备注说明" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          maxlength="200"
          show-word-limit
          placeholder="选填：记录消费或收入的具体用途..."
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取 消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">
        {{ isEdit ? '保存修改' : '确认记账' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
/**
 * 新增 / 编辑收支账单复用弹窗组件 (QuickRecordDialog.vue)
 *
 * 【哪些父组件使用了本组件】：
 * 1. MainLayout.vue（顶栏全局「记收入 / 记一笔支出」按钮，调用本组件的 openCreate 方法）；
 * 2. TransactionView.vue（账单明细页的「记支出 / 记收入」按钮调用 openCreate，表格每行「编辑」按钮调用 openEdit）。
 *
 * 【与后端哪些类/方法有联系】：
 * - 打开弹窗时：调用 categoryApi.list() -> 后端 CategoryController.list(null) 获取最新分类下拉选项；
 * - 点击提交（新增模式）：调用 transactionApi.create(payload) -> 后端 TransactionController.create(TransactionRequest)；
 * - 点击提交（编辑模式）：调用 transactionApi.update(editId, payload) -> 后端 TransactionController.update(id, TransactionRequest)；
 * - 保存成功后：派发浏览器全局事件 window.dispatchEvent(new CustomEvent('finance-record-updated'))，
 *   通知 DashboardView.vue 和 TransactionView.vue 立即重新请求后端刷新统计数据和账单列表。
 */
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { categoryApi, transactionApi } from '@/api/finance'
import { PAYMENT_METHODS, formatDate } from '@/utils/constants'

// 控制弹窗显示/隐藏
const visible = ref(false)
// 提交按钮防重复点击加载状态
const submitting = ref(false)
// 当前是否为“编辑模式”（false 为新增模式，true 为编辑已有账单）
const isEdit = ref(false)
// 编辑模式下记录正在修改的账单主键 ID
const editId = ref(null)
// Element Plus 表单实例引用（用于调用 validate 触发表单校验）
const formRef = ref(null)
// 缓存从后端拉取到的全部分类列表（同时包含支出分类和收入分类）
const allCategories = ref([])

// 表单双向绑定数据模型（字段名与后端 TransactionRequest.java 完全一一对应）
const form = ref({
  type: 'EXPENSE',
  categoryId: null,
  amount: null,
  transactionDate: formatDate(),
  paymentMethod: 'WECHAT',
  remark: ''
})

// 前端表单必填校验规则（第一道防线，后端 TransactionRequest 上的 @Valid 注解是第二道防线）
const rules = {
  type: [{ required: true, message: '请选择收支类型', trigger: 'change' }],
  categoryId: [{ required: true, message: '请选择收支分类', trigger: 'change' }],
  amount: [{ required: true, message: '请输入账单金额', trigger: 'blur' }],
  transactionDate: [{ required: true, message: '请选择记账日期', trigger: 'change' }]
}

/**
 * 计算属性：根据当前选中的收支类型（EXPENSE 或 INCOME），动态过滤出对应类型的分类选项。
 */
const filteredCategories = computed(() =>
  allCategories.value.filter((item) => item.type === form.value.type)
)

/**
 * 从后端加载全部收支分类列表（保证用户在分类管理页刚新增的分类也能立刻出现在记账下拉框里）。
 * 调用链：categoryApi.list() -> GET /api/categories -> CategoryController.list -> CategoryServiceImpl.listCategories
 */
async function loadCategories() {
  const res = await categoryApi.list()
  allCategories.value = res.data || []
}

/**
 * 当用户在弹窗里切换“支出 / 收入”单选按钮时触发：
 * 自动把分类下拉框默认选中为新类型下的第 1 个分类，避免出现“选了收入类型，分类还停留在餐饮支出”的不匹配问题。
 */
function handleTypeChange() {
  const matched = filteredCategories.value
  form.value.categoryId = matched.length > 0 ? matched[0].id : null
}

/**
 * 对外暴露方法 1：以“新增模式”打开记账弹窗。
 * 被 MainLayout.vue 的 openQuickAdd() 和 TransactionView.vue 的 openAdd() 调用。
 *
 * @param {'EXPENSE'|'INCOME'} defaultType 初始选中的收支类型
 */
async function openCreate(defaultType = 'EXPENSE') {
  isEdit.value = false
  editId.value = null
  await loadCategories()
  form.value = {
    type: defaultType,
    categoryId: null,
    amount: null,
    transactionDate: formatDate(),
    paymentMethod: 'WECHAT',
    remark: ''
  }
  handleTypeChange()
  visible.value = true
}

/**
 * 对外暴露方法 2：以“编辑模式”打开记账弹窗，并将表格当前行的账单数据（TransactionVO）回填进表单。
 * 被 TransactionView.vue 表格操作列的 openEdit(row) 调用。
 *
 * @param {Object} row 表格当前行的账单对象（对应后端的 TransactionVO）
 */
async function openEdit(row) {
  isEdit.value = true
  editId.value = row.id
  await loadCategories()
  form.value = {
    type: row.type,
    categoryId: row.categoryId,
    amount: Number(row.amount),
    transactionDate: row.transactionDate,
    paymentMethod: row.paymentMethod || 'WECHAT',
    remark: row.remark || ''
  }
  visible.value = true
}

/**
 * 点击弹窗底部“确认记账 / 保存修改”按钮时执行：
 * 1. 先执行 Element Plus 表单校验；
 * 2. 根据 isEdit 判断是调 PUT 修改接口还是 POST 新增接口；
 * 3. 成功后关闭弹窗，并向 window 广播 'finance-record-updated' 事件通知页面刷新。
 */
async function handleSubmit() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      const payload = { ...form.value }
      if (isEdit.value && editId.value) {
        await transactionApi.update(editId.value, payload)
        ElMessage.success('账单修改成功')
      } else {
        await transactionApi.create(payload)
        ElMessage.success('记账成功')
      }
      visible.value = false
      window.dispatchEvent(new CustomEvent('finance-record-updated'))
    } finally {
      submitting.value = false
    }
  })
}

// Vue 3 <script setup> 默认组件内部属性私有，通过 defineExpose 将这两个方法暴露给父组件 ref 调用
defineExpose({
  openCreate,
  openEdit
})
</script>
