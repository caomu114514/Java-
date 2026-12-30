package com.finance.vo;

import lombok.Data;

/**
 * 收支分类列表展示视图对象（VO）
 *
 * <p>【类定位与作用】：
 * 比数据库实体类 {@link com.finance.entity.Category} 多了一个 {@code transactionCount}（该分类已关联的账单笔数）字段。
 * 用于前端“收支分类管理”页（{@code CategoryView.vue}）展示每张分类卡片上的“已关联 X 笔账单”，
 * 同时也供记账弹窗（{@code QuickRecordDialog.vue}）和明细筛选下拉框（{@code TransactionView.vue}）加载分类选项。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. 数据生成与填充：{@link com.finance.mapper.CategoryMapper#selectAll()} 查出基础分类列表，随后由 {@link com.finance.service.impl.CategoryServiceImpl#listCategories(String)} 在 Java 中过滤类型并查询填充 {@code transactionCount}。
 * 2. 业务与接口透传：{@link com.finance.service.impl.CategoryServiceImpl#listCategories} -> {@link com.finance.controller.CategoryController#list}。
 * 3. 前端消费方：{@code CategoryView.vue}、{@code TransactionView.vue}、{@code QuickRecordDialog.vue} 调用 {@code categoryApi.list()} 获取。
 */
@Data
public class CategoryVO {

    /**
     * 分类主键 ID
     */
    private Long id;

    /**
     * 所属用户 ID（0 为系统公共分类，大于 0 为用户自定义私有分类）
     */
    private Long userId;

    /**
     * 分类名称
     */
    private String name;

    /**
     * 收支类型（EXPENSE 支出 / INCOME 收入）
     */
    private String type;

    /**
     * 分类图标名称
     */
    private String icon;

    /**
     * 分类代表颜色
     */
    private String color;

    /**
     * 显示排序号
     */
    private Integer sortOrder;

    /**
     * 是否为系统默认预置分类（前端据此显示“系统默认”或“自定义”标签）
     */
    private Boolean isDefault;

    /**
     * 该分类下已关联的账单总笔数（前端在点击删除按钮时据此判断是否提示“需先转移账单才能删除”）
     */
    private Long transactionCount;
}
