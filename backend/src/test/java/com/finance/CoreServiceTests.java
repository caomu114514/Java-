package com.finance;

import com.finance.common.BusinessException;
import com.finance.config.JwtProperties;
import com.finance.dto.CategoryRequest;
import com.finance.dto.LoginRequest;
import com.finance.dto.RegisterRequest;
import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.entity.Category;
import com.finance.entity.User;
import com.finance.entity.UserTransaction;
import com.finance.mapper.CategoryMapper;
import com.finance.mapper.TransactionRecordMapper;
import com.finance.mapper.UserMapper;
import com.finance.mapper.UserTransactionMapper;
import com.finance.service.impl.AuthServiceImpl;
import com.finance.service.impl.CategoryServiceImpl;
import com.finance.service.impl.StatsServiceImpl;
import com.finance.service.impl.TransactionServiceImpl;
import com.finance.utils.JwtUtil;
import com.finance.utils.UserContext;
import com.finance.vo.DashboardStatsVO;
import com.finance.vo.LoginVO;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 后端核心业务逻辑与 4 表 MyBatis 注解映射单元测试（JUnit 5 + Mockito）
 */
class CoreServiceTests {

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private JwtUtil createTestJwtUtil() {
        JwtProperties props = new JwtProperties();
        props.setSecret("personal-finance-jwt-secret-key-2026-must-be-at-least-32-bytes");
        props.setExpire(7200);
        return new JwtUtil(props);
    }

    @Test
    void testMyBatisAnnotationMappersParseCleanly() {
        Configuration configuration = new Configuration();
        configuration.setMapUnderscoreToCamelCase(true);
        configuration.addMapper(UserMapper.class);
        configuration.addMapper(UserTransactionMapper.class);
        configuration.addMapper(CategoryMapper.class);
        configuration.addMapper(TransactionRecordMapper.class);
        assertTrue(configuration.hasMapper(UserMapper.class));
        assertTrue(configuration.hasMapper(UserTransactionMapper.class));
        assertTrue(configuration.hasMapper(CategoryMapper.class));
        assertTrue(configuration.hasMapper(TransactionRecordMapper.class));
    }

