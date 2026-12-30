package com.finance.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 账单明细多条件组合筛选与分页查询参数对象（DTO）
 *
 * <p>【类定位与作用】：
 * 用于接收前端“收支账单明细”页面（{@code TransactionView.vue}）发起 {@code GET /api/transactions?...} 请求时，
 * URL 问号后面携带的所有可选筛选条件和分页参数（Spring MVC 会自动把 URL 同名参数绑定到本类属性上）。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. 前端发送方：{@code TransactionView.vue} 的 {@code fetchTransactions()} -> {@code transactionApi.page(params)}。
 * 2. 控制器接收方：{@link com.finance.controller.TransactionController#page(TransactionQuery)}。
 * 3. 业务层消费方：
 *    - {@link com.finance.service.impl.TransactionServiceImpl#pageTransactions(TransactionQuery)} 在 Java 代码 {@code matchesQuery} 中逐字段判断这些筛选条件并完成分页截取。
 */
@Data
public class TransactionQuery {

    /**
     * 当前请求的页码（默认第 1 页）
     */
    private int pageNum = 1;

    /**
     * 每页显示的记录条数（默认每页 10 条）
     */
    private int pageSize = 10;

    /**
     * 按收支类型筛选（可选："EXPENSE" 或 "INCOME"；为空表示查全部类型）
     */
    private String type;

    /**
     * 按具体收支分类 ID 筛选（可选；为 null 表示查全部分类）
     */
    private Long categoryId;

    /**
     * 按支付/收款方式筛选（可选：WECHAT / ALIPAY / BANK_CARD / CASH / OTHER）
     */
    private String paymentMethod;

    /**
     * 关键词模糊检索（可选；同时匹配账单备注 t.remark 或分类名称 c.name）
     */
    private String keyword;

    /**
     * 筛选起始日期（包含当天，@DateTimeFormat 负责把 URL 中的 "2026-12-01" 转为 LocalDate）
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /**
     * 筛选结束日期（包含当天）
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    /**
     * 最低金额下限（包含该金额）
     */
    private BigDecimal minAmount;

    /**
     * 最高金额上限（包含该金额）
     */
    private BigDecimal maxAmount;
}
