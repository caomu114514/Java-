package com.finance.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 账单分页列表与筛选收支汇总视图对象（PageVO）
 *
 * <p>【类定位与命名说明】：
 * 本类属于返回给前端页面渲染的数据视图对象（VO），承载在统一响应壳 {@link com.finance.common.Result} 的 {@code data} 字段内部
 * （即返回类型为 {@code Result<PageVO<TransactionVO>>}），与 {@code TransactionVO}、{@code CategoryVO}、{@code DashboardStatsVO} 保持统一的 {@code *VO} 命名规范。
 *
 * <p>【上下游关联方法】：
 * 1. 创建与填充方：{@link com.finance.service.impl.TransactionServiceImpl#pageTransactions}
 * 2. 接口返回方：{@link com.finance.controller.TransactionController#page}（包装在 {@code Result<PageVO<TransactionVO>>} 中）
 * 3. 前端接收方：{@code frontend/src/views/TransactionView.vue} 中的 {@code fetchTransactions()}，将返回值赋给 {@code pageData}。
 *
 * @param <T> 当前页列表中单条元素的视图类型，本项目中为 {@link TransactionVO}
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageVO<T> {

    /**
     * 符合当前筛选条件的总记录条数（用于前端 el-pagination 计算总页数）
     */
    private long total;

    /**
     * 当前页码（从 1 开始）
     */
    private int pageNum;

    /**
     * 每页展示条数（如 10、20、50）
     */
    private int pageSize;

    /**
     * 当前筛选条件下所有匹配账单的“筛选总收入金额”
     */
    private BigDecimal totalIncome;

    /**
     * 当前筛选条件下所有匹配账单的“筛选总支出金额”
     */
    private BigDecimal totalExpense;

    /**
     * 当前页的具体数据列表（最多 pageSize 条记录）
     */
    private List<T> list;
}
