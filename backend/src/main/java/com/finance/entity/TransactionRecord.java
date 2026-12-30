package com.finance.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 收支账单记录数据库实体类（对应 MySQL 中的 {@code fin_transaction} 表）
 *
 * <p>【类定位与作用】：
 * 位于 {@code entity} 包，与数据库账单表 {@code fin_transaction} 的列一一对应（只存外键 {@code categoryId}，不存分类名）。
 * 主要用于单条账单的新增入库、按 ID 查询原记录以及修改更新入库。
 * （注：前端列表展示时需要同时带出分类名称、图标和颜色，因此查询列表时返回的是 {@link com.finance.vo.TransactionVO} 而非本类）。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. {@link com.finance.mapper.TransactionRecordMapper}：
 *    - {@code findById(id)} 查询单条原始账单返回本类；
 *    - {@code insert(TransactionRecord)}、{@code update(TransactionRecord)} 接收本类对象写入数据库。
 * 2. {@link com.finance.service.impl.TransactionServiceImpl}：
 *    - {@code createTransaction} 和 {@code updateTransaction} 将前端提交的 {@link com.finance.dto.TransactionRequest} 转换为本类对象后落库。
 */
@Data
public class TransactionRecord {

    /**
     * 账单主键 ID（对应表字段 id，数据库自增）
     */
    private Long id;

    /**
     * 关联的收支分类 ID（对应表字段 category_id，外键指向 fin_category.id）
     */
    private Long categoryId;

    /**
     * 收支类型（对应表字段 type："EXPENSE" 支出 / "INCOME" 收入）
     */
    private String type;

    /**
     * 账单金额，单位：元（对应表字段 amount，使用 BigDecimal 保证财务金额计算绝对精确，不丢失浮点数精度）
     */
    private BigDecimal amount;

    /**
     * 记账发生日期（对应表字段 transaction_date，精确到年月日）
     */
    private LocalDate transactionDate;

    /**
     * 支付或收款方式代码（对应表字段 payment_method：WECHAT / ALIPAY / BANK_CARD / CASH / OTHER）
     */
    private String paymentMethod;

    /**
     * 账单备注说明（对应表字段 remark，未填写时存空字符串 ""）
     */
    private String remark;
}
