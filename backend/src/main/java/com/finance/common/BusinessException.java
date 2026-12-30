package com.finance.common;

/**
 * 自定义业务规则异常类
 *
 * <p>【类定位与作用】：
 * 继承自 {@link RuntimeException}（运行时异常）。当用户的操作违反了系统的业务规则时
 * （例如：新增了重名的分类、试图删除已经关联了账单的分类、选择了支出分类却提交了收入账单、查询开始日期晚于结束日期等），
 * 在 {@code Service} 层直接 {@code throw new BusinessException("中文错误提示")} 即可立即中断当前方法执行。
 *
 * <p>【上下游关联方法】：
 * 1. 抛出方（谁会 throw 它）：
 *    - {@link com.finance.service.impl.CategoryServiceImpl#createCategory}（同名分类拦截）
 *    - {@link com.finance.service.impl.CategoryServiceImpl#updateCategory}（分类不存在、同名分类拦截）
 *    - {@link com.finance.service.impl.CategoryServiceImpl#deleteCategory}（分类不存在、分类下已有账单禁止删除）
 *    - {@link com.finance.service.impl.TransactionServiceImpl#pageTransactions}（日期范围颠倒、金额区间颠倒拦截）
 *    - {@link com.finance.service.impl.TransactionServiceImpl#updateTransaction} / {@code deleteTransaction}（账单不存在）
 *    - {@link com.finance.service.impl.TransactionServiceImpl} 内部 {@code validateCategoryAndType}（分类不存在或收支类型不匹配）
 * 2. 捕获处理方（谁来接住它）：
 *    - 由 {@link GlobalExceptionHandler#handleBusinessException(BusinessException)} 自动全局捕获，
 *      并转换成 {@code { "code": 400, "message": "具体提示语", "data": null }} 返回给前端弹窗展示。
 */
public class BusinessException extends RuntimeException {

    /**
     * 构造一个携带中文提示信息的业务异常。
     *
     * @param message 要展示给前端用户的具体错误原因
     */
    public BusinessException(String message) {
        super(message);
    }
}
