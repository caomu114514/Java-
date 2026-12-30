package com.finance.service;

import com.finance.dto.CategoryRequest;
import com.finance.vo.CategoryVO;

import java.util.List;

/**
 * 收支分类管理业务层接口（Service 接口层）
 *
 * <p>【接口定位与作用】：
 * 定义收支分类模块的四大标准业务能力（查列表、新增、修改、删除），实现 Controller 控制层与具体业务实现类的解耦。
 *
 * <p>【上下游关联类】：
 * - 上游调用方：{@link com.finance.controller.CategoryController}
 * - 下游实现类：{@link com.finance.service.impl.CategoryServiceImpl}
 */
public interface CategoryService {

    /**
     * 查询收支分类列表（可按支出/收入类型过滤，或传 null 查全部）。
     */
    List<CategoryVO> listCategories(String type);

    /**
     * 新增自定义收支分类（包含同类型同名防重校验）。
     */
    void createCategory(CategoryRequest request);

    /**
     * 根据 ID 修改指定分类的名称、图标、颜色与排序。
     */
    void updateCategory(Long id, CategoryRequest request);

    /**
     * 根据 ID 删除指定分类（包含“若已关联账单则禁止删除”的数据完整性校验）。
     */
    void deleteCategory(Long id);
}
