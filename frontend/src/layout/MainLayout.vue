<template>
  <!-- 系统整体后台骨架布局：左侧深色固定导航栏 + 右侧顶栏与主内容区 -->
  <div class="app-shell">
    <!-- 左侧菜单栏 -->
    <aside class="sidebar">
      <!-- 顶部系统 Logo 区，点击可回到统计汇总首页 -->
      <div class="brand-box" @click="router.push('/dashboard')">
        <div class="brand-icon">
          <el-icon :size="22"><WalletFilled /></el-icon>
        </div>
        <div class="brand-text">
          <div class="brand-name">个人收支记账</div>
          <div class="brand-tag">Personal Finance</div>
        </div>
      </div>

      <!-- Element Plus 路由导航菜单：开启 router 属性后，点击菜单项会自动跳转到 index 对应的路由路径 -->
      <el-menu
        :default-active="route.path"
        router
        class="nav-menu"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>收支统计汇总</span>
        </el-menu-item>
        <el-menu-item index="/transactions">
          <el-icon><Tickets /></el-icon>
          <span>收支账单明细</span>
        </el-menu-item>
        <el-menu-item index="/categories">
          <el-icon><CollectionTag /></el-icon>
          <span>收支分类管理</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <div class="tip-card">
          <div class="tip-title">快速记账小贴士</div>
          <div class="tip-desc">随时点击右上角「记一笔」，统计汇总与账单明细会自动同步刷新。</div>
        </div>
      </div>
    </aside>

    <!-- 右侧内容区 -->
    <div class="main-area">
      <!-- 顶部固定工具栏：左侧显示当前页面标题与今天日期，右侧常驻全局快捷记账按钮 -->
      <header class="topbar">
        <div class="topbar-left">
          <span class="current-route-title">{{ route.meta.title || '个人收支记账系统' }}</span>
          <span class="today-badge">{{ todayDisplay }}</span>
        </div>

        <div class="topbar-right">
          <el-button type="success" plain round @click="openQuickAdd('INCOME')">
            <el-icon style="margin-right: 4px"><Plus /></el-icon>
            记收入
          </el-button>
          <el-button type="primary" round @click="openQuickAdd('EXPENSE')">
            <el-icon style="margin-right: 4px"><EditPen /></el-icon>
            记一笔支出
          </el-button>
          <el-button plain round @click="router.push('/login')">
            <el-icon style="margin-right: 4px"><User /></el-icon>
            登录页
          </el-button>
        </div>
      </header>

      <!-- 子路由页面挂载出口：根据地址切换渲染 DashboardView / TransactionView / CategoryView -->
      <main class="content-body">
        <router-view />
      </main>
    </div>

    <!-- 挂载在顶层布局中的全局新增记账弹窗组件，通过 ref="quickDialogRef" 调用其暴露的 openCreate 方法 -->
    <QuickRecordDialog ref="quickDialogRef" />
  </div>
</template>

<script setup>
/**
 * 系统主框架布局组件 (MainLayout.vue)
 *
 * 【组件职责与联动关系】：
 * 1. 作为 src/router/index.js 中 '/' 父路由的布局外壳，承载三个核心业务子页面；
 * 2. 右上角提供全局「记收入」和「记一笔支出」按钮，调用子组件 QuickRecordDialog.vue 的 openCreate(type) 方法；
 * 3. 当用户在 QuickRecordDialog 中保存新账单后，弹窗会派发全局 window 事件 'finance-record-updated'，
 *    当前正处于激活状态的 DashboardView.vue 或 TransactionView.vue 监听到该事件后会自动重新请求后端刷新页面数据。
 */
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import QuickRecordDialog from '@/components/QuickRecordDialog.vue'

const route = useRoute()
const router = useRouter()
// 绑定底部 <QuickRecordDialog> 子组件实例引用
const quickDialogRef = ref(null)

/**
 * 计算属性：将系统当前时间格式化为中文年月日+星期（如“2026年12月30日 周三”），显示在顶栏徽章上。
 */
const todayDisplay = computed(() => {
  const now = new Date()
  return now.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'short'
  })
})

/**
 * 顶栏快捷记账按钮点击事件：
 * 调用子组件 QuickRecordDialog.vue 通过 defineExpose 暴露出来的 openCreate(defaultType) 方法打开新增弹窗。
 *
 * @param {'EXPENSE'|'INCOME'} type 默认选中的收支类型
 */
function openQuickAdd(type = 'EXPENSE') {
  quickDialogRef.value?.openCreate(type)
}
</script>

<style scoped>
.app-shell {
  display: flex;
  min-height: 100vh;
}

.sidebar {
  width: 236px;
  flex-shrink: 0;
  background: #0f172a;
  color: #f8fafc;
  display: flex;
  flex-direction: column;
  padding: 20px 14px;
}

.brand-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 6px 10px 22px;
  cursor: pointer;
  border-bottom: 1px solid rgba(148, 163, 184, 0.16);
  margin-bottom: 14px;
}

.brand-icon {
  width: 40px;
  height: 40px;
  border-radius: 11px;
  background: linear-gradient(135deg, #3b82f6, #10b981);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  box-shadow: 0 6px 16px rgba(37, 99, 235, 0.35);
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.4px;
}

.brand-tag {
  font-size: 11px;
  color: #94a3b8;
  margin-top: 2px;
}

.nav-menu {
  border-right: none;
  background: transparent;
  flex: 1;
  --el-menu-text-color: #cbd5e1;
  --el-menu-hover-bg-color: rgba(59, 130, 246, 0.14);
  --el-menu-active-color: #ffffff;
  --el-menu-bg-color: transparent;
}

:deep(.nav-menu .el-menu-item) {
  border-radius: 10px;
  margin-bottom: 6px;
  height: 46px;
  font-size: 14px;
}

:deep(.nav-menu .el-menu-item.is-active) {
  background: linear-gradient(90deg, #2563eb, #3b82f6);
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
}

.sidebar-footer {
  padding-top: 12px;
}

.tip-card {
  background: rgba(30, 41, 59, 0.85);
  border: 1px solid rgba(148, 163, 184, 0.16);
  border-radius: 12px;
  padding: 12px 14px;
}

.tip-title {
  font-size: 12px;
  font-weight: 600;
  color: #93c5fd;
  margin-bottom: 4px;
}

.tip-desc {
  font-size: 12px;
  color: #94a3b8;
  line-height: 1.5;
}

.main-area {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  height: 64px;
  background: #ffffff;
  border-bottom: 1px solid var(--border-light);
  padding: 0 28px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: sticky;
  top: 0;
  z-index: 20;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.current-route-title {
  font-size: 17px;
  font-weight: 700;
  color: var(--text-primary);
}

.today-badge {
  font-size: 12px;
  color: var(--text-regular);
  background: #f1f5f9;
  padding: 4px 10px;
  border-radius: 20px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.content-body {
  padding: 24px 28px;
  flex: 1;
}
</style>
