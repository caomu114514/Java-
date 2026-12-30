package com.finance.entity;

import lombok.Data;

/**
 * 系统用户数据库实体类（对应 MySQL 中的 {@code sys_user} 表）
 */
@Data
public class User {

    private Long id;

    private String username;

    private String password;

    private String nickname;
}
