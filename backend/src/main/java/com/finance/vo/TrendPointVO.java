package com.finance.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 当月分日收支汇总明细行视图对象（VO）
 *
 * <p>【类定位与作用】：
 * 用于承载统计汇总页（{@code DashboardView.vue}）中间“当月分日收支汇总表”中的每一行数据。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. Java 分组计算生成：
 *    由 {@link com.finance.service.impl.StatsServiceImpl#getDashboardStats} 在 Java 中使用 {@code TreeMap} 按日期（"yyyy-MM-dd"）自动归类累加出 {@code income}、{@code expense} 与 {@code balance}。
 * 2. 组装与消费：存入 {@link DashboardStatsVO#getTrendList()} 返回给前端 {@code DashboardView.vue} 表格直接渲染。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendPointVO {

    /**
     * 记账日期字符串（格式为 "yyyy-MM-dd"，如 "2026-12-15"）
     */
    private String period;

    /**
     * 该日期（或该月份）的收入合计金额
     */
    private BigDecimal income;

    /**
     * 该日期（或该月份）的支出合计金额
     */
    private BigDecimal expense;

    /**
     * 该日期（或该月份）的净结余金额（等于 income - expense）
     */
    private BigDecimal balance;
}
