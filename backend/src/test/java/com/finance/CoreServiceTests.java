package com.finance;

import com.finance.common.BusinessException;
import com.finance.dto.CategoryRequest;
import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.entity.Category;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.service.impl.CategoryServiceImpl;
import com.finance.service.impl.StatsServiceImpl;
import com.finance.service.impl.TransactionServiceImpl;
import com.finance.vo.DashboardStatsVO;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 后端核心业务逻辑与极简 MyBatis 注解语法自动化单元测试类（JUnit 5 + Mockito）
 *
 * <p>【测试类作用】：
 * 独立验证简化后的 {@link CategoryMapper}、{@link TransactionRecordMapper} SQL 注解语法是否正确，
 * 以及移入 Java 层后的多条件筛选、分页计算、月度/年度分组聚合、占比计算与业务异常保护是否完全准确。
 */
class CoreServiceTests {

    /**
     * 测试 1：校验两个简化后的 Mapper 接口中的所有 SQL 注解都能被 MyBatis 正常注册解析。
     */
    @Test
    void testMyBatisAnnotationMappersParseCleanly() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.addMapper(CategoryMapper.class);
        configuration.addMapper(TransactionRecordMapper.class);
        assertTrue(configuration.hasMapper(CategoryMapper.class));
        assertTrue(configuration.hasMapper(TransactionRecordMapper.class));
    }

    /**
     * 测试 2：校验同类型同名分类防重拦截。
     */
    @Test
    void testPreventDuplicateCategoryName() {
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        CategoryServiceImpl service = new CategoryServiceImpl(categoryMapper, txMapper);

        Category existing = new Category();
        existing.setId(1L);
        existing.setName("餐饮美食");
        existing.setType("EXPENSE");
        when(categoryMapper.findByNameAndType("EXPENSE", "餐饮美食")).thenReturn(existing);

        CategoryRequest req = new CategoryRequest();
        req.setName("餐饮美食");
        req.setType("EXPENSE");

        assertThrows(BusinessException.class, () -> service.createCategory(req));
    }

    /**
     * 测试 3：校验已关联账单的分类禁止直接删除。
     */
    @Test
    void testPreventDeletingUsedCategory() {
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        CategoryServiceImpl service = new CategoryServiceImpl(categoryMapper, txMapper);

        Category category = new Category();
        category.setId(10L);
        category.setName("餐饮美食");
        category.setType("EXPENSE");
        when(categoryMapper.findById(10L)).thenReturn(category);
        when(txMapper.countByCategoryId(10L)).thenReturn(3L);

        assertThrows(BusinessException.class, () -> service.deleteCategory(10L));
    }

    /**
     * 测试 4：校验记账时分类类型与账单收支类型不一致拦截。
     */
    @Test
    void testRejectCategoryTypeMismatchWhenCreatingTransaction() {
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        TransactionServiceImpl service = new TransactionServiceImpl(txMapper, categoryMapper);

        Category expenseCat = new Category();
        expenseCat.setId(1L);
        expenseCat.setName("餐饮美食");
        expenseCat.setType("EXPENSE");
        when(categoryMapper.findById(1L)).thenReturn(expenseCat);

        TransactionRequest req = new TransactionRequest();
        req.setCategoryId(1L);
        req.setType("INCOME");
        req.setAmount(new BigDecimal("100.00"));
        req.setTransactionDate(LocalDate.of(2026, 12, 27));

        assertThrows(BusinessException.class, () -> service.createTransaction(req));
    }

    /**
     * 测试 5：校验移入 Java 层后的多条件组合筛选、收支金额汇总与分页截取逻辑。
     */
    @Test
    void testJavaFilteringAndPaginationInTransactionService() {
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        TransactionServiceImpl service = new TransactionServiceImpl(txMapper, categoryMapper);

        TransactionVO t1 = buildTx(1L, 9L, "工资薪金", "INCOME", "5000.00", LocalDate.of(2026, 12, 1), "月薪");
        TransactionVO t2 = buildTx(2L, 1L, "餐饮美食", "EXPENSE", "120.00", LocalDate.of(2026, 12, 5), "火锅聚餐");
        TransactionVO t3 = buildTx(3L, 2L, "交通出行", "EXPENSE", "30.00", LocalDate.of(2026, 12, 6), "地铁卡");
        when(txMapper.selectAllWithCategory()).thenReturn(List.of(t3, t2, t1));

        // 按关键词“火锅”筛选
        TransactionQuery query = new TransactionQuery();
        query.setKeyword("火锅");
        PageVO<TransactionVO> page = service.pageTransactions(query);

        assertEquals(1, page.getTotal());
        assertEquals(new BigDecimal("120.00"), page.getTotalExpense());
        assertEquals(BigDecimal.ZERO, page.getTotalIncome());
        assertEquals("火锅聚餐", page.getList().get(0).getRemark());
    }

    /**
     * 测试 6：校验移入 Java 层后的统计看板分组聚合（总收支、净结余、按日/按月分组、分类占比）。
     */
    @Test
    void testJavaAggregationInStatsService() {
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        StatsServiceImpl statsService = new StatsServiceImpl(txMapper);

        TransactionVO t1 = buildTx(1L, 9L, "工资薪金", "INCOME", "5000.00", LocalDate.of(2026, 12, 1), "工资");
        TransactionVO t2 = buildTx(2L, 1L, "餐饮美食", "EXPENSE", "500.00", LocalDate.of(2026, 12, 1), "聚餐");
        TransactionVO t3 = buildTx(3L, 4L, "居住水电", "EXPENSE", "1500.00", LocalDate.of(2026, 12, 2), "房租");
        when(txMapper.selectByDateRange(any(), any())).thenReturn(List.of(t3, t2, t1));

        DashboardStatsVO monthly = statsService.getDashboardStats(2026, 12);
        assertEquals("2026年12月", monthly.getPeriodLabel());
        assertEquals(new BigDecimal("5000.00"), monthly.getTotalIncome());
        assertEquals(new BigDecimal("2000.00"), monthly.getTotalExpense());
        assertEquals(new BigDecimal("3000.00"), monthly.getBalance());
        assertEquals(2, monthly.getTrendList().size()); // 12-01 和 12-02 两天
        assertEquals(new BigDecimal("4500.00"), monthly.getTrendList().get(0).getBalance()); // 12-01 结余 5000-500
        assertEquals("居住水电", monthly.getExpenseCategoryStats().get(0).getCategoryName()); // 1500 排第一 (75.00%)
        assertEquals(new BigDecimal("75.00"), monthly.getExpenseCategoryStats().get(0).getPercentage());
        assertEquals(new BigDecimal("25.00"), monthly.getExpenseCategoryStats().get(1).getPercentage());
    }

    private TransactionVO buildTx(Long id, Long catId, String catName, String type, String amount, LocalDate date, String remark) {
        TransactionVO vo = new TransactionVO();
        vo.setId(id);
        vo.setCategoryId(catId);
        vo.setCategoryName(catName);
        vo.setType(type);
        vo.setAmount(new BigDecimal(amount));
        vo.setTransactionDate(date);
        vo.setPaymentMethod("WECHAT");
        vo.setRemark(remark);
        return vo;
    }
}
