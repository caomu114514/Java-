package com.finance.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收支分类数据库实体类（对应 MySQL 中的 {@code fin_category} 表）
 *
 * <p>【类定位与作用】：
 * 位于 {@code entity} 包，属性与数据库表 {@code fin_category} 的核心列一一对应，用于单表数据的读取、新增和修改入库。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. {@link com.finance.mapper.CategoryMapper}：
 *    - {@code findById(id)}、{@code findByNameAndType(type, name)} 查询结果直接映射为本类对象；
 *    - {@code insert(Category)}、{@code update(Category)} 接收本类对象把属性写入数据库。
 * 2. {@link com.finance.service.impl.CategoryServiceImpl}：
 *    - 在新增/修改分类时把前端传来的 {@link com.finance.dto.CategoryRequest} 组装成本类对象交给 Mapper 入库。
 * 3. {@link com.finance.service.impl.TransactionServiceImpl}：
 *    - 在新增/修改账单时调用 {@code categoryMapper.findById} 获取本类对象，校验分类是否存在及收支类型是否匹配。
 */
@Data // Lombok 自动生成所有字段的 Getter、Setter、toString、equals、hashCode 方法
@NoArgsConstructor // Lombok 自动生成无参构造方法（MyBatis 反射创建对象必需）
@AllArgsConstructor // Lombok 自动生成全参构造方法
public class Category {

    /**
     * 分类主键 ID（对应表字段 id，数据库自增；新增入库后由 MyBatis @Options 自动回填）
     */
    private Long id;

    /**
     * 所属用户 ID（0 表示系统公共默认分类，大于 0 表示该用户的私有自定义分类）
     */
    private Long userId;

    /**
     * 分类名称（对应表字段 name，例如："餐饮美食"、"工资薪金"）
     */
    private String name;

    /**
     * 收支类型（对应表字段 type，取值固定为 "EXPENSE" 支出 或 "INCOME" 收入）
     */
    private String type;

    /**
     * 前端 Element Plus 图标组件名称（对应表字段 icon，例如："Food"、"Wallet"）
     */
    private String icon;

    /**
     * 分类代表颜色十六进制值（对应表字段 color，例如："#F97316"）
     */
    private String color;

    /**
     * 显示排序号（对应表字段 sort_order，数字越小在前端排列越靠前）
     */
    private Integer sortOrder;

    /**
     * 是否为系统初始化默认分类（对应表字段 is_default：true 表示 init.sql 预置分类，false 表示用户自定义新增分类）
     */
    private Boolean isDefault;
}
