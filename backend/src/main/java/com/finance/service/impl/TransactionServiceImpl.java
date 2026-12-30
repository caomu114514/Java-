package com.finance.service.impl;

import com.finance.common.BusinessException;
import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.entity.Category;
import com.finance.entity.TransactionRecord;
import com.finance.entity.UserTransaction;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.mapper.UserTransactionMapper;
import com.finance.service.TransactionService;
import com.finance.utils.UserContext;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 收支账单明细业务逻辑实现类（结合 fin_user_transaction 关联表实现多用户数据隔离）
 */
@Service
public class TransactionServiceImpl implements TransactionService {

    private static final Long PUBLIC_USER_ID = 0L;

    private final TransactionRecordMapper transactionMapper;
    private final CategoryMapper categoryMapper;
    private final UserTransactionMapper userTransactionMapper;

    public TransactionServiceImpl(TransactionRecordMapper transactionMapper,
                                  CategoryMapper categoryMapper,
                                  UserTransactionMapper userTransactionMapper) {
        this.transactionMapper = transactionMapper;
        this.categoryMapper = categoryMapper;
        this.userTransactionMapper = userTransactionMapper;
    }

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

        // 只查当前登录用户名下的账单
        Long currentUserId = UserContext.getUserId();
        List<TransactionVO> allRecords = transactionMapper.selectAllWithCategory(currentUserId);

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

        int safePageNum = Math.max(query.getPageNum(), 1);
        int safePageSize = Math.min(Math.max(query.getPageSize(), 1), 100);
        int total = filteredList.size();
        int fromIndex = Math.min((safePageNum - 1) * safePageSize, total);
        int toIndex = Math.min(fromIndex + safePageSize, total);
        List<TransactionVO> pageList = new ArrayList<>(filteredList.subList(fromIndex, toIndex));

        return new PageVO<>(total, safePageNum, safePageSize, totalIncome, totalExpense, pageList);
    }

    private boolean matchesQuery(TransactionVO tx, TransactionQuery q) {
        if (q == null) {
            return true;
        }
        if (hasText(q.getType()) && !q.getType().trim().equals(tx.getType())) {
            return false;
        }
        if (q.getCategoryId() != null && !q.getCategoryId().equals(tx.getCategoryId())) {
            return false;
        }
        if (hasText(q.getPaymentMethod()) && !q.getPaymentMethod().trim().equals(tx.getPaymentMethod())) {
            return false;
        }
        if (q.getStartDate() != null && tx.getTransactionDate() != null
                && tx.getTransactionDate().isBefore(q.getStartDate())) {
            return false;
        }
        if (q.getEndDate() != null && tx.getTransactionDate() != null
                && tx.getTransactionDate().isAfter(q.getEndDate())) {
            return false;
        }
        if (q.getMinAmount() != null && tx.getAmount() != null
                && tx.getAmount().compareTo(q.getMinAmount()) < 0) {
            return false;
        }
        if (q.getMaxAmount() != null && tx.getAmount() != null
                && tx.getAmount().compareTo(q.getMaxAmount()) > 0) {
            return false;
        }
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
     * 新增账单需要同时写入 fin_transaction 和 fin_user_transaction 两张表，加上 @Transactional 保证原子性。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createTransaction(TransactionRequest request) {
        Long currentUserId = UserContext.getUserId();
        validateCategoryAndType(currentUserId, request.getCategoryId(), request.getType());

        TransactionRecord record = new TransactionRecord();
        record.setCategoryId(request.getCategoryId());
        record.setType(request.getType());
        record.setAmount(request.getAmount());
        record.setTransactionDate(request.getTransactionDate());
        record.setPaymentMethod(resolvePaymentMethod(request.getPaymentMethod()));
        record.setRemark(request.getRemark() != null ? request.getRemark().trim() : "");
        transactionMapper.insert(record);

        // 将当前用户 ID 与新生成的账单 ID 写入关联表
        UserTransaction mapping = new UserTransaction();
        mapping.setUserId(currentUserId);
        mapping.setTransactionId(record.getId());
        userTransactionMapper.insert(mapping);
    }

    @Override
    public void updateTransaction(Long id, TransactionRequest request) {
        Long currentUserId = UserContext.getUserId();
        TransactionRecord existing = transactionMapper.findById(id);
        Long ownerId = userTransactionMapper.findUserIdByTransactionId(id);
        if (existing == null || !currentUserId.equals(ownerId)) {
            throw new BusinessException("账单记录不存在或无权修改");
        }
        validateCategoryAndType(currentUserId, request.getCategoryId(), request.getType());

        existing.setCategoryId(request.getCategoryId());
        existing.setType(request.getType());
        existing.setAmount(request.getAmount());
        existing.setTransactionDate(request.getTransactionDate());
        existing.setPaymentMethod(resolvePaymentMethod(request.getPaymentMethod()));
        existing.setRemark(request.getRemark() != null ? request.getRemark().trim() : "");
        transactionMapper.update(existing);
    }

    @Override
    public void deleteTransaction(Long id) {
        Long currentUserId = UserContext.getUserId();
        Long ownerId = userTransactionMapper.findUserIdByTransactionId(id);
        if (ownerId == null || !currentUserId.equals(ownerId)) {
            throw new BusinessException("账单记录不存在或无权删除");
        }
        // fin_user_transaction 上设置了 ON DELETE CASCADE，删除主表记录会自动清理关联行
        transactionMapper.deleteById(id);
    }

    private void validateCategoryAndType(Long currentUserId, Long categoryId, String type) {
        Category category = categoryMapper.findById(categoryId);
        if (category == null) {
            throw new BusinessException("所选收支分类不存在");
        }
        boolean accessible = PUBLIC_USER_ID.equals(category.getUserId()) || currentUserId.equals(category.getUserId());
        if (!accessible) {
            throw new BusinessException("无权使用其他用户的私有分类");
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
