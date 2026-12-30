package com.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增 / 编辑收支分类的前端请求入参对象（DTO：Data Transfer Object）
 *
 * <p>【类定位与作用】：
 * 专门用于接收前端在“收支分类管理”弹窗（{@code CategoryView.vue}）中提交的表单 JSON 数据，
 * 并通过 {@code jakarta.validation} 注解在进入业务逻辑前自动完成合法性校验。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. 前端发送方：{@code CategoryView.vue} 的 {@code handleSave()} -> {@code finance.js} 的 {@code categoryApi.create / update}。
 * 2. 控制器接收方：{@link com.finance.controller.CategoryController#create} 和 {@link com.finance.controller.CategoryController#update}
 *    （方法参数上标有 {@code @Valid @RequestBody}，触发本类中的校验注解；若校验不通过则交由 {@link com.finance.common.GlobalExceptionHandler#handleValidationException} 返回 400 提示）。
 * 3. 业务处理方：传入 {@link com.finance.service.impl.CategoryServiceImpl#createCategory} 和 {@code updateCategory}。
 */
@Data
public class CategoryRequest {

    /**
     * 分类名称：必填（@NotBlank 拦截 null 和纯空格），且最长不超过 20 个字符
     */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 20, message = "分类名称不能超过 20 个字符")
    private String name;

    /**
     * 收支类型：必填，且正则限制只能是 INCOME（收入）或 EXPENSE（支出）
     */
    @NotBlank(message = "收支类型不能为空")
    @Pattern(regexp = "^(INCOME|EXPENSE)$", message = "收支类型只能为 INCOME 或 EXPENSE")
    private String type;

    /**
     * 图标名称（可选，若前端未传，Service 层默认兜底为 "Wallet"）
     */
    private String icon;

    /**
     * 分类主题颜色（可选，若前端未传，Service 层默认兜底为 "#409EFF"）
     */
    private String color;

    /**
     * 显示排序权重（可选，若前端未传，Service 层默认兜底为 10）
     */
    private Integer sortOrder;
}
