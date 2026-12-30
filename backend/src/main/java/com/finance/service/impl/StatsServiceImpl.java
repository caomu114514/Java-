package com.finance.service.impl;

import com.finance.mapper.TransactionRecordMapper;
import com.finance.service.StatsService;
import com.finance.utils.UserContext;
import com.finance.vo.CategoryStatVO;
import com.finance.vo.DashboardStatsVO;
import com.finance.vo.TransactionVO;
import com.finance.vo.TrendPointVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 月度收支统计汇总业务逻辑实现类（全 Java 分组聚合与排序统计版）
 *
 * <p>【核心架构设计】：
 * 只调用 {@link TransactionRecordMapper#selectByDateRange(LocalDate, LocalDate)} 这一条基础连表查询 SQL，
 * 把所选月份的账单明细列表取到 Java 中，再用清晰直观的 Java 循环和集合一次性算出整页所需的全部月度统计数据。
 *
 * <p>【关联类总览】：
 * - 上游调用方：{@link com.finance.controller.StatsController#dashboard(Integer, Integer)}
 *   <- 前端首页 {@code DashboardView.vue} 的 {@code fetchDashboard()}。
 * - 下游被调方：仅调用 {@link TransactionRecordMapper#selectByDateRange(LocalDate, LocalDate)} 一个方法。
 */
@Service
public class StatsServiceImpl implements StatsService {

    private final TransactionRecordMapper transactionMapper;

    public StatsServiceImpl(TransactionRecordMapper transactionMapper) {
        this.transactionMapper = transactionMapper;
    }

    /**
     * 按指定年月汇总生成统计看板全量数据（所有判断、分组、求和、百分比均在 Java 代码中执行）。
     *
     * <p>【Java 统计步骤】：
     * 1. 根据传入的 {@code year} 和 {@code month} 利用 {@link YearMonth} 推算出该月第一天 {@code startDate} 与最后一天 {@code endDate}，
     *    一次查询取出该月全部账单 {@code records}；
     * 2. 遍历一次 {@code records}，在 Java 中分别完成：
     *    - 当月总收入、总支出、收入笔数、支出笔数的累加；
     *    - 按日期（"yyyy-MM-dd"）放入有序的 {@link TreeMap} 分组累加每日收入、支出与净结余；
     *    - 按分类 ID 分别放入支出分类 Map 和收入分类 Map 分组累加各分类金额与笔数。
     * 3. 计算各分类占当月总支出/总收入的百分比并按金额从高到低排序；
     * 4. 对原列表取前 6 条作为“本月最近收支动态”，打包进 {@link DashboardStatsVO} 返回。
     */
    @Override
    public DashboardStatsVO getDashboardStats(Integer year, Integer month) {
        LocalDate now = LocalDate.now();
        int targetYear = (year != null && year >= 2000 && year <= 2100) ? year : now.getYear();
        int targetMonth = (month != null && month >= 1 && month <= 12) ? month : now.getMonthValue();

        // 第一步：利用 YearMonth 自动计算该月 1 号和月末最后一天（自动兼容大小月及闰年 2 月）
        YearMonth yearMonth = YearMonth.of(targetYear, targetMonth);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();
        String periodLabel = String.format("%d年%02d月", targetYear, targetMonth);

        // 第二步：只用一条简单的连表查询 SQL 取出“当前登录用户”在该月份内的所有账单（已按日期倒序排好）
        Long currentUserId = UserContext.getUserId();
        List<TransactionVO> records = transactionMapper.selectByDateRange(currentUserId, startDate, endDate);

        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;
        long incomeCount = 0L;
        long expenseCount = 0L;

        // TreeMap 自动按 Key（日期字符串 "2026-12-01"）升序排列，生成当月分日收支汇总表
        Map<String, TrendPointVO> trendMap = new TreeMap<>();
        // 分别按分类 ID 汇总支出分类与收入分类的金额和笔数
        Map<Long, CategoryStatVO> expenseCatMap = new LinkedHashMap<>();
        Map<Long, CategoryStatVO> incomeCatMap = new LinkedHashMap<>();

        // 第三步：单次 Java for 循环遍历，把所有统计维度一次性归类累加完毕
        for (TransactionVO tx : records) {
            BigDecimal amount = tx.getAmount() != null ? tx.getAmount() : BigDecimal.ZERO;
            boolean isIncome = "INCOME".equals(tx.getType());

            // 1) 累加当月总收入/总支出与各自笔数
            if (isIncome) {
                totalIncome = totalIncome.add(amount);
                incomeCount++;
            } else {
                totalExpense = totalExpense.add(amount);
                expenseCount++;
            }

            // 2) 按日期（"yyyy-MM-dd"）归类累加每日收入、支出与当日净结余
            if (tx.getTransactionDate() != null) {
                String dateKey = tx.getTransactionDate().toString();
                TrendPointVO point = trendMap.computeIfAbsent(
                        dateKey,
                        k -> new TrendPointVO(k, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)
                );
                if (isIncome) {
                    point.setIncome(point.getIncome().add(amount));
                } else {
                    point.setExpense(point.getExpense().add(amount));
                }
                point.setBalance(point.getIncome().subtract(point.getExpense()));
            }

            // 3) 按收支分类归类累加金额与笔数
            Map<Long, CategoryStatVO> targetCatMap = isIncome ? incomeCatMap : expenseCatMap;
            Long catId = tx.getCategoryId() != null ? tx.getCategoryId() : -1L;
            CategoryStatVO catStat = targetCatMap.computeIfAbsent(catId, id -> {
                CategoryStatVO item = new CategoryStatVO();
                item.setCategoryId(id);
                item.setCategoryName(tx.getCategoryName() != null ? tx.getCategoryName() : "未分类");
                item.setCategoryColor(tx.getCategoryColor());
                item.setAmount(BigDecimal.ZERO);
                item.setCount(0L);
                return item;
            });
            catStat.setAmount(catStat.getAmount().add(amount));
            catStat.setCount(catStat.getCount() + 1);
        }

        // 第四步：对支出/收入分类统计列表按金额降序排序，并计算占比百分比
        List<CategoryStatVO> expenseStats = buildSortedCategoryStats(expenseCatMap, totalExpense);
        List<CategoryStatVO> incomeStats = buildSortedCategoryStats(incomeCatMap, totalIncome);

        // 第五步：在 Java 中截取前 6 条“最近收支动态”
        List<TransactionVO> recentTransactions = new ArrayList<>(records.subList(0, Math.min(6, records.size())));

        // 组装完整结果对象返回给 StatsController
        DashboardStatsVO vo = new DashboardStatsVO();
        vo.setPeriodLabel(periodLabel);
        vo.setTotalIncome(totalIncome);
        vo.setTotalExpense(totalExpense);
        vo.setBalance(totalIncome.subtract(totalExpense));
        vo.setIncomeCount(incomeCount);
        vo.setExpenseCount(expenseCount);
        vo.setTransactionCount(incomeCount + expenseCount);
        vo.setTrendList(new ArrayList<>(trendMap.values()));
        vo.setExpenseCategoryStats(expenseStats);
        vo.setIncomeCategoryStats(incomeStats);
        vo.setRecentTransactions(recentTransactions);
        return vo;
    }

    /**
     * 内部辅助方法：将分类统计 Map 转为 List，按分类金额从大到小排序，并计算每项占总金额的百分比（保留两位小数）。
     */
    private List<CategoryStatVO> buildSortedCategoryStats(Map<Long, CategoryStatVO> catMap, BigDecimal total) {
        List<CategoryStatVO> list = new ArrayList<>(catMap.values());
        list.sort((a, b) -> b.getAmount().compareTo(a.getAmount()));

        for (CategoryStatVO item : list) {
            if (total.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal pct = item.getAmount()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(total, 2, RoundingMode.HALF_UP);
                item.setPercentage(pct);
            } else {
                item.setPercentage(BigDecimal.ZERO);
            }
        }
        return list;
    }
}
