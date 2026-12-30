package com.finance.mapper;

import com.finance.entity.Category;
import com.finance.vo.CategoryVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 收支分类表（{@code fin_category}）数据访问层接口（极简纯 SQL 注解版 MyBatis Mapper）
 *
 * <p>【设计理念】：
 * 数据库层只负责最基础、最纯粹的单表增删改查（无 {@code <script><if>} 动态标签、无嵌套子查询），
 * 所有的条件过滤（如按支出/收入筛选）以及关联账单笔数组装全部交给 Java 业务层 {@link com.finance.service.impl.CategoryServiceImpl} 处理。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. {@link com.finance.service.impl.CategoryServiceImpl}：调用本接口全部方法完成分类的增删改查。
 * 2. {@link com.finance.service.impl.TransactionServiceImpl}：在新增/修改账单时调用 {@link #findById(Long)} 校验所选分类是否存在及类型是否匹配。
 */
@Mapper
public interface CategoryMapper {

    /**
     * 查询 {@code fin_category} 表中的全部分类记录（按类型、排序号、主键升序排列）。
     *
     * <p>【职责划分】：
     * 这里只执行最简单的全表查询；至于前端是否传了 {@code type} 参数过滤、以及每个分类关联了多少笔账单，
     * 统一在 Java 代码 {@link com.finance.service.impl.CategoryServiceImpl#listCategories(String)} 中用 {@code if} 和循环完成。
     *
     * @return 全部分类基础信息列表
     */
    @Select("SELECT id, name, type, icon, color, sort_order, is_default FROM fin_category ORDER BY type ASC, sort_order ASC, id ASC")
    List<CategoryVO> selectAll();

    /**
     * 根据分类主键 ID 查询单条分类记录。
     *
     * <p>【谁调用了此方法】：
     * - {@link com.finance.service.impl.CategoryServiceImpl#updateCategory} / {@code deleteCategory}
     * - {@link com.finance.service.impl.TransactionServiceImpl} 中的 {@code validateCategoryAndType}
     */
    @Select("SELECT id, name, type, icon, color, sort_order, is_default FROM fin_category WHERE id = #{id}")
    Category findById(@Param("id") Long id);

    /**
     * 根据“收支类型 + 分类名称”查询单条分类（用于 Java 层判断同类型下是否重名）。
     *
     * <p>【谁调用了此方法】：
     * - {@link com.finance.service.impl.CategoryServiceImpl#createCategory}
     * - {@link com.finance.service.impl.CategoryServiceImpl#updateCategory}
     */
    @Select("SELECT id, name, type, icon, color, sort_order, is_default FROM fin_category WHERE type = #{type} AND name = #{name}")
    Category findByNameAndType(@Param("type") String type, @Param("name") String name);

    /**
     * 插入一条新分类记录，并通过 {@code @Options} 将数据库自增生成的主键 ID 回填到 {@code category.id}。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.CategoryServiceImpl#createCategory(com.finance.dto.CategoryRequest)}
     */
    @Insert("INSERT INTO fin_category (name, type, icon, color, sort_order, is_default) VALUES (#{name}, #{type}, #{icon}, #{color}, #{sortOrder}, #{isDefault})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Category category);

    /**
     * 根据主键 ID 修改分类的名称、图标、颜色和排序号。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.CategoryServiceImpl#updateCategory(Long, com.finance.dto.CategoryRequest)}
     */
    @Update("UPDATE fin_category SET name = #{name}, icon = #{icon}, color = #{color}, sort_order = #{sortOrder} WHERE id = #{id}")
    int update(Category category);

    /**
     * 根据主键 ID 删除一条分类记录。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.CategoryServiceImpl#deleteCategory(Long)}
     */
    @Delete("DELETE FROM fin_category WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
