package com.finance.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单个收支分类的汇总金额与占比视图对象（VO：View Object）
 *
 * <p>【类定位与作用】：
 * 用于承载统计汇总页（{@code DashboardView.vue}）中“支出分类统计汇总表”和“收入分类统计汇总表”里的每一行数据。
 * 数据库里没有单独的统计表，前 4 个字段由 SQL {@code GROUP BY} 聚合查出，第 5 个字段 {@code percentage} 由 Java 业务层计算填充。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. Java 分组统计生成：由 {@link com.finance.service.impl.StatsServiceImpl#getDashboardStats} 在 Java 循环中按分类 ID 归类累加出金额、笔数、排序及占比百分比 {@code percentage}。
 * 3. 打包与前端展示：放入 {@link DashboardStatsVO} 的 {@code expenseCategoryStats} 和 {@code incomeCategoryStats} 列表中，供前端 {@code DashboardView.vue} 的两个分类统计表格渲染。
 */
@Data
public class CategoryStatVO {

    /**
     * 分类 ID
     */
    private Long categoryId;

    /**
     * 分类名称（如："餐饮美食"）
     */
    private String categoryName;

    /**
     * 分类主题色（如："#F97316"，用于前端表格分类名左侧的小圆点颜色）
     */
    private String categoryColor;

    /**
     * 该分类在所选统计周期内的累计金额
     */
    private BigDecimal amount;

    /**
     * 该分类在所选统计周期内的记账笔数
     */
    private Long count;

    /**
     * 该分类金额占当期总支出（或总收入）的百分比数值（如 25.50 代表 25.50%）
     */
    private BigDecimal percentage;
}
