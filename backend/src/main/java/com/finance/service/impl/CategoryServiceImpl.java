package com.finance.service.impl;

import com.finance.common.BusinessException;
import com.finance.dto.CategoryRequest;
import com.finance.entity.Category;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.service.CategoryService;
import com.finance.vo.CategoryVO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 收支分类管理业务逻辑实现类（全 Java 逻辑判断版）
 *
 * <p>【类定位与作用】：
 * 位于 {@code Service} 业务逻辑层。数据库 Mapper 只提供最基础的增删改查 SQL，
 * 本类在 Java 代码中完成：
 * 1. 按收支类型（EXPENSE / INCOME）的 {@code if} 过滤判断，以及循环填充每个分类已关联的账单笔数；
 * 2. 新增与修改分类时的去除空格、同名冲突检查、默认图标与颜色兜底；
 * 3. 删除分类前检查关联账单笔数，大于 0 则拦截删除保护数据完整性。
 *
 * <p>【关联类总览】：
 * - 上游控制器：{@link com.finance.controller.CategoryController}
 * - 下游 Mapper 1：{@link CategoryMapper}（读写 {@code fin_category} 分类表）
 * - 下游 Mapper 2：{@link TransactionRecordMapper}（调用 {@code countByCategoryId} 统计某分类下的账单笔数）
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final TransactionRecordMapper transactionRecordMapper;

    public CategoryServiceImpl(CategoryMapper categoryMapper, TransactionRecordMapper transactionRecordMapper) {
        this.categoryMapper = categoryMapper;
        this.transactionRecordMapper = transactionRecordMapper;
    }

    /**
     * 查询收支分类列表（在 Java 代码中完成按类型过滤与关联账单数填充）。
     *
     * <p>【执行步骤与调用链】：
     * 1. 上游入口：{@link com.finance.controller.CategoryController#list(String)}。
     * 2. 调用 {@link CategoryMapper#selectAll()} 用最简单的单表 SQL 查出所有分类。
     * 3. Java 循环过滤与组装：
     *    - 若前端传了 {@code type}（如 {@code "EXPENSE"}），用 Java {@code if} 判断只保留类型匹配的分类；若没传则保留全部；
     *    - 对保留下来的每个分类，调用 {@link TransactionRecordMapper#countByCategoryId(Long)} 查出关联账单数并填入 {@code transactionCount}。
     */
    @Override
    public List<CategoryVO> listCategories(String type) {
        List<CategoryVO> allCategories = categoryMapper.selectAll();
        boolean filterByType = hasText(type);

        List<CategoryVO> result = new ArrayList<>();
        for (CategoryVO cat : allCategories) {
            // 在 Java 中判断类型是否匹配（替代原先 SQL 里的 <where><if> 动态判断）
            if (filterByType && !type.trim().equals(cat.getType())) {
                continue;
            }
            // 在 Java 中查询并填充该分类关联的账单笔数（替代原先 SQL 里的嵌套子查询）
            long count = transactionRecordMapper.countByCategoryId(cat.getId());
            cat.setTransactionCount(count);
            result.add(cat);
        }
        return result;
    }

    /**
     * 新增自定义收支分类。
     *
     * <p>【执行步骤与调用关系】：
     * 1. 上游入口：{@link com.finance.controller.CategoryController#create(CategoryRequest)}。
     * 2. 同名查重：调用 {@link CategoryMapper#findByNameAndType(String, String)} 检查同一收支类型下是否已有同名分类；
     *    若已存在则抛出 {@link BusinessException}。
     * 3. 默认值填充与落库：组装 {@link Category} 对象并调用 {@link CategoryMapper#insert(Category)} 入库。
     */
    @Override
    public void createCategory(CategoryRequest request) {
        String name = request.getName().trim();
        Category duplicate = categoryMapper.findByNameAndType(request.getType(), name);
        if (duplicate != null) {
            throw new BusinessException("该类型下已存在同名分类「" + name + "」");
        }

        Category category = new Category();
        category.setName(name);
        category.setType(request.getType());
        category.setIcon(hasText(request.getIcon()) ? request.getIcon().trim() : "Wallet");
        category.setColor(hasText(request.getColor()) ? request.getColor().trim() : "#409EFF");
        category.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : 10);
        category.setIsDefault(false);
        categoryMapper.insert(category);
    }

    /**
     * 修改指定 ID 的收支分类信息。
     *
     * <p>【执行步骤与调用关系】：
     * 1. 上游入口：{@link com.finance.controller.CategoryController#update(Long, CategoryRequest)}。
     * 2. 存在性检查：调用 {@link CategoryMapper#findById(Long)} 确认该分类存在。
     * 3. 改名冲突检查：调用 {@link CategoryMapper#findByNameAndType(String, String)} 检查同类型是否有其他分类占用了该名字（排除自身 ID）。
     * 4. 更新落库：调用 {@link CategoryMapper#update(Category)} 更新数据库。
     */
    @Override
    public void updateCategory(Long id, CategoryRequest request) {
        Category existing = categoryMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在");
        }

        String name = request.getName().trim();
        Category duplicate = categoryMapper.findByNameAndType(existing.getType(), name);
        if (duplicate != null && !duplicate.getId().equals(id)) {
            throw new BusinessException("该类型下已存在同名分类「" + name + "」");
        }

        existing.setName(name);
        existing.setIcon(hasText(request.getIcon()) ? request.getIcon().trim() : existing.getIcon());
        existing.setColor(hasText(request.getColor()) ? request.getColor().trim() : existing.getColor());
        existing.setSortOrder(request.getSortOrder() != null ? request.getSortOrder() : existing.getSortOrder());
        categoryMapper.update(existing);
    }

    /**
     * 安全删除指定 ID 的收支分类。
     *
     * <p>【执行步骤与跨表保护关系】：
     * 1. 上游入口：{@link com.finance.controller.CategoryController#delete(Long)}。
     * 2. 存在性检查：调用 {@link CategoryMapper#findById(Long)}。
     * 3. 引用保护：调用 {@link TransactionRecordMapper#countByCategoryId(Long)} 检查账单表是否有记录引用了该分类；大于 0 则抛异常拦截。
     * 4. 执行删除：调用 {@link CategoryMapper#deleteById(Long)}。
     */
    @Override
    public void deleteCategory(Long id) {
        Category existing = categoryMapper.findById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在");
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
