package com.finance.mapper;

import com.finance.entity.UserTransaction;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户与账单关联表（{@code fin_user_transaction}）数据访问层接口
 */
@Mapper
public interface UserTransactionMapper {

    @Insert("INSERT INTO fin_user_transaction (user_id, transaction_id) VALUES (#{userId}, #{transactionId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserTransaction userTransaction);

    /**
     * 根据账单 ID 反查其所属的用户 ID（用于修改/删除账单时做越权校验）。
     */
    @Select("SELECT user_id FROM fin_user_transaction WHERE transaction_id = #{transactionId}")
    Long findUserIdByTransactionId(@Param("transactionId") Long transactionId);

    /**
     * 统计某个用户下使用了指定分类的账单笔数（用于在分类列表中准确展示“本人已关联 X 笔账单”）。
     */
    @Select("""
            SELECT COUNT(*)
            FROM fin_transaction t
            INNER JOIN fin_user_transaction ut ON t.id = ut.transaction_id
            WHERE ut.user_id = #{userId}
              AND t.category_id = #{categoryId}
            """)
    long countByUserAndCategory(@Param("userId") Long userId, @Param("categoryId") Long categoryId);
}
