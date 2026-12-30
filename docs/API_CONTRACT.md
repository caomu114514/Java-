# 个人收支记账系统 · 前后端接口契约文档（API Contract）

本文档基于当前后端代码（Spring Boot 3.2.0 + MyBatis）与前端封装（Vue 3 + Axios）整理，作为前后端联调、测试与后续扩展的唯一接口约定。

---

## 一、基础约定

| 项目 | 约定说明 |
| :--- | :--- |
| **后端服务地址** | `http://localhost:8081` |
| **前端开发代理** | Vite（`http://localhost:5375`）将 `/api/*` 代理转发至 `http://localhost:8081/api/*` |
| **Axios BaseURL** | `/api`（前端文件：`frontend/src/utils/request.js`，超时 `12000ms`） |
| **请求/响应编码** | `Content-Type: application/json; charset=UTF-8` |
| **日期格式** | 统一使用 `yyyy-MM-dd`（如 `"2026-12-30"`） |
| **金额格式** | 十进制数值（后端 `BigDecimal`，前端展示保留两位小数，如 `36.50`） |
| **跨域配置** | 后端 `WebMvcConfig` 对 `/api/**` 允许 `GET / POST / PUT / DELETE / OPTIONS` |

---

## 二、统一响应结构与状态码

所有接口（包括正常返回与全局异常捕获）统一由后端 `com.finance.common.Result<T>` 包装返回：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
| :--- | :--- | :--- |
| `code` | `int` | 业务状态码（注意：HTTP 状态码统一为 `200`，业务成败以 JSON 内的 `code` 为准） |
| `message` | `string` | 给前端用户或开发者的中文提示语 |
| `data` | `T \| null` | 业务数据载荷；增/删/改接口及异常响应时为 `null` |

### 业务状态码定义（`GlobalExceptionHandler`）

| `code` | 含义 | 典型触发场景 | 前端统一处理（`request.js`） |
| :--- | :--- | :--- | :--- |
| `200` | 成功 | 业务正常完成 | 直接返回 `res`，页面读取 `res.data` |
| `400` | 客户端参数或业务规则错误 | `@Valid` 校验失败、日期/金额区间倒置、分类不存在、分类与类型不匹配、删除有关联账单的分类、JSON 格式错误 | 自动 `ElMessage.error(res.message)` 并 `Promise.reject` |
| `500` | 服务端或数据库异常 | MySQL 未启动、账号密码错误、库表未初始化、未知系统异常 | 自动 `ElMessage.error(res.message)` 并 `Promise.reject` |

---

## 三、全局枚举字典

### 1. 收支类型（`type`）

| 枚举值 | 中文含义 |
| :--- | :--- |
| `EXPENSE` | 支出 |
| `INCOME` | 收入 |

### 2. 支付 / 收款方式（`paymentMethod`）

| 枚举值 | 中文含义 | 说明 |
| :--- | :--- | :--- |
| `WECHAT` | 微信支付 | 新增/修改账单未传时的后端默认值 |
| `ALIPAY` | 支付宝 | |
| `BANK_CARD` | 银行卡 | |
| `CASH` | 现金 | |
| `OTHER` | 其他 | |

---

## 四、模块一：月度收支统计汇总（`StatsController`）

### 1. 获取月度统计看板数据

- **接口路径**：`GET /api/stats/dashboard`
- **前端封装**：`statsApi.dashboard(params)`

#### Query 参数

| 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| `year` | `Integer` | 否 | 目标年份（有效范围 `2000~2100`，不传或越界默认当前年） |
| `month` | `Integer` | 否 | 目标月份（有效范围 `1~12`，不传或越界默认当前月） |

#### 响应数据结构（`Result<DashboardStatsVO>`）

| 字段 | 类型 | 说明 |
| :--- | :--- | :--- |
| `periodLabel` | `string` | 统计月份中文标题（如 `"2026年12月"`） |
| `totalIncome` | `number` | 当月总收入 |
| `totalExpense` | `number` | 当月总支出 |
| `balance` | `number` | 当月净结余（`totalIncome - totalExpense`） |
| `transactionCount` | `number` | 当月记账总笔数（`incomeCount + expenseCount`） |
| `incomeCount` | `number` | 当月收入笔数 |
| `expenseCount` | `number` | 当月支出笔数 |
| `trendList` | `TrendPointVO[]` | 当月分日收支汇总列表（按日期升序，仅含发生过记账的日期） |
| `expenseCategoryStats` | `CategoryStatVO[]` | 支出分类统计汇总（按金额降序） |
| `incomeCategoryStats` | `CategoryStatVO[]` | 收入分类统计汇总（按金额降序） |
| `recentTransactions` | `TransactionVO[]` | 当月最近 6 笔收支动态（按日期、ID 倒序） |

