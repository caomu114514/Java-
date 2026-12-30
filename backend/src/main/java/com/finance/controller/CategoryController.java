package com.finance.controller;

import com.finance.common.Result;
import com.finance.dto.CategoryRequest;
import com.finance.service.CategoryService;
import com.finance.vo.CategoryVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收支分类管理 REST 接口控制器（Controller 控制层）
 *
 * <p>【类定位与作用】：
 * 统一暴露以 {@code /api/categories} 开头的 HTTP 接口，负责接收前端的分类查询、新增、修改、删除请求，
 * 触发入参校验（{@code @Valid}），调用 {@link CategoryService} 完成业务逻辑，并将结果包装成 {@link Result} JSON 返回。
 *
 * <p>【上下游关联总览】：
 * - 上游前端调用方：{@code frontend/src/api/finance.js} 中的 {@code categoryApi} 对象（服务于 {@code CategoryView.vue}、{@code TransactionView.vue}、{@code QuickRecordDialog.vue}）。
 * - 下游业务层：{@link CategoryService}（实现类为 {@link com.finance.service.impl.CategoryServiceImpl}）。
 * - 异常守护：{@link com.finance.common.GlobalExceptionHandler}。
 */
@RestController // 相当于 @Controller + @ResponseBody，所有方法返回值自动序列化为 JSON
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 1. 查询收支分类列表接口：{@code GET /api/categories?type=EXPENSE}（{@code type} 可不传）。
     *
     * <p>【前后端调用链】：
     * - 前端 {@code CategoryView.vue} 切换“支出分类 / 收入分类”标签页时传 {@code type} 调用；
     * - 前端 {@code TransactionView.vue} 和 {@code QuickRecordDialog.vue} 初始化下拉框时不传 {@code type}（查全部分类）；
     * -> {@code categoryApi.list(type)} -> 本方法 -> {@link CategoryService#listCategories(String)} -> {@link com.finance.mapper.CategoryMapper#listAll(String)}。
     *
     * @param type 可选查询参数，传 "EXPENSE" 只查支出分类，传 "INCOME" 只查收入分类，不传查全部
     * @return 分类展示对象列表（含各分类已关联账单数）
     */
    @GetMapping
    public Result<List<CategoryVO>> list(
            @RequestParam(value = "type", required = false) String type) {
        return Result.success(categoryService.listCategories(type));
    }

    /**
     * 2. 新增收支分类接口：{@code POST /api/categories}。
     *
     * <p>【前后端调用链】：
     * 前端 {@code CategoryView.vue} 点击“保存”（新增模式） -> {@code categoryApi.create(form)} -> 本方法
     * -> {@code @Valid} 自动校验 {@link CategoryRequest} -> {@link CategoryService#createCategory(CategoryRequest)}。
     *
     * @param request 前端提交的分类名称、类型、颜色、图标与排序 JSON
     */
    @PostMapping
    public Result<Void> create(@Valid @RequestBody CategoryRequest request) {
        categoryService.createCategory(request);
        return Result.success("新增分类成功", null);
    }

    /**
     * 3. 修改收支分类接口：{@code PUT /api/categories/{id}}。
     *
     * <p>【前后端调用链】：
     * 前端 {@code CategoryView.vue} 点击分类卡片上的“编辑”并保存 -> {@code categoryApi.update(id, form)} -> 本方法
     * -> {@link CategoryService#updateCategory(Long, CategoryRequest)}。
     *
     * @param id      URL 路径中的分类主键 ID（如 /api/categories/3 中的 3）
     * @param request 修改后的分类表单数据
     */
    @PutMapping("/{id}")
    public Result<Void> update(
            @PathVariable("id") Long id,
            @Valid @RequestBody CategoryRequest request) {
        categoryService.updateCategory(id, request);
        return Result.success("分类更新成功", null);
    }

    /**
     * 4. 删除收支分类接口：{@code DELETE /api/categories/{id}}。
     *
     * <p>【前后端调用链】：
     * 前端 {@code CategoryView.vue} 点击“删除”并在气泡框确认 -> {@code categoryApi.remove(id)} -> 本方法
     * -> {@link CategoryService#deleteCategory(Long)}（若该分类已被账单使用，会抛异常返回 400 中文提示）。
     *
     * @param id URL 路径中的待删除分类主键 ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable("id") Long id) {
        categoryService.deleteCategory(id);
        return Result.success("分类删除成功", null);
    }
}
