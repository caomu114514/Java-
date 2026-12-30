package com.finance.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 单条收支账单明细展示视图对象（VO）
 *
 * <p>【类定位与作用】：
 * 数据库账单表 {@code fin_transaction} 里只存了数字外键 {@code category_id}，但前端页面展示账单时，
 * 需要显示分类的中文名称（如“餐饮美食”）、图标和颜色圆点。
 * 本类用于承载 {@code fin_transaction LEFT JOIN fin_category} 两表关联查询后的完整账单展示信息。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. SQL 查询生成（{@link com.finance.mapper.TransactionRecordMapper} 中的 2 个连表查询方法）：
 *    - {@code selectAllWithCategory()}：供 {@link com.finance.service.impl.TransactionServiceImpl#pageTransactions} 在 Java 中做多条件筛选与分页；
 *    - {@code selectByDateRange(startDate, endDate)}：供 {@link com.finance.service.impl.StatsServiceImpl#getDashboardStats} 在 Java 中做统计汇总、TOP 5 排行与最近动态截取。
 * 2. 前端消费方：
 *    - {@code TransactionView.vue}（渲染账单主表格，以及点击“编辑”时回填给 {@code QuickRecordDialog.vue}）；
 *    - {@code DashboardView.vue}（渲染底部左右两栏的 TOP 5 排行与最近动态）。
 */
@Data
public class TransactionVO {

    /**
     * 账单主键 ID
     */
    private Long id;

    /**
     * 关联的分类 ID（编辑账单回填下拉框时使用）
     */
    private Long categoryId;

    /**
     * 关联查出的分类中文名称（来自 fin_category.name）
     */
    private String categoryName;

    /**
     * 关联查出的分类图标名称（来自 fin_category.icon）
     */
    private String categoryIcon;

    /**
     * 关联查出的分类主题色（来自 fin_category.color）
     */
    private String categoryColor;

    /**
     * 收支类型（EXPENSE 支出 / INCOME 收入）
     */
    private String type;

    /**
     * 账单金额（元）
     */
    private BigDecimal amount;

    /**
     * 记账发生日期（序列化为 "yyyy-MM-dd" 字符串返回给前端）
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate transactionDate;

    /**
     * 支付/收款方式代码（前端通过 constants.js 中的 PAYMENT_MAP 映射为“微信支付”、“支付宝”等中文标签）
     */
    private String paymentMethod;

    /**
     * 账单备注说明
     */
    private String remark;
}
