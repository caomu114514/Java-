package com.finance.service.impl;

import com.finance.common.BusinessException;
import com.finance.dto.CategoryRequest;
import com.finance.entity.Category;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.mapper.UserTransactionMapper;
import com.finance.service.CategoryService;
import com.finance.utils.UserContext;
import com.finance.vo.CategoryVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 收支分类管理业务逻辑实现类（方案 B：user_id=0 系统公共分类 + user_id>0 用户私有分类）
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final Long PUBLIC_USER_ID = 0L;

    private final CategoryMapper categoryMapper;
    private final TransactionRecordMapper transactionRecordMapper;
    private final UserTransactionMapper userTransactionMapper;

    public CategoryServiceImpl(CategoryMapper categoryMapper,
                               TransactionRecordMapper transactionRecordMapper,
                               UserTransactionMapper userTransactionMapper) {
        this.categoryMapper = categoryMapper;
        this.transactionRecordMapper = transactionRecordMapper;
        this.userTransactionMapper = userTransactionMapper;
    }

    /**
     * 只返回“系统公共分类 (user_id=0)”以及“当前登录用户的私有分类 (user_id=currentUserId)”，
     * 并且 transactionCount 只统计当前登录用户自己名下使用了该分类的账单数。
     */
    @Override
    public List<CategoryVO> listCategories(String type) {
        Long currentUserId = UserContext.getUserId();
        List<CategoryVO> allCategories = categoryMapper.selectAll();
        boolean filterByType = hasText(type);

        List<CategoryVO> result = new ArrayList<>();
        for (CategoryVO cat : allCategories) {
            boolean visible = PUBLIC_USER_ID.equals(cat.getUserId()) || currentUserId.equals(cat.getUserId());
            if (!visible) {
                continue;
            }
            if (filterByType && !type.trim().equals(cat.getType())) {
                continue;
            }
            long count = userTransactionMapper.countByUserAndCategory(currentUserId, cat.getId());
            cat.setTransactionCount(count);
            result.add(cat);
        }
        return result;
    }

    @Override
    public void createCategory(CategoryRequest request) {
        Long currentUserId = UserContext.getUserId();
        String name = request.getName().trim();

        // 同时避免与公共分类或当前用户已有私有分类重名
        if (categoryMapper.findByNameAndType(PUBLIC_USER_ID, request.getType(), name) != null
                || categoryMapper.findByNameAndType(currentUserId, request.getType(), name) != null) {
            throw new BusinessException("该类型下已存在同名分类「" + name + "」");
        }

        Category category = new Category();
        category.setUserId(currentUserId);
        category.setName(name);
        category.setType(request.getType());
        category.setIcon(hasText(request.getIcon()) ? request.getIcon().trim() : "Wallet");
        category.setColor(hasText(request.getColor()) ? request.getColor().trim() : "#409EFF");
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 10);
        category.setIsDefault(false);
        categoryMapper.insert(category);
    }

    @Override
    public void updateCategory(Long id, CategoryRequest request) {
        Long currentUserId = UserContext.getUserId();
        Category existing = categoryMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在");
        }
        if (PUBLIC_USER_ID.equals(existing.getUserId())) {
            throw new BusinessException("系统公共默认分类不允许修改");
        }
        if (!currentUserId.equals(existing.getUserId())) {
            throw new BusinessException("无权修改其他用户的分类");
        }

        String name = request.getName().trim();
        if (categoryMapper.findByNameAndType(PUBLIC_USER_ID, existing.getType(), name) != null) {
            throw new BusinessException("该类型下已存在同名公共分类「" + name + "」");
        }
        Category duplicate = categoryMapper.findByNameAndType(currentUserId, existing.getType(), name);
        if (duplicate != null && !duplicate.getId().equals(id)) {
            throw new BusinessException("该类型下已存在同名分类「" + name + "」");
        }

        existing.setName(name);
        existing.setIcon(hasText(request.getIcon()) ? request.getIcon().trim() : existing.getIcon());
        existing.setColor(hasText(request.getColor()) ? request.getColor().trim() : existing.getColor());
        existing.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : existing.getSortOrder());
        categoryMapper.update(existing);
    }

    @Override
    public void deleteCategory(Long id) {
        Long currentUserId = UserContext.getUserId();
        Category existing = categoryMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在");
        }
        if (PUBLIC_USER_ID.equals(existing.getUserId())) {
            throw new BusinessException("系统公共默认分类不允许删除");
        }
        if (!currentUserId.equals(existing.getUserId())) {
            throw new BusinessException("无权删除其他用户的分类");
        }

        long usedCount = transactionRecordMapper.countByCategoryId(id);
        if (usedCount > 0) {
            throw new BusinessException("分类「" + existing.getName() + "」下已有 " + usedCount + " 笔账单记录，请先修改或删除相关账单后再删除分类");
        }
        categoryMapper.deleteById(id);
    }

    private boolean hasText(String str) {
        return str != null && !str.trim().isEmpty();
    }
}