#### 子对象结构

- **`TrendPointVO`**：`period` (`string`, `yyyy-MM-dd`)、`income` (`number`)、`expense` (`number`)、`balance` (`number`)
- **`CategoryStatVO`**：`categoryId` (`number`)、`categoryName` (`string`)、`categoryColor` (`string`)、`amount` (`number`)、`count` (`number`)、`percentage` (`number`, 百分比数值如 `75.00`)

#### 响应示例

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "periodLabel": "2026年12月",
    "totalIncome": 7506.50,
    "totalExpense": 1921.30,
    "balance": 5585.20,
    "transactionCount": 11,
    "incomeCount": 4,
    "expenseCount": 7,
    "trendList": [
      { "period": "2026-12-01", "income": 5200.00, "expense": 0.00, "balance": 5200.00 },
      { "period": "2026-12-02", "income": 0.00, "expense": 1236.50, "balance": -1236.50 }
    ],
    "expenseCategoryStats": [
      { "categoryId": 4, "categoryName": "居住水电", "categoryColor": "#8B5CF6", "amount": 1200.00, "count": 1, "percentage": 62.46 }
    ],
    "incomeCategoryStats": [
      { "categoryId": 9, "categoryName": "工资薪金", "categoryColor": "#10B981", "amount": 5200.00, "count": 1, "percentage": 69.27 }
    ],
    "recentTransactions": [
      {
        "id": 11,
        "categoryId": 6,
        "categoryName": "休闲娱乐",
        "categoryIcon": "Film",
        "categoryColor": "#F59E0B",
        "type": "EXPENSE",
        "amount": 79.80,
        "transactionDate": "2026-12-09",
        "paymentMethod": "WECHAT",
        "remark": "周末电影票两张"
      }
    ]
  }
}
```

---

## 五、模块二：收支账单明细（`TransactionController`）

### 1. 多条件组合筛选分页查询

- **接口路径**：`GET /api/transactions`
- **前端封装**：`transactionApi.page(params)`

#### Query 参数（`TransactionQuery`，全部可选，多条件按 AND 叠加）

| 参数名 | 类型 | 默认值 | 说明 |
| :--- | :--- | :--- | :--- |
| `pageNum` | `int` | `1` | 页码（从 1 开始，小于 1 自动兜底为 1） |
| `pageSize` | `int` | `10` | 每页条数（自动限制在 `1~100` 之间） |
| `type` | `string` | `null` | 收支类型：`EXPENSE` / `INCOME` |
| `categoryId` | `Long` | `null` | 收支分类 ID |
| `paymentMethod` | `string` | `null` | 支付方式枚举值 |
| `keyword` | `string` | `null` | 关键词模糊搜索（同时匹配账单备注 `remark` 与分类名称 `categoryName`） |
| `startDate` | `string` | `null` | 起始日期（含当天，格式 `yyyy-MM-dd`） |
| `endDate` | `string` | `null` | 结束日期（含当天，格式 `yyyy-MM-dd`） |
| `minAmount` | `number` | `null` | 最低金额下限（含） |
| `maxAmount` | `number` | `null` | 最高金额上限（含） |

> **业务校验规则**：若 `startDate > endDate` 返回 `400 "开始日期不能晚于结束日期"`；若 `minAmount > maxAmount` 返回 `400 "最低金额不能大于最高金额"`。

#### 响应数据结构（`Result<PageVO<TransactionVO>>`）

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "total": 11,
    "pageNum": 1,
    "pageSize": 10,
    "totalIncome": 7506.50,
    "totalExpense": 1921.30,
    "list": [
      {
        "id": 11,
        "categoryId": 6,
        "categoryName": "休闲娱乐",
        "categoryIcon": "Film",
        "categoryColor": "#F59E0B",
        "type": "EXPENSE",
        "amount": 79.80,
        "transactionDate": "2026-12-09",
        "paymentMethod": "WECHAT",
        "remark": "周末电影票两张"
      }
    ]
  }
}
```

### 2. 新增收支账单

- **接口路径**：`POST /api/transactions`
- **前端封装**：`transactionApi.create(data)`

#### Request Body（`TransactionRequest`）

| 字段 | 类型 | 必填 | 校验规则与说明 |
| :--- | :--- | :--- | :--- |
| `categoryId` | `Long` | 是 | `@NotNull`；必须存在于 `fin_category` 表，且其 `type` 必须与本请求的 `type` 一致 |
| `type` | `string` | 是 | `@NotBlank`；仅允许 `INCOME` 或 `EXPENSE` |
| `amount` | `number` | 是 | `@NotNull`；最小 `0.01`，整数最多 10 位，小数最多 2 位 |
| `transactionDate` | `string` | 是 | `@NotNull`；格式 `yyyy-MM-dd` |
| `paymentMethod` | `string` | 否 | 仅允许 5 种支付方式枚举；未传时默认 `"WECHAT"` |
| `remark` | `string` | 否 | 最大长度 200 字符；未传时存 `""` |

