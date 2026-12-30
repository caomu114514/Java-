<template>
  <div class="login-page">
    <div class="login-card">
      <!-- 左侧品牌与功能介绍区 -->
      <div class="login-aside">
        <div class="aside-brand">
          <div class="aside-logo">
            <el-icon :size="24"><WalletFilled /></el-icon>
          </div>
          <span>Personal Finance</span>
        </div>

        <h1 class="aside-title">个人收支记账系统</h1>
        <p class="aside-desc">
          简洁清晰的日常收支记录与月度财务汇总工具，助你轻松掌握每一笔资金流向。
        </p>

        <div class="aside-points">
          <div class="point-item">
            <el-icon><CircleCheckFilled /></el-icon>
            <span>收入与支出快速记账、多条件组合筛选</span>
          </div>
          <div class="point-item">
            <el-icon><CircleCheckFilled /></el-icon>
            <span>收支分类自由定制颜色、图标与排序</span>
          </div>
          <div class="point-item">
            <el-icon><CircleCheckFilled /></el-icon>
            <span>月度收支结余、分类占比与大额消费汇总</span>
          </div>
        </div>
      </div>

      <!-- 右侧登录 / 注册表单区 -->
      <div class="login-main">
        <el-tabs v-model="activeTab" class="login-tabs">
          <!-- 标签页 1：账号登录 -->
          <el-tab-pane label="账号登录" name="login">
            <p class="form-subtitle">欢迎回来，请输入账号密码登录系统</p>

            <el-form
              ref="loginFormRef"
              :model="loginForm"
              :rules="loginRules"
              size="large"
              @keyup.enter="handleLogin"
            >
              <el-form-item prop="username">
                <el-input
                  v-model="loginForm.username"
                  placeholder="请输入用户名（如 admin）"
                  prefix-icon="User"
                  clearable
                />
              </el-form-item>

              <el-form-item prop="password">
                <el-input
                  v-model="loginForm.password"
                  type="password"
                  show-password
                  placeholder="请输入登录密码"
                  prefix-icon="Lock"
                />
              </el-form-item>

              <el-button
                type="primary"
                size="large"
                class="submit-btn"
                :loading="loading"
                @click="handleLogin"
              >
                登 录
              </el-button>

              <!-- 调试辅助栏：一键填入 sys_user 表预置的测试账号 -->
              <div class="helper-bar">
                <span>测试账号：<code>admin</code> / <code>123456</code></span>
                <el-button type="primary" link @click="fillTestAccount">
                  一键填入
                </el-button>
              </div>
            </el-form>
          </el-tab-pane>

          <!-- 标签页 2：用户注册（若后端暂不写注册接口可忽略，写好后可直接复用此表单） -->
          <el-tab-pane label="注册账号" name="register">
            <p class="form-subtitle">创建一个新的个人记账账号</p>

            <el-form
              ref="registerFormRef"
              :model="registerForm"
              :rules="registerRules"
              size="large"
              @keyup.enter="handleRegister"
            >
              <el-form-item prop="username">
                <el-input
                  v-model="registerForm.username"
                  placeholder="设置用户名（3~20位字母/数字/下划线）"
                  prefix-icon="User"
                  clearable
                />
              </el-form-item>

              <el-form-item prop="nickname">
                <el-input
                  v-model="registerForm.nickname"
                  placeholder="设置用户昵称（如：张同学）"
                  prefix-icon="Postcard"
                  clearable
                />
              </el-form-item>

              <el-form-item prop="password">
                <el-input
                  v-model="registerForm.password"
                  type="password"
                  show-password
                  placeholder="设置登录密码（至少 6 位）"
                  prefix-icon="Lock"
                />
              </el-form-item>

              <el-form-item prop="confirmPassword">
                <el-input
                  v-model="registerForm.confirmPassword"
                  type="password"
                  show-password
                  placeholder="再次确认登录密码"
                  prefix-icon="Lock"
                />
              </el-form-item>

              <el-button
                type="success"
                size="large"
                class="submit-btn"
                :loading="loading"
                @click="handleRegister"
              >
                注 册
              </el-button>
            </el-form>
          </el-tab-pane>
        </el-tabs>

        <!-- 开发调试期间保留的快捷返回入口，接入正式登录守卫后可移除 -->
        <div class="back-home">
          <el-button link type="info" @click="router.push('/dashboard')">
            暂不登录，返回统计首页 &rarr;
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
/**
 * 用户登录与注册页面组件 (LoginView.vue)
 *
 * 【当前职责说明】：
 * 1. 已完成登录表单（username, password）与注册表单（username, nickname, password, confirmPassword）的界面布局和前端表单校验规则；
 * 2. 对应数据库 sql/init.sql 中的 sys_user 表（字段：id, username, password, nickname）；
 * 3. 前后端联调交互（Axios 请求调用、JWT Token 存储到 localStorage、请求头携带 Authorization、路由拦截跳转）
 *    已在下方 handleLogin() 与 handleRegister() 中预留好接入位置，等后端登录接口编写完成后直接对接。
 */
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const router = useRouter()
// 当前激活标签页：'login' 或 'register'
const activeTab = ref('login')
// 提交按钮加载态
const loading = ref(false)

