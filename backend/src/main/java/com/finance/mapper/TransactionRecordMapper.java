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
 * 收支账单明细表（{@code fin_transaction}）数据访问层接口
 *
 * <p>通过关联表 {@code fin_user_transaction} 隔离不同用户的账单数据。
 */
@Mapper
public interface TransactionRecordMapper {

    @Insert("INSERT INTO fin_transaction (category_id, type, amount, transaction_date, payment_method, remark) VALUES (#{categoryId}, #{type}, #{amount}, #{transactionDate}, #{paymentMethod}, #{remark})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(TransactionRecord record);

    @Update("UPDATE fin_transaction SET category_id = #{categoryId}, type = #{type}, amount = #{amount}, transaction_date = #{transactionDate}, payment_method = #{paymentMethod}, remark = #{remark} WHERE id = #{id}")
    int update(TransactionRecord record);

    @Delete("DELETE FROM fin_transaction WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("SELECT id, category_id, type, amount, transaction_date, payment_method, remark FROM fin_transaction WHERE id = #{id}")
    TransactionRecord findById(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM fin_transaction WHERE category_id = #{categoryId}")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 查询指定用户（通过 fin_user_transaction 关联）的全部账单及对应分类信息。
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
            INNER JOIN fin_user_transaction ut ON t.id = ut.transaction_id
            LEFT JOIN fin_category c ON t.category_id = c.id
            WHERE ut.user_id = #{userId}
            ORDER BY t.transaction_date DESC, t.id DESC
            """)
    List<TransactionVO> selectAllWithCategory(@Param("userId") Long userId);

    /**
     * 查询指定用户在某个日期区间内的全部账单及分类信息（供月度统计在 Java 内存中聚合计算）。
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
            INNER JOIN fin_user_transaction ut ON t.id = ut.transaction_id
            LEFT JOIN fin_category c ON t.category_id = c.id
            WHERE ut.user_id = #{userId}
              AND t.transaction_date >= #{startDate}
              AND t.transaction_date <= #{endDate}
            ORDER BY t.transaction_date DESC, t.id DESC
            """)
    List<TransactionVO> selectByDateRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
