package com.finance.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户与账单关联数据库实体类（对应 MySQL 中的 {@code fin_user_transaction} 表）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserTransaction {

    private Long id;

    private Long userId;

    private Long transactionId;
}