const loginFormRef = ref(null)
const registerFormRef = ref(null)

// 登录表单数据模型（对应 sys_user 表的 username 与 password 字段）
const loginForm = ref({
  username: '',
  password: ''
})

// 注册表单数据模型（对应 sys_user 表的 username、nickname、password 字段）
const registerForm = ref({
  username: '',
  nickname: '',
  password: '',
  confirmPassword: ''
})

// 登录表单校验规则
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

// 注册表单校验规则（含两次输入密码一致性校验）
const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度需在 3~20 个字符之间', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '用户名仅支持字母、数字和下划线', trigger: 'blur' }
  ],
  nickname: [
    { required: true, message: '请输入用户昵称', trigger: 'blur' },
    { max: 20, message: '昵称不能超过 20 个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度需在 6~32 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== registerForm.value.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

/**
 * 一键将 sql/init.sql 中预置的测试账号填入登录框，方便快速联调测试。
 */
function fillTestAccount() {
  loginForm.value.username = 'admin'
  loginForm.value.password = '123456'
}

/**
 * 点击“登录”按钮处理函数（已做好前端表单校验，预留后端接口联调位置）。
 */
async function handleLogin() {
  if (!loginFormRef.value) return
  await loginFormRef.value.validate(async (valid) => {
    if (!valid) return
    // TODO: 等后端登录接口写好后，在此处接入 Axios 登录请求、保存 JWT Token 并跳转 '/dashboard'
    ElMessage.info(`表单校验通过（账号：${loginForm.value.username}），等待接入后端登录接口`)
  })
}

/**
 * 点击“注册”按钮处理函数（已做好前端表单校验，预留后端注册接口联调位置）。
 */
async function handleRegister() {
  if (!registerFormRef.value) return
  await registerFormRef.value.validate(async (valid) => {
    if (!valid) return
    // TODO: 等后端注册接口写好后，在此处接入 Axios 注册请求
    ElMessage.info(`注册表单校验通过（账号：${registerForm.value.username}），等待接入后端注册接口`)
  })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: radial-gradient(circle at top left, #dbeafe 0%, #f1f5f9 50%, #ecfdf5 100%);
}

.login-card {
  width: 880px;
  max-width: 100%;
  background: #ffffff;
  border-radius: 20px;
  overflow: hidden;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  box-shadow: 0 22px 54px -14px rgba(15, 23, 42, 0.16);
}

.login-aside {
  background: linear-gradient(145deg, #0f172a 0%, #1e3a8a 65%, #0f766e 100%);
  color: #ffffff;
  padding: 44px 38px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.aside-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  font-weight: 600;
  color: #bfdbfe;
  margin-bottom: 24px;
}

.aside-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3b82f6, #10b981);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
}

.aside-title {
  margin: 0 0 12px;
  font-size: 27px;
  font-weight: 800;
  letter-spacing: 0.5px;
}

.aside-desc {
  margin: 0 0 30px;
  font-size: 14px;
  line-height: 1.7;
  color: #cbd5e1;
}

.aside-points {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.point-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #e2e8f0;
  background: rgba(255, 255, 255, 0.08);
  padding: 10px 14px;
  border-radius: 10px;
}

.point-item .el-icon {
  color: #34d399;
  font-size: 17px;
  flex-shrink: 0;
}

.login-main {
  padding: 40px 38px 32px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.form-subtitle {
  margin: 4px 0 20px;
  font-size: 13px;
  color: var(--text-secondary);
}

.submit-btn {
  width: 100%;
  margin-top: 6px;
  font-weight: 600;
  border-radius: 10px;
}

.helper-bar {
  margin-top: 18px;
  padding: 10px 14px;
  background: #f8fafc;
  border: 1px dashed #cbd5e1;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  color: var(--text-regular);
}

.helper-bar code {
  background: #e2e8f0;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.back-home {
  margin-top: 18px;
  text-align: right;
}

@media (max-width: 768px) {
  .login-card {
    grid-template-columns: 1fr;
  }
  .login-aside {
    padding: 28px 24px;
  }
  .login-main {
    padding: 28px 24px;
  }
}
</style>
