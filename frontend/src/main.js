import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'
import './styles/main.css'

/**
 * 前端 Vue 3 应用全局启动入口文件（对应后端的 PersonalFinanceApplication.java）
 *
 * 【执行流程与关联文件】：
 * 1. 创建根组件 App.vue 的应用实例；
 * 2. 循环将 @element-plus/icons-vue 中的所有图标注册为全局组件（使 CategoryView.vue / DashboardView.vue 中
 *    可以通过 <component :is="cat.icon" /> 动态渲染数据库里存储的图标名，如 "Food"、"Wallet"）；
 * 3. 注册 Element Plus 组件库并注入中文语言包 zhCn（使日期选择器、分页器、空状态默认显示中文）；
 * 4. 挂载 router/index.js 路由实例，最后把整个应用渲染到 index.html 的 <div id="app"> 容器中。
 */
const app = createApp(App)

for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(ElementPlus, { locale: zhCn })
app.use(router)
app.mount('#app')
