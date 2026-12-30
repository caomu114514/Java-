package com.finance.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 全局统一 HTTP 响应结果包装类（标准 Result 风格）
 *
 * <p>【类定位与作用】：
 * 规范整个后端返回给前端的 JSON 格式。不管是查询数据、新增修改成功、还是发生异常报错，
 * 后端所有 Controller 接口一律返回固定结构的 {@code Result<T>} JSON：
 * {@code { "code": 状态码, "message": "提示文字", "data": 业务数据 VO }}。
 *
 * <p>【前后端联动关系】：
 * 1. 后端产生方：
 *    - 正常业务：由 {@link com.finance.controller.StatsController}、{@link com.finance.controller.TransactionController}、
 *      {@link com.finance.controller.CategoryController} 中的所有接口方法调用 {@link #success} 生成。
 *    - 异常报错：由 {@link GlobalExceptionHandler} 中的各个异常拦截方法调用 {@link #error} 生成。
 * 2. 前端消费方：
 *    - 前端 {@code frontend/src/utils/request.js} 的 Axios 响应拦截器会统一检查 {@code res.code === 200}：
 *      等于 200 则放行给具体 Vue 页面取 {@code res.data}；不等于 200 则自动用 {@code ElMessage.error(res.message)} 弹出错误提示。
 *
 * @param <T> 泛型参数，代表 {@code data} 字段里承载的具体视图数据类型（如 {@code DashboardStatsVO}、{@code PageVO<TransactionVO>}、{@code List<CategoryVO>} 或 {@code Void}）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {

    /**
     * 业务状态码：200 表示成功；400 表示客户端参数或业务规则不合法；500 表示服务器/数据库异常
     */
    private int code;

    /**
     * 给前端用户或开发者的提示信息（例如："操作成功"、"记账成功"、"该类型下已存在同名分类"）
     */
    private String message;

    /**
     * 实际返回给前端渲染的数据载荷（增删改操作不需要返回数据时为 null）
     */
    private T data;

    /**
     * 快速构建“查询成功”响应（默认提示语为“操作成功”）。
     *
     * <p>【被哪些方法调用】：
     * - {@link com.finance.controller.StatsController#dashboard}（返回统计看板总数据 {@code DashboardStatsVO}）
     * - {@link com.finance.controller.TransactionController#page}（返回分页视图 {@code PageVO<TransactionVO>}）
     * - {@link com.finance.controller.CategoryController#list}（返回分类列表 {@code List<CategoryVO>}）
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "操作成功", data);
    }

    /**
     * 快速构建“操作成功”响应（可自定义成功提示语，常用于新增、修改、删除接口）。
     *
     * <p>【被哪些方法调用】：
     * - {@link com.finance.controller.TransactionController#create} / {@code update} / {@code delete}
     * - {@link com.finance.controller.CategoryController#create} / {@code update} / {@code delete}
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(200, message, data);
    }

    /**
     * 快速构建“失败/异常”响应（data 固定为 null）。
     *
     * <p>【被哪些方法调用】：
     * 由全局异常处理器 {@link GlobalExceptionHandler} 中的各个 {@code handleXxx} 方法调用。
     */
    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }
}