    @Test
    void testAuthRegisterLoginAndJwtParse() {
        UserMapper userMapper = Mockito.mock(UserMapper.class);
        JwtUtil jwtUtil = createTestJwtUtil();
        AuthServiceImpl authService = new AuthServiceImpl(userMapper, jwtUtil);

        // 模拟注册成功并回填自增 ID
        when(userMapper.findByUsername("alice")).thenReturn(null);
        Mockito.doAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(9L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("alice");
        reg.setPassword("123456");
        reg.setNickname("爱丽丝");
        LoginVO regRes = authService.register(reg);
        assertEquals(9L, Long.valueOf(jwtUtil.parseToken(regRes.getToken()).getSubject()));
        assertEquals("alice", regRes.getUser().getUsername());

        // 模拟登录：正确密码通过，错误密码抛异常
        User existing = new User();
        existing.setId(1L);
        existing.setUsername("admin");
        existing.setPassword("123456");
        existing.setNickname("管理员");
        when(userMapper.findByUsername("admin")).thenReturn(existing);

        LoginRequest okLogin = new LoginRequest();
        okLogin.setUsername("admin");
        okLogin.setPassword("123456");
        LoginVO loginRes = authService.login(okLogin);
        assertEquals(1L, Long.valueOf(jwtUtil.parseToken(loginRes.getToken()).getSubject()));

        LoginRequest badLogin = new LoginRequest();
        badLogin.setUsername("admin");
        badLogin.setPassword("wrong");
        assertThrows(BusinessException.class, () -> authService.login(badLogin));
    }

    @Test
    void testPreventDuplicateOrPublicCategoryEditDelete() {
        UserContext.setUserId(1L);
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        UserTransactionMapper utMapper = Mockito.mock(UserTransactionMapper.class);
        CategoryServiceImpl service = new CategoryServiceImpl(categoryMapper, txMapper, utMapper);

        Category publicCat = new Category();
        publicCat.setId(1L);
        publicCat.setUserId(0L);
        publicCat.setName("餐饮美食");
        publicCat.setType("EXPENSE");
        when(categoryMapper.findByNameAndType(0L, "EXPENSE", "餐饮美食")).thenReturn(publicCat);
        when(categoryMapper.findById(1L)).thenReturn(publicCat);

        CategoryRequest req = new CategoryRequest();
        req.setName("餐饮美食");
        req.setType("EXPENSE");
        assertThrows(BusinessException.class, () -> service.createCategory(req));
        assertThrows(BusinessException.class, () -> service.deleteCategory(1L));

        Category ownUsed = new Category();
        ownUsed.setId(14L);
        ownUsed.setUserId(1L);
        ownUsed.setName("游戏充值");
        ownUsed.setType("EXPENSE");
        when(categoryMapper.findById(14L)).thenReturn(ownUsed);
        when(txMapper.countByCategoryId(14L)).thenReturn(2L);
        assertThrows(BusinessException.class, () -> service.deleteCategory(14L));
    }

    @Test
    void testCreateTransactionWritesUserTransactionMapping() {
        UserContext.setUserId(1L);
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        UserTransactionMapper utMapper = Mockito.mock(UserTransactionMapper.class);
        TransactionServiceImpl service = new TransactionServiceImpl(txMapper, categoryMapper, utMapper);

        Category publicExpense = new Category();
        publicExpense.setId(1L);
        publicExpense.setUserId(0L);
        publicExpense.setName("餐饮美食");
        publicExpense.setType("EXPENSE");
        when(categoryMapper.findById(1L)).thenReturn(publicExpense);

        TransactionRequest req = new TransactionRequest();
        req.setCategoryId(1L);
        req.setType("EXPENSE");
        req.setAmount(new BigDecimal("35.00"));
        req.setTransactionDate(LocalDate.of(2026, 12, 30));
        service.createTransaction(req);

        verify(txMapper).insert(any());
        verify(utMapper).insert(any(UserTransaction.class));
    }

    @Test
    void testJavaFilteringAndPaginationByUser() {
        UserContext.setUserId(1L);
        CategoryMapper categoryMapper = Mockito.mock(CategoryMapper.class);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        UserTransactionMapper utMapper = Mockito.mock(UserTransactionMapper.class);
        TransactionServiceImpl service = new TransactionServiceImpl(txMapper, categoryMapper, utMapper);

        TransactionVO t1 = buildTx(1L, 9L, "工资薪金", "INCOME", "5000.00", LocalDate.of(2026, 12, 1), "月薪");
        TransactionVO t2 = buildTx(2L, 1L, "餐饮美食", "EXPENSE", "120.00", LocalDate.of(2026, 12, 5), "火锅聚餐");
        TransactionVO t3 = buildTx(3L, 2L, "交通出行", "EXPENSE", "30.00", LocalDate.of(2026, 12, 6), "地铁卡");
        when(txMapper.selectAllWithCategory(1L)).thenReturn(List.of(t3, t2, t1));

        TransactionQuery query = new TransactionQuery();
        query.setKeyword("火锅");
        PageVO<TransactionVO> page = service.pageTransactions(query);

        assertEquals(1, page.getTotal());
        assertEquals(new BigDecimal("120.00"), page.getTotalExpense());
        assertEquals(BigDecimal.ZERO, page.getTotalIncome());
        assertEquals("火锅聚餐", page.getList().get(0).getRemark());
    }

    @Test
    void testJavaAggregationInStatsServiceByUser() {
        UserContext.setUserId(2L);
        TransactionRecordMapper txMapper = Mockito.mock(TransactionRecordMapper.class);
        StatsServiceImpl statsService = new StatsServiceImpl(txMapper);

        TransactionVO t1 = buildTx(1L, 9L, "工资薪金", "INCOME", "5000.00", LocalDate.of(2026, 12, 1), "工资");
        TransactionVO t2 = buildTx(2L, 1L, "餐饮美食", "EXPENSE", "500.00", LocalDate.of(2026, 12, 1), "聚餐");
        TransactionVO t3 = buildTx(3L, 4L, "居住水电", "EXPENSE", "1500.00", LocalDate.of(2026, 12, 2), "房租");
        when(txMapper.selectByDateRange(eq(2L), any(), any())).thenReturn(List.of(t3, t2, t1));

        DashboardStatsVO monthly = statsService.getDashboardStats(2026, 12);
        assertEquals("2026年12月", monthly.getPeriodLabel());
        assertEquals(new BigDecimal("5000.00"), monthly.getTotalIncome());
        assertEquals(new BigDecimal("2000.00"), monthly.getTotalExpense());
        assertEquals(new BigDecimal("3000.00"), monthly.getBalance());
        assertEquals(2, monthly.getTrendList().size());
        assertEquals(new BigDecimal("4500.00"), monthly.getTrendList().get(0).getBalance());
        assertEquals("居住水电", monthly.getExpenseCategoryStats().get(0).getCategoryName());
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
