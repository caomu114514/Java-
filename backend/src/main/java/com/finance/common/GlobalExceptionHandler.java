package com.finance.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常统一处理器
 *
 * <p>【类定位与作用】：
 * 使用 {@code @RestControllerAdvice} 注解，相当于套在所有 {@code Controller} 外面的一层“安全防护网”。
 * 一旦任何一个 Controller 或 Service、Mapper 抛出异常，Spring MVC 不会把难看的英文 500 错误堆栈直接丢给前端，
 * 而是按异常类型匹配到本类对应的 {@code @ExceptionHandler} 方法，统一包装成 {@link Result} JSON 返回给前端弹窗提示。
 *
 * <p>【关联类】：
 * 守护所有控制器（{@link com.finance.controller.StatsController}、{@link com.finance.controller.TransactionController}、
 * {@link com.finance.controller.CategoryController}），返回的数据统一由前端 {@code frontend/src/utils/request.js} 拦截并调用 {@code ElMessage.error()} 显示。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 1. 处理业务逻辑异常（{@link BusinessException}）。
     *
     * <p>【触发场景】：Service 层主动 {@code throw new BusinessException("...")} 时触发。
     * <p>【作用】：提取异常中的中文业务提示语，以 400 状态码返回给前端。
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException ex) {
        return Result.error(400, ex.getMessage());
    }

    /**
     * 2. 处理 POST / PUT 请求中 JSON 请求体（{@code @Valid @RequestBody}）参数校验失败异常。
     *
     * <p>【触发场景】：
     * 当调用 {@link com.finance.controller.TransactionController#create} 或 {@link com.finance.controller.CategoryController#create} 等接口时，
     * 如果前端传来的 JSON 不满足 {@link com.finance.dto.TransactionRequest} 或 {@link com.finance.dto.CategoryRequest} 上的
     * {@code @NotNull}、{@code @NotBlank}、{@code @DecimalMin}、{@code @Pattern} 等校验注解，Spring 会抛出此异常。
     * <p>【作用】：自动提取 DTO 字段注解上写的 {@code message = "..."} 中文提示返回给前端。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValidationException(MethodArgumentNotValidException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : "请求参数校验失败";
        return Result.error(400, msg);
    }

    /**
     * 3. 处理 GET 请求中 URL 查询参数绑定失败异常（例如把字母传给了数字/日期字段）。
     *
     * <p>【触发场景】：如调用 {@link com.finance.controller.TransactionController#page(com.finance.dto.TransactionQuery)} 时，
     * URL 中的 {@code startDate} 格式不是 {@code yyyy-MM-dd} 或 {@code minAmount} 不是合法数字。
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldError();
        String msg = fieldError != null ? fieldError.getDefaultMessage() : "查询参数格式不正确";
        return Result.error(400, msg);
    }

    /**
     * 4. 处理单参数约束校验失败异常。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException ex) {
        return Result.error(400, ex.getMessage());
    }

    /**
     * 5. 处理 JSON 反序列化格式错误异常。
     *
     * <p>【触发场景】：前端发送的 JSON 格式损坏，或者日期字符串无法解析为 {@code LocalDate}、金额无法解析为 {@code BigDecimal}。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException ex) {
        return Result.error(400, "请求体数据格式不正确，请检查日期或金额格式");
    }

    /**
     * 6. 处理 Spring / MyBatis 数据库访问异常（{@link DataAccessException}）。
     *
     * <p>【触发场景】：MySQL 没启动、{@code application.yml} 密码配错、没运行 {@code sql/init.sql} 建库脚本、或 SQL 执行出错。
     * <p>【作用】：在 IDEA 控制台打印完整错误日志便于排查，同时根据底层 MySQL 英文报错关键词翻译成一目了然的中文排查建议返回给前端。
     */
    @ExceptionHandler(DataAccessException.class)
    public Result<Void> handleDataAccessException(DataAccessException ex) {
        log.error("数据库访问异常", ex);
        String raw = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        if (raw != null) {
            if (raw.contains("Access denied")) {
                return Result.error(500, "数据库连接失败：MySQL 账号或密码错误，请修改 application.yml 中的 username / password");
            }
            if (raw.contains("Unknown database")) {
                return Result.error(500, "数据库 personal_finance 不存在，请先在 MySQL 中运行 sql/init.sql 初始化脚本");
            }
            if (raw.contains("Communications link failure") || raw.contains("Connection refused")) {
                return Result.error(500, "无法连接 MySQL 服务，请确认本机 MySQL 已启动且端口为 3306");
            }
            if (raw.contains("doesn't exist") || raw.contains("Unknown column") || raw.contains("doesn't have a default value")) {
                return Result.error(500, "数据库表结构未更新，请重新执行最新的 sql/init.sql 脚本");
            }
        }
        return Result.error(500, "数据库操作异常：" + raw);
    }

    /**
     * 7. 兜底异常处理：捕获上面未单独列出的所有其他未知 {@link Exception}。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception ex) {
        log.error("服务器内部异常", ex);
        return Result.error(500, "服务器内部异常：" + ex.getMessage());
    }
}
