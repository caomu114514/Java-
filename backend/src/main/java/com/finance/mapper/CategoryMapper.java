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
 * 收支分类表（{@code fin_category}）数据访问层接口（方案 B：user_id=0 公共分类，>0 私有分类）
 */
@Mapper
public interface CategoryMapper {

    /**
     * 查询全部分类（由 Service 层在 Java 中过滤出“公共分类 + 当前登录用户的私有分类”）。
     */
    @Select("SELECT id, user_id, name, type, icon, color, sort_order, is_default FROM fin_category ORDER BY type ASC, sort_order ASC, id ASC")
    List<CategoryVO> selectAll();

    @Select("SELECT id, user_id, name, type, icon, color, sort_order, is_default FROM fin_category WHERE id = #{id}")
    Category findById(@Param("id") Long id);

    /**
     * 按“所属用户 ID + 收支类型 + 分类名称”精确查重（对应表唯一索引 uk_user_type_name）。
     */
    @Select("SELECT id, user_id, name, type, icon, color, sort_order, is_default FROM fin_category WHERE user_id = #{userId} AND type = #{type} AND name = #{name}")
    Category findByNameAndType(@Param("userId") Long userId, @Param("type") String type, @Param("name") String name);

    @Insert("INSERT INTO fin_category (user_id, name, type, icon, color, sort_order, is_default) VALUES (#{userId}, #{name}, #{type}, #{icon}, #{color}, #{sortOrder}, #{isDefault})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Category category);

    @Update("UPDATE fin_category SET name = #{name}, icon = #{icon}, color = #{color}, sort_order = #{sortOrder} WHERE id = #{id}")
    int update(Category category);

    @Delete("DELETE FROM fin_category WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
