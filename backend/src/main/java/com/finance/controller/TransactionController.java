package com.finance.controller;

import com.finance.common.Result;
import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.service.TransactionService;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 收支账单明细 REST 接口控制器（Controller 控制层）
 *
 * <p>【类定位与作用】：
 * 统一暴露以 {@code /api/transactions} 开头的 HTTP 接口，提供账单记录的多条件组合筛选分页查询、新增记账、修改账单和删除账单能力。
 *
 * <p>【上下游关联总览】：
 * - 上游前端调用方：{@code frontend/src/api/finance.js} 中的 {@code transactionApi} 对象
 *   （服务于账单明细页 {@code TransactionView.vue} 和全局记账弹窗组件 {@code QuickRecordDialog.vue}）。
 * - 下游业务层：{@link TransactionService}（实现类为 {@link com.finance.service.impl.TransactionServiceImpl}）。
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /**
     * 1. 多条件组合筛选分页查询账单列表接口：{@code GET /api/transactions}。
     *
     * <p>【参数绑定说明】：
     * 方法参数直接接收 {@link TransactionQuery} 对象（不加 {@code @RequestBody}），Spring MVC 会自动将 GET 请求 URL
     * 查询串里的 {@code pageNum}、{@code pageSize}、{@code type}、{@code categoryId}、{@code startDate}、{@code endDate}、
     * {@code minAmount}、{@code maxAmount}、{@code keyword} 等同名参数注入到 {@code query} 对象中。
     *
     * <p>【前后端调用链】：
     * 前端 {@code TransactionView.vue} 的 {@code fetchTransactions()} -> {@code transactionApi.page(params)}
     * -> 本方法 -> {@link TransactionService#pageTransactions(TransactionQuery)}。
     */
    @GetMapping
    public Result<PageVO<TransactionVO>> page(TransactionQuery query) {
        return Result.success(transactionService.pageTransactions(query));
    }

    /**
     * 2. 新增记账接口：{@code POST /api/transactions}。
     *
     * <p>【前后端调用链】：
     * 前端顶栏或明细页唤起 {@code QuickRecordDialog.vue} 点击“确认记账” -> {@code transactionApi.create(payload)}
     * -> 本方法（{@code @Valid} 自动校验金额、日期、分类等必填项） -> {@link TransactionService#createTransaction(TransactionRequest)}。
     */
    @PostMapping
    public Result<Void> create(@Valid @RequestBody TransactionRequest request) {
        transactionService.createTransaction(request);
        return Result.success("记账成功", null);
    }

    /**
     * 3. 修改账单接口：{@code PUT /api/transactions/{id}}。
     *
     * <p>【前后端调用链】：
     * 前端 {@code TransactionView.vue} 点击某行“编辑”唤起 {@code QuickRecordDialog.vue} 保存修改
     * -> {@code transactionApi.update(id, payload)} -> 本方法 -> {@link TransactionService#updateTransaction(Long, TransactionRequest)}。
     */
    @PutMapping("/{id}")
    public Result<Void> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody TransactionRequest request) {
        transactionService.updateTransaction(id, request);
        return Result.success("账单修改成功", null);
    }

    /**
     * 4. 删除账单接口：{@code DELETE /api/transactions/{id}}。
     *
     * <p>【前后端调用链】：
     * 前端 {@code TransactionView.vue} 点击某行“删除”并确认 -> {@code transactionApi.remove(id)}
     * -> 本方法 -> {@link TransactionService#deleteTransaction(Long)}。
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        transactionService.deleteTransaction(id);
        return Result.success("账单已删除", null);
    }
}
