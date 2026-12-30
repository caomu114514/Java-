package com.finance.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 统计汇总首页（看板）全量响应数据总包装视图对象（VO）
 *
 * <p>【类定位与作用】：
 * 前端打开首页“收支统计汇总”（{@code DashboardView.vue}）时，页面包含顶部 4 张核心财务卡片、
 * 左右两张分类占比汇总表、中间的分日/分月收支汇总表，以及底部的最近收支动态。
 * 为了减少前端发请求的次数，后端通过本类把上述所有模块的数据一次性打包返回，前端调一次接口即可渲染整页。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. 组装生成方：{@link com.finance.service.impl.StatsServiceImpl#getDashboardStats(Integer, Integer)}。
 * 2. 接口返回方：{@link com.finance.controller.StatsController#dashboard(Integer, Integer)}。
 * 3. 前端消费方：{@code frontend/src/views/DashboardView.vue} 中的 {@code fetchDashboard()} 将本对象赋给响应式变量 {@code stats}。
 */
@Data
public class DashboardStatsVO {

    /**
     * 当前统计月份的中文标题（例如："2026年12月"，用于页面左上角标题显示）
     */
    private String periodLabel;

    /**
     * 所选周期内的总收入金额
     */
    private BigDecimal totalIncome;

    /**
     * 所选周期内的总支出金额
     */
    private BigDecimal totalExpense;

    /**
     * 所选周期内的净结余金额（totalIncome - totalExpense）
     */
    private BigDecimal balance;

    /**
     * 所选周期内的记账总笔数（incomeCount + expenseCount）
     */
    private long transactionCount;

    /**
     * 所选周期内的收入记账笔数
     */
    private long incomeCount;

    /**
     * 所选周期内的支出记账笔数
     */
    private long expenseCount;

    /**
     * 分日（按月模式）或分月（按年模式）的收支汇总列表
     */
    private List<TrendPointVO> trendList;

    /**
     * 支出分类统计汇总及占比列表（按金额从高到低排列）
     */
    private List<CategoryStatVO> expenseCategoryStats;

    /**
     * 收入分类统计汇总及占比列表（按金额从高到低排列）
     */
    private List<CategoryStatVO> incomeCategoryStats;

    /**
     * 本期最近发生的 6 笔收支流水动态
     */
    private List<TransactionVO> recentTransactions;
}
