<template>
  <div class="category-page">
    <div class="page-card">
      <!-- 顶部标题与新增分类按钮 -->
      <div class="page-header">
        <div>
          <h2 class="page-title">收支分类管理</h2>
          <p class="page-subtitle">个性化管理支出与收入分类，支持自定义主题色、图标与展示顺序</p>
        </div>
        <el-button type="primary" icon="Plus" @click="openCreateDialog">
          新增{{ activeType === 'EXPENSE' ? '支出' : '收入' }}分类
        </el-button>
      </div>

      <!-- 支出分类 / 收入分类标签页切换：切换时自动触发 fetchCategories 按类型重新查询 -->
      <el-tabs v-model="activeType" @tab-change="fetchCategories">
        <el-tab-pane label="支出分类" name="EXPENSE" />
        <el-tab-pane label="收入分类" name="INCOME" />
      </el-tabs>

      <!-- 分类卡片响应式网格（对应后端 CategoryVO 列表） -->
      <div v-loading="loading" class="cat-grid">
        <div v-for="cat in categoryList" :key="cat.id" class="cat-card">
          <div class="cat-card-main">
            <div
              class="cat-avatar"
              :style="{ backgroundColor: (cat.color || '#3b82f6') + '1f', color: cat.color || '#3b82f6' }"
            >
              <el-icon :size="22"><component :is="cat.icon || 'Wallet'" /></el-icon>
            </div>
            <div class="cat-meta">
              <div class="cat-name-row">
                <span class="cat-name">{{ cat.name }}</span>
                <el-tag v-if="cat.isDefault" size="small" type="info" effect="plain">系统默认</el-tag>
                <el-tag v-else size="small" type="primary" effect="plain">自定义</el-tag>
              </div>
              <div class="cat-sub">
                已关联 <b>{{ cat.transactionCount || 0 }}</b> 笔账单 · 排序 {{ cat.sortOrder }}
              </div>
            </div>
          </div>

          <div class="cat-actions">
            <el-button type="primary" link icon="Edit" @click="openEditDialog(cat)">编辑</el-button>
            <el-popconfirm
              :title="
                cat.transactionCount > 0
                  ? `该分类下已有 ${cat.transactionCount} 笔账单，需先转移账单才能删除，确定尝试删除？`
                  : `确定删除分类「${cat.name}」吗？`
              "
              confirm-button-text="确 定"
              cancel-button-text="取 消"
              @confirm="handleDelete(cat.id)"
            >
              <template #reference>
                <el-button type="danger" link icon="Delete">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>
      </div>

      <el-empty
        v-if="!loading && categoryList.length === 0"
        description="暂无分类数据，点击右上角新增吧"
      />
    </div>

    <!-- 新增 / 编辑分类弹窗（提交表单结构与后端 CategoryRequest.java 严格对应） -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑收支分类' : '新增收支分类'"
      width="480px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="86px">
        <el-form-item label="收支类型" prop="type">
          <!-- 编辑已有分类时禁用类型切换（:disabled="isEdit"），与后端 CategoryMapper.update 不修改 type 保持一致 -->
          <el-radio-group v-model="form.type" :disabled="isEdit">
            <el-radio-button value="EXPENSE">支出分类</el-radio-button>
            <el-radio-button value="INCOME">收入分类</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="分类名称" prop="name">
          <el-input
            v-model="form.name"
            maxlength="20"
            show-word-limit
            placeholder="例如：数码电器、稿费补贴"
          />
        </el-form-item>

        <el-form-item label="代表颜色" prop="color">
          <div class="color-picker-row">
            <div
              v-for="c in PRESET_COLORS"
              :key="c"
              class="color-swatch"
              :class="{ active: form.color === c }"
              :style="{ backgroundColor: c }"
              @click="form.color = c"
            />
            <el-color-picker v-model="form.color" />
          </div>
        </el-form-item>

        <el-form-item label="选择图标" prop="icon">
          <div class="icon-grid">
            <div
              v-for="ic in CATEGORY_ICONS"
              :key="ic"
              class="icon-option"
              :class="{ selected: form.icon === ic }"
              @click="form.icon = ic"
            >
              <el-icon :size="18"><component :is="ic" /></el-icon>
            </div>
          </div>
        </el-form-item>

        <el-form-item label="显示排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保 存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * 收支分类管理页面组件 (CategoryView.vue)
 *
 * 【与后端哪些类/方法有联系】：
 * 1. fetchCategories() -> categoryApi.list(activeType) -> 后端 CategoryController.list(type)
 *                      -> CategoryServiceImpl.listCategories -> CategoryMapper.listAll（带出每个分类已关联的账单笔数）；
 * 2. handleSave()      -> 新增调 categoryApi.create(form) -> CategoryController.create(CategoryRequest)
 *                      -> 编辑调 categoryApi.update(editId, form) -> CategoryController.update(id, CategoryRequest)；
 * 3. handleDelete(id)  -> categoryApi.remove(id) -> CategoryController.delete(id)
 *                      -> CategoryServiceImpl.deleteCategory（内部调用 TransactionRecordMapper.countByCategoryId 拦截删除已被使用的分类）。
 */
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { categoryApi } from '@/api/finance'
import { CATEGORY_ICONS, PRESET_COLORS } from '@/utils/constants'

