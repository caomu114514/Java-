package com.finance.service.impl;

import com.finance.common.BusinessException;
import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.entity.Category;
import com.finance.entity.TransactionRecord;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.service.TransactionService;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 收支账单明细业务逻辑实现类（全 Java 条件筛选与汇总分页版）
 *
 * <p>【类定位与作用】：
 * 数据库 Mapper 只负责通过一条简单的 {@code SELECT ... LEFT JOIN} 取出账单列表，
 * 原先写在 MySQL 里的动态 {@code <where><if>} 多条件筛选、{@code CASE WHEN} 收支分类汇总以及 {@code LIMIT} 分页截取，
 * 现已全部移入本类的 Java 代码（{@link #pageTransactions} 和 {@link #matchesQuery}）中实现，逻辑直观清晰、易于调试和讲解。
 *
 * <p>【关联类总览】：
 * - 上游控制器：{@link com.finance.controller.TransactionController}
 * - 下游 Mapper 1：{@link TransactionRecordMapper}（基础增删改查 SQL）
 * - 下游 Mapper 2：{@link CategoryMapper}（新增/修改账单时校验分类是否存在及类型是否匹配）
 */
@Service
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRecordMapper transactionMapper;
    private final CategoryMapper categoryMapper;

    public TransactionServiceImpl(TransactionRecordMapper transactionMapper, CategoryMapper categoryMapper) {
        this.transactionMapper = transactionMapper;
        this.categoryMapper = categoryMapper;
    }

    /**
     * 在 Java 代码中完成多条件筛选、筛选结果总收支累加与列表分页截取。
     *
     * <p>【执行步骤详解】：
     * 1. 上游入口：{@link com.finance.controller.TransactionController#page(TransactionQuery)}。
     * 2. 参数合理性校验：检查起止日期是否颠倒、最低最高金额是否颠倒。
     * 3. 简单查询取数：调用 {@link TransactionRecordMapper#selectAllWithCategory()} 查出按日期倒序排好的全部账单列表。
     * 4. Java 循环筛选与金额累加：
     *    遍历每条账单，调用本类私有方法 {@link #matchesQuery(TransactionVO, TransactionQuery)} 逐项判断筛选条件；
     *    符合条件的放入 {@code filteredList}，同时用 {@code if ("INCOME".equals(...))} 在 Java 中累加筛选总收入 {@code totalIncome} 和筛选总支出 {@code totalExpense}。
     * 5. Java 列表分页截取：利用 {@code List.subList(fromIndex, toIndex)} 切出当前页要显示的记录，封装进 {@link PageVO} 返回。
     */
    @Override
    public PageVO<TransactionVO> pageTransactions(TransactionQuery query) {
        if (query.getStartDate() != null && query.getEndDate() != null
                && query.getStartDate().isAfter(query.getEndDate())) {
            throw new BusinessException("开始日期不能晚于结束日期");
        }
        if (query.getMinAmount() != null && query.getMaxAmount() != null
                && query.getMinAmount().compareTo(query.getMaxAmount()) > 0) {
            throw new BusinessException("最低金额不能大于最高金额");
        }

        // 1. 调用极简 SQL 查出所有账单（已关联分类名并按日期倒序）
        List<TransactionVO> allRecords = transactionMapper.selectAllWithCategory();

        // 2. 在 Java 中完成多条件 if 过滤，并同时累加符合条件的收入总额与支出总额
        List<TransactionVO> filteredList = new ArrayList<>();
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;

        for (TransactionVO tx : allRecords) {
            if (!matchesQuery(tx, query)) {
                continue;
            }
            filteredList.add(tx);
            BigDecimal amount = tx.getAmount() != null ? tx.getAmount() : BigDecimal.ZERO;
            if ("INCOME".equals(tx.getType())) {
                totalIncome = totalIncome.add(amount);
            } else {
                totalExpense = totalExpense.add(amount);
            }
        }

        // 3. 在 Java 中使用 subList 截取当前请求页的数据（替代 SQL 中的 LIMIT 分页）
        int safePageNum = Math.max(query.getPageNum(), 1);
        int safePageSize = Math.min(Math.max(query.getPageSize(), 1), 100);
        int total = filteredList.size();
        int fromIndex = Math.min((safePageNum - 1) * safePageSize, total);
        int toIndex = Math.min(fromIndex + safePageSize, total);
        List<TransactionVO> pageList = new ArrayList<>(filteredList.subList(fromIndex, toIndex));

        return new PageVO<>(total, safePageNum, safePageSize, totalIncome, totalExpense, pageList);
    }

    /**
     * 核心 Java 筛选判断方法：判断单条账单 {@code tx} 是否满足前端传入的所有非空查询条件 {@code q}。
     * （完全替代原先写在 MySQL Mapper 里的 {@code <script><where><if>} 动态 SQL 判断）。
     *
     * @param tx 单条账单记录
     * @param q  前端传入的多条件筛选对象
     * @return 全部条件都满足返回 true；任意一项不满足立即返回 false
     */
    private boolean matchesQuery(TransactionVO tx, TransactionQuery q) {
        if (q == null) {
            return true;
        }
        // 1. 按收支类型判断（EXPENSE / INCOME）
        if (hasText(q.getType()) && !q.getType().trim().equals(tx.getType())) {
            return false;
        }
        // 2. 按收支分类 ID 判断
        if (q.getCategoryId() != null && !q.getCategoryId().equals(tx.getCategoryId())) {
            return false;
        }
        // 3. 按支付方式判断
        if (hasText(q.getPaymentMethod()) && !q.getPaymentMethod().trim().equals(tx.getPaymentMethod())) {
            return false;
        }
        // 4. 按起始日期判断（记账日期早于 startDate 则排除）
        if (q.getStartDate() != null && tx.getTransactionDate() != null
                && tx.getTransactionDate().isBefore(q.getStartDate())) {
            return false;
        }
        // 5. 按结束日期判断（记账日期晚于 endDate 则排除）
        if (q.getEndDate() != null && tx.getTransactionDate() != null
                && tx.getTransactionDate().isAfter(q.getEndDate())) {
            return false;
        }
        // 6. 按最低金额判断（金额 < minAmount 则排除）
        if (q.getMinAmount() != null && tx.getAmount() != null
                && tx.getAmount().compareTo(q.getMinAmount()) < 0) {
            return false;
        }
        // 7. 按最高金额判断（金额 > maxAmount 则排除）
        if (q.getMaxAmount() != null && tx.getAmount() != null
                && tx.getAmount().compareTo(q.getMaxAmount()) > 0) {
            return false;
        }
        // 8. 按关键词模糊匹配判断（同时忽略大小写匹配“备注”或“分类名称”）
        if (hasText(q.getKeyword())) {
            String kw = q.getKeyword().trim().toLowerCase();
            boolean remarkMatch = tx.getRemark() != null && tx.getRemark().toLowerCase().contains(kw);
            boolean categoryMatch = tx.getCategoryName() != null && tx.getCategoryName().toLowerCase().contains(kw);
            if (!remarkMatch && !categoryMatch) {
                return false;
            }
        }
        return true;
    }

    /**
     * 新增一笔收入或支出账单。
     *
     * <p>【调用链】：{@link com.finance.controller.TransactionController#create} -> 本方法 -> {@link #validateCategoryAndType} -> {@link TransactionRecordMapper#insert}。
     */
    @Override
    public void createTransaction(TransactionRequest request) {
        validateCategoryAndType(request.getCategoryId(), request.getType());

        TransactionRecord record = new TransactionRecord();
        record.setCategoryId(request.getCategoryId());
        record.setType(request.getType());
        record.setAmount(request.getAmount());
        record.setTransactionDate(request.getTransactionDate());
        record.setPaymentMethod(resolvePaymentMethod(request.getPaymentMethod()));
        record.setRemark(request.getRemark() != null ? request.getRemark().trim() : "");
        transactionMapper.insert(record);
    }

    /**
     * 修改指定 ID 的收支账单。
     *
     * <p>【调用链】：{@link com.finance.controller.TransactionController#update} -> 本方法 -> {@link TransactionRecordMapper#findById} & {@link #validateCategoryAndType} -> {@link TransactionRecordMapper#update}。
     */
    @Override
    public void updateTransaction(Long id, TransactionRequest request) {
        TransactionRecord existing = transactionMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("账单记录不存在");
        }
        validateCategoryAndType(request.getCategoryId(), request.getType());

        existing.setCategoryId(request.getCategoryId());
        existing.setType(request.getType());
        existing.setAmount(request.getAmount());
        existing.setTransactionDate(request.getTransactionDate());
        existing.setPaymentMethod(resolvePaymentMethod(request.getPaymentMethod()));
        existing.setRemark(request.getRemark() != null ? request.getRemark().trim() : "");
        transactionMapper.update(existing);
    }

    /**
     * 删除指定 ID 的收支账单。
     */
    @Override
    public void deleteTransaction(Long id) {
        int rows = transactionMapper.deleteById(id);
        if (rows == 0) {
            throw new BusinessException("账单记录不存在");
        }
    }

    /**
     * 跨表业务校验：确认所选分类存在，且分类的收支类型（INCOME / EXPENSE）与账单收支类型一致。
     */
    private void validateCategoryAndType(Long categoryId, String type) {
        Category category = categoryMapper.findById(categoryId);
        if (category == null) {
            throw new BusinessException("所选收支分类不存在");
        }
        if (!category.getType().equals(type)) {
            throw new BusinessException("所选分类「" + category.getName() + "」与收支类型不匹配");
        }
    }

    private String resolvePaymentMethod(String paymentMethod) {
        return hasText(paymentMethod) ? paymentMethod.trim() : "WECHAT";
    }

    private boolean hasText(String str) {
        return str != null && !str.trim().isEmpty();
    }
}
