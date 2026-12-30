package com.finance.mapper;

import com.finance.entity.TransactionRecord;
import com.finance.vo.TransactionVO;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * 收支账单明细表（{@code fin_transaction}）数据访问层接口（极简纯 SQL 注解版 MyBatis Mapper）
 *
 * <p>【设计理念】：
 * 数据库只做最基础的数据存取与表连接（不含任何 {@code <script><if>}、{@code CASE WHEN}、{@code COALESCE}、{@code GROUP BY}、{@code DATE_FORMAT} 等数据库端判断和复杂函数）。
 * 所有的多条件筛选、收支金额分类累加、按日/按月分组汇总、按分类统计占比、TOP 5 排序截取及分页计算，
 * 全部移入 Java 业务层（{@link com.finance.service.impl.TransactionServiceImpl} 和 {@link com.finance.service.impl.StatsServiceImpl}）用标准 Java 代码实现。
 *
 * <p>【与哪些类的方法有联系】：
 * 1. {@link com.finance.service.impl.TransactionServiceImpl}：调用 {@code insert}、{@code update}、{@code deleteById}、{@code findById}、{@code selectAllWithCategory}。
 * 2. {@link com.finance.service.impl.CategoryServiceImpl}：删除分类前调用 {@link #countByCategoryId(Long)} 检查是否有账单正在使用该分类。
 * 3. {@link com.finance.service.impl.StatsServiceImpl}：调用 {@link #selectByDateRange(LocalDate, LocalDate)} 查出指定周期内的全部账单，在 Java 内存中完成所有统计汇总。
 */
@Mapper
public interface TransactionRecordMapper {

    /**
     * 新增插入一条账单记录，并将自增主键 ID 回填到 {@code record.id}。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.TransactionServiceImpl#createTransaction(com.finance.dto.TransactionRequest)}
     */
    @Insert("INSERT INTO fin_transaction (category_id, type, amount, transaction_date, payment_method, remark) VALUES (#{categoryId}, #{type}, #{amount}, #{transactionDate}, #{paymentMethod}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TransactionRecord record);

    /**
     * 根据主键 ID 更新一条账单记录。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.TransactionServiceImpl#updateTransaction(Long, com.finance.dto.TransactionRequest)}
     */
    @Update("UPDATE fin_transaction SET category_id = #{categoryId}, type = #{type}, amount = #{amount}, transaction_date = #{transactionDate}, payment_method = #{paymentMethod}, remark = #{remark} WHERE id = #{id}")
    int update(TransactionRecord record);

    /**
     * 根据主键 ID 删除一条账单记录。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.TransactionServiceImpl#deleteTransaction(Long)}
     */
    @Delete("DELETE FROM fin_transaction WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    /**
     * 根据主键 ID 查询单条原始账单实体。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.TransactionServiceImpl#updateTransaction}（修改前检查该账单是否存在）
     */
    @Select("SELECT id, category_id, type, amount, transaction_date, payment_method, remark FROM fin_transaction WHERE id = #{id}")
    TransactionRecord findById(@Param("id") Long id);

    /**
     * 统计指定分类 ID 下关联的账单记录条数。
     *
     * <p>【谁调用了此方法】：
     * - {@link com.finance.service.impl.CategoryServiceImpl#listCategories(String)}：填充分类卡片上的“已关联 X 笔账单”；
     * - {@link com.finance.service.impl.CategoryServiceImpl#deleteCategory(Long)}：删除分类前校验是否大于 0，大于 0 则禁止删除。
     */
    @Select("SELECT COUNT(*) FROM fin_transaction WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 查询全部账单列表，并通过 {@code LEFT JOIN fin_category} 关联带出分类名称、图标与颜色（按记账日期和 ID 倒序排列）。
     *
     * <p>【职责划分】：
     * SQL 只负责把账单和分类名称连表查出来，不做任何复杂 {@code if} 拼接；
     * 后续按收支类型、分类、支付方式、起止日期、金额区间、关键词的判断过滤与分页截取，
     * 全部在 {@link com.finance.service.impl.TransactionServiceImpl#pageTransactions} 的 Java 代码中执行。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.TransactionServiceImpl#pageTransactions(com.finance.dto.TransactionQuery)}
     */
    @Select("""
            SELECT
                t.id,
                t.category_id,
                c.name AS category_name,
                c.icon AS category_icon,
                c.color AS category_color,
                t.type,
                t.amount,
                t.transaction_date,
                t.payment_method,
                t.remark
            FROM fin_transaction t
            LEFT JOIN fin_category c ON t.category_id = c.id
            ORDER BY t.transaction_date DESC, t.id DESC
            """)
    List<TransactionVO> selectAllWithCategory();

    /**
     * 查询指定起止日期区间（{@code startDate} ~ {@code endDate}）内的账单列表（关联带出分类信息，按日期倒序）。
     *
     * <p>【职责划分】：
     * 统计汇总模块只需调用这一条简单的连表查询 SQL 取出当月（或当年）的账单明细列表，
     * 随后的总收入/总支出累加、分日/分月汇总、各分类占比汇总和最近 6 笔截取，
     * 全部在 {@link com.finance.service.impl.StatsServiceImpl#getDashboardStats} 中用纯 Java 代码完成。
     *
     * <p>【谁调用了此方法】：
     * {@link com.finance.service.impl.StatsServiceImpl#getDashboardStats(String, Integer, Integer)}
     */
    @Select("""
            SELECT
                t.id,
                t.category_id,
                c.name AS category_name,
                c.icon AS category_icon,
                c.color AS category_color,
                t.type,
                t.amount,
                t.transaction_date,
                t.payment_method,
                t.remark
            FROM fin_transaction t
            LEFT JOIN fin_category c ON t.category_id = c.id
            WHERE t.transaction_date >= #{startDate}
              AND t.transaction_date <= #{endDate}
            ORDER BY t.transaction_date DESC, t.id DESC
            """)
    List<TransactionVO> selectByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