const loading = ref(false)
const saving = ref(false)
// 当前激活的标签页：'EXPENSE'（支出分类）或 'INCOME'（收入分类）
const activeType = ref('EXPENSE')
// 当前标签页下的分类列表（元素结构对应后端 CategoryVO）
const categoryList = ref([])

const dialogVisible = ref(false)
const isEdit = ref(false)
const editId = ref(null)
const formRef = ref(null)

// 新增/编辑分类表单数据（对应后端 CategoryRequest.java）
const form = ref({
  name: '',
  type: 'EXPENSE',
  icon: 'Wallet',
  color: '#3B82F6',
  sortOrder: 10
})

const rules = {
  name: [{ required: true, message: '请输入分类名称', trigger: 'blur' }]
}

/**
 * 按当前选中的收支类型（EXPENSE / INCOME）请求后端分类列表。
 */
async function fetchCategories() {
  loading.value = true
  try {
    const res = await categoryApi.list(activeType.value)
    categoryList.value = res.data || []
  } finally {
    loading.value = false
  }
}

/**
 * 点击右上角“新增分类”按钮：初始化默认表单值（自动排在当前分类列表末尾）并打开弹窗。
 */
function openCreateDialog() {
  isEdit.value = false
  editId.value = null
  form.value = {
    name: '',
    type: activeType.value,
    icon: 'Wallet',
    color: activeType.value === 'EXPENSE' ? '#F97316' : '#10B981',
    sortOrder: categoryList.value.length + 1
  }
  dialogVisible.value = true
}

/**
 * 点击某张分类卡片的“编辑”按钮：将该卡片现有的名称、图标、颜色、排序回填进表单并打开弹窗。
 */
function openEditDialog(cat) {
  isEdit.value = true
  editId.value = cat.id
  form.value = {
    name: cat.name,
    type: cat.type,
    icon: cat.icon || 'Wallet',
    color: cat.color || '#3B82F6',
    sortOrder: cat.sortOrder ?? 10
  }
  dialogVisible.value = true
}

/**
 * 点击弹窗“保存”按钮：校验通过后调用后端新增或修改分类接口，成功后刷新分类网格。
 */
async function handleSave() {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    saving.value = true
    try {
      if (isEdit.value && editId.value) {
        await categoryApi.update(editId.value, form.value)
        ElMessage.success('分类修改成功')
      } else {
        await categoryApi.create(form.value)
        ElMessage.success('新增分类成功')
      }
      dialogVisible.value = false
      fetchCategories()
    } finally {
      saving.value = false
    }
  })
}

/**
 * 确认删除分类：调用后端 DELETE /api/categories/{id}。
 * 若该分类下已有账单记录，后端 CategoryServiceImpl 会抛出 BusinessException，
 * 由 src/utils/request.js 响应拦截器自动弹出红色错误提示，不会误删数据。
 */
async function handleDelete(id) {
  await categoryApi.remove(id)
  ElMessage.success('分类已删除')
  fetchCategories()
}

onMounted(() => {
  fetchCategories()
})
</script>

<style scoped>
.cat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 16px;
  margin-top: 8px;
}

.cat-card {
  border: 1px solid var(--border-light);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 14px;
  background: #ffffff;
  transition: transform 0.15s, box-shadow 0.15s;
}

.cat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px -6px rgba(15, 23, 42, 0.1);
}

.cat-card-main {
  display: flex;
  align-items: center;
  gap: 14px;
}

.cat-avatar {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.cat-name-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cat-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.cat-sub {
  font-size: 12px;
  color: var(--text-secondary);
  margin-top: 4px;
}

.cat-actions {
  display: flex;
  justify-content: flex-end;
  border-top: 1px dashed #e2e8f0;
  padding-top: 10px;
}

.color-picker-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.color-swatch {
  width: 24px;
  height: 24px;
  border-radius: 6px;
  cursor: pointer;
  border: 2px solid transparent;
  transition: transform 0.15s;
}

.color-swatch.active {
  transform: scale(1.15);
  border-color: #0f172a;
}

.icon-grid {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
  width: 100%;
}

.icon-option {
  height: 38px;
  border: 1px solid var(--border-light);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--text-regular);
  transition: all 0.15s;
}

.icon-option:hover {
  border-color: var(--brand-primary);
  color: var(--brand-primary);
}

.icon-option.selected {
  background: #eff6ff;
  border-color: var(--brand-primary);
  color: var(--brand-primary);
}
</style>
