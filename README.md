# 个人收支记账系统（Spring Boot 3 + 原生 MyBatis + Vue 3）

一套面向 Java Web 课程设计的前后端分离「个人收支记账系统」。后端采用 **Spring Boot 3 + 原生 MyBatis+ MySQL**，前端采用 **Vue 3 + Vite + Element Plus**，免登录开箱直达统计汇总页。

---

## 一、技术栈说明

| 层级         | 技术选型                                 | 说明                                                                                    |
|:---------- |:------------------------------------ |:------------------------------------------------------------------------------------- |
| **后端框架**   | Spring Boot 3.2.0 (JDK 17 / 21)      | RESTful 接口设计、`jakarta.validation` 参数校验、全局统一异常处理                                       |
| **持久层**    | 原生 MyBatis 3.0.3（纯注解 SQL）+ MySQL 8.0 | `@Select` / `@Insert` / `@Update` / `@Delete` 注解将 SQL 与 Java 代码直接集成在 Mapper 类中（无 XML） |
| **前端框架**   | Vue 3 (`<script setup>`) + Vite 5    | 组合式 API、Vue Router 4、Axios 请求拦截封装                                                     |
| **UI 组件库** | Element Plus                         | 响应式统计卡片、多维数据表格、表单校验弹窗                                                                 |

---

## 二、项目目录结构

```text
个人收支记账系统/
├── sql/
│   └── init.sql                 # MySQL 建库建表脚本（fin_category + fin_transaction）及跨月演示数据
├── backend/                     # Spring Boot 3 + 原生 MyBatis 后端工程
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/finance/
│       │   ├── common/          # 统一响应体 Result、自定义业务异常、全局异常处理
│       │   ├── config/          # CORS 跨域配置
│       │   ├── controller/      # REST 控制器 (Category / Transaction / Stats / Health)
│       │   ├── dto/             # 请求参数 DTO 与校验注解
│       │   ├── entity/          # 数据库实体类 (Category / TransactionRecord)
│       │   ├── mapper/          # MyBatis Mapper 接口
│       │   ├── service/         # 业务层接口与实现类
│       │   └── vo/              # 前端展示视图对象 VO
│       ├── main/resources/
│       │   └── application.yml  # 服务端口、MySQL 连接配置、MyBatis 驼峰映射配置
│       └── test/                # JUnit 5 + Mockito 核心业务逻辑单元测试
└── frontend/                    # Vue 3 + Vite 前端工程
    ├── package.json
    ├── vite.config.js           # 开发端口 5375 及 /api 代理转发至后端 localhost:8081
    └── src/
        ├── api/finance.js       # 后端 REST API 封装
        ├── components/          # 全局快捷「记一笔」新增/编辑账单弹窗
        ├── layout/MainLayout.vue# 左侧菜单导航与顶栏布局
        ├── router/index.js      # 前端路由配置（默认直达统计看板）
        ├── utils/               # Axios 封装、金额格式化与图标/颜色常量
        └── views/               # 统计看板、收支账单明细、收支分类管理三大核心页面
```

---

## 三、核心功能模块

1. **收支记录增删改查**
   - 顶栏全局「记收入 / 记一笔支出」快捷按钮与账单明细页均可随时新增、编辑、气泡确认删除账单。
   - 后端严格校验金额精度、日期合法性以及所选分类与收支类型（`INCOME` / `EXPENSE`）的一致性。
2. **收支分类管理与多条件组合筛选**
   - 内置 8 个常用支出分类与 5 个常用收入分类，支持自定义新增、编辑分类名称、主题颜色、图标和排序号。
   - 删除分类前自动检测关联账单数量，防止误删导致历史账单数据损坏。
   - 账单明细页支持**快捷时间（全部/本月/上月/本年）+ 自定义日期范围 + 收支类型 + 联动分类 + 支付方式 + 金额区间 + 备注/分类名关键词**组合检索，并实时展示当前筛选条件下的收入合计、支出合计与净差额。
3. **月度收支统计汇总**
   - 支持自由选择任意月份查看统计报告。
   - 核心指标卡片展示当月总收入、总支出、净结余、记账总笔数与储蓄率。
   - 表格化清晰展示「支出分类统计汇总」、「收入分类统计汇总」、「当月分日收支汇总表」，底部附带「本月最近收支动态」。

---

## 四、本地运行步骤

### 1. 初始化 MySQL 数据库

1. 启动本地 MySQL 服务（默认端口 `3306`）。
2. 在 Navicat / DataGrip / MySQL 命令行中运行 [sql/init.sql](sql/init.sql)，自动创建 `personal_finance` 数据库、两张业务表及跨月演示账单。
3. 检查 [backend/src/main/resources/application.yml](backend/src/main/resources/application.yml) 中的 `spring.datasource.username` 与 `password`（默认 `root` / `123456`），按本机 MySQL 实际密码修改即可。

### 2. 启动 Spring Boot 后端（端口 `8081`）

- **IDEA 启动**：用 IntelliJ IDEA 打开 `backend` 文件夹，运行 `com.finance.PersonalFinanceApplication`。
- **命令行启动**：
  
  ```powershell
  cd backend
  mvn spring-boot:run
  ```

### 3. 启动 Vue 3 前端（端口 `5375`）

```powershell
cd frontend
pnpm install
pnpm run dev
```

打开浏览器访问 `http://localhost:5375`，即可直接进入个人收支统计看板。

---

## 五、后端 REST 接口列表

| 模块   | 请求方式与路径                                                  | 说明                 |
|:---- |:-------------------------------------------------------- |:------------------ |
| 统计看板 | `GET /api/stats/dashboard?year=2026&month=12` | 查询指定月份的汇总指标、分类占比及最近动态 |
| 账单明细 | `GET /api/transactions`                                  | 多条件组合筛选分页查询及筛选收支小计 |
| 账单明细 | `POST /api/transactions`                                 | 新增一笔收入或支出账单        |
| 账单明细 | `PUT /api/transactions/{id}`                             | 修改指定账单记录           |
| 账单明细 | `DELETE /api/transactions/{id}`                          | 删除指定账单记录           |
| 分类管理 | `GET /api/categories?type=EXPENSE`                       | 查询分类列表及各分类关联账单笔数   |
| 分类管理 | `POST /api/categories`                                   | 新增自定义收支分类          |
| 分类管理 | `PUT /api/categories/{id}`                               | 修改分类名称、图标、主题色与排序   |
| 分类管理 | `DELETE /api/categories/{id}`                            | 删除无关联账单的分类         |


