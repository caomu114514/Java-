package com.finance.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 新增 / 编辑收支账单的前端请求入参对象（DTO）
 *
 * <p>【类定位与作用】：
 * 专门用于接收前端全局“记一笔”/“编辑账单”弹窗组件（{@code QuickRecordDialog.vue}）提交的 JSON 请求体，
 * 并利用注解自动校验金额大于 0、小数不超过两位、分类和日期必填、类型与支付方式合法。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. 前端发送方：{@code QuickRecordDialog.vue} 的 {@code handleSubmit()} -> {@code finance.js} 的 {@code transactionApi.create / update}。
 * 2. 控制器接收方：{@link com.finance.controller.TransactionController#create} 和 {@link com.finance.controller.TransactionController#update}。
 * 3. 业务处理方：{@link com.finance.service.impl.TransactionServiceImpl#createTransaction} 和 {@code updateTransaction}，
 *    校验分类归属后将其转换为 {@link com.finance.entity.TransactionRecord} 存入数据库。
 */
@Data
public class TransactionRequest {

    /**
     * 所选收支分类的主键 ID（必填）
     */
    @NotNull(message = "请选择收支分类")
    private Long categoryId;

    /**
     * 收支类型：必填，仅允许 "INCOME"（收入）或 "EXPENSE"（支出）
     */
    @NotBlank(message = "收支类型不能为空")
    @Pattern(regexp = "^(INCOME|EXPENSE)$", message = "收支类型只能为 INCOME 或 EXPENSE")
    private String type;

    /**
     * 账单金额：必填，最小 0.01 元，整数部分最多 10 位、小数部分最多 2 位
     */
    @NotNull(message = "请输入金额")
    @DecimalMin(value = "0.01", message = "金额必须大于 0")
    @Digits(integer = 10, fraction = 2, message = "金额最多保留两位小数")
    private BigDecimal amount;

    /**
     * 记账日期：必填，按 "yyyy-MM-dd" 格式将前端字符串反序列化为 Java LocalDate
     */
    @NotNull(message = "请选择记账日期")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate transactionDate;

    /**
     * 支付/收款方式：限制在系统支持的 5 种枚举值之内（若不传则 Service 层默认赋为 WECHAT）
     */
    @Pattern(regexp = "^(WECHAT|ALIPAY|BANK_CARD|CASH|OTHER)$", message = "不支持的支付方式")
    private String paymentMethod;

    /**
     * 账单备注（选填，最长不超过 200 个字符）
     */
    @Size(max = 200, message = "备注长度不能超过 200 个字符")
    private String remark;
}