#### 成功响应

```json
{
  "code": 200,
  "message": "记账成功",
  "data": null
}
```

### 3. 修改收支账单

- **接口路径**：`PUT /api/transactions/{id}`
- **前端封装**：`transactionApi.update(id, data)`
- **Path 参数**：`id`（`Long`，待修改账单主键 ID；不存在返回 `400 "账单记录不存在"`）
- **Request Body**：同新增接口 `TransactionRequest`
- **成功响应**：`{ "code": 200, "message": "账单修改成功", "data": null }`

### 4. 删除收支账单

- **接口路径**：`DELETE /api/transactions/{id}`
- **前端封装**：`transactionApi.remove(id)`
- **Path 参数**：`id`（`Long`，待删除账单主键 ID；不存在返回 `400 "账单记录不存在"`）
- **成功响应**：`{ "code": 200, "message": "账单已删除", "data": null }`

---

## 六、模块三：收支分类管理（`CategoryController`）

### 1. 查询分类列表

- **接口路径**：`GET /api/categories`
- **前端封装**：`categoryApi.list(type)`

#### Query 参数

| 参数名 | 类型 | 必填 | 说明 |
| :--- | :--- | :--- | :--- |
| `type` | `string` | 否 | 传 `EXPENSE` 只查支出分类，传 `INCOME` 只查收入分类，不传返回全部 |

#### 响应示例（`Result<List<CategoryVO>>`）

```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "name": "餐饮美食",
      "type": "EXPENSE",
      "icon": "Food",
      "color": "#F97316",
      "sortOrder": 1,
      "isDefault": true,
      "transactionCount": 5
    }
  ]
}
```

### 2. 新增自定义分类

- **接口路径**：`POST /api/categories`
- **前端封装**：`categoryApi.create(data)`

#### Request Body（`CategoryRequest`）

| 字段 | 类型 | 必填 | 校验规则与默认值 |
| :--- | :--- | :--- | :--- |
| `name` | `string` | 是 | `@NotBlank`，长度 `1~20`；同一 `type` 下不可重名（重名返回 `400`） |
| `type` | `string` | 是 | `@NotBlank`；仅允许 `INCOME` 或 `EXPENSE` |
| `icon` | `string` | 否 | Element Plus 图标名，未传默认 `"Wallet"` |
| `color` | `string` | 否 | 十六进制色值，未传默认 `"#409EFF"` |
| `sortOrder` | `Integer` | 否 | 显示排序号（升序），未传默认 `10` |

- **成功响应**：`{ "code": 200, "message": "新增分类成功", "data": null }`

### 3. 修改分类

- **接口路径**：`PUT /api/categories/{id}`
- **前端封装**：`categoryApi.update(id, data)`
- **Path 参数**：`id`（`Long`，待修改分类主键 ID；不存在返回 `400 "分类不存在"`）
- **Request Body**：同新增接口 `CategoryRequest`（改名时同类型查重自动排除自身 `id`）
- **成功响应**：`{ "code": 200, "message": "分类更新成功", "data": null }`

### 4. 删除分类

- **接口路径**：`DELETE /api/categories/{id}`
- **前端封装**：`categoryApi.remove(id)`
- **Path 参数**：`id`（`Long`，待删除分类主键 ID）
- **业务规则**：若该分类下存在关联账单（`transactionCount > 0`），禁止删除并返回 `400` 中文提示。
- **成功响应**：`{ "code": 200, "message": "分类删除成功", "data": null }`

---

## 七、后续升级预留约定（Spring Security + JWT 接入规划）

后续将系统从「单用户免登录」升级为「多用户认证版」时，按以下契约平滑扩展：

1. **认证请求头**：除登录（`POST /api/auth/login`）与注册（`POST /api/auth/register`）外，所有 `/api/**` 请求须在 Header 中携带：
   ```http
   Authorization: Bearer <jwt_token>
   ```
2. **新增状态码**：
   - `401`：未登录、Token 缺失或 Token 已过期（前端拦截器清除本地 Token 并跳转登录页）
   - `403`：已登录但无权访问目标资源（如角色权限不足）
3. **数据隔离约定**：账单与自定义分类接口无需前端手动传 `userId`，后端统一从 `SecurityContextHolder` 中提取当前登录用户 ID 完成数据隔离与防越权校验。
