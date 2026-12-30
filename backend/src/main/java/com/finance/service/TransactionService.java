package com.finance.service;

import com.finance.dto.TransactionQuery;
import com.finance.dto.TransactionRequest;
import com.finance.vo.PageVO;
import com.finance.vo.TransactionVO;

/**
 * 收支账单明细业务层接口（Service 接口层）
 *
 * <p>【接口定位与作用】：
 * 定义收支账单模块的核心业务方法：多条件组合筛选分页查询（含筛选收支总额统计）、新增账单、编辑账单、删除账单。
 *
 * <p>【上下游关联类】：
 * - 上游调用方：{@link com.finance.controller.TransactionController}
 * - 下游实现类：{@link com.finance.service.impl.TransactionServiceImpl}
 */
public interface TransactionService {

    /**
     * 按组合条件分页查询账单列表，并汇总当前筛选条件下的总收入与总支出。
     */
    PageVO<TransactionVO> pageTransactions(TransactionQuery query);

    /**
     * 新增一条收支账单记录（含分类存在性及收支类型一致性校验）。
     */
    void createTransaction(TransactionRequest request);

    /**
     * 根据 ID 修改一条已有的收支账单记录。
     */
    void updateTransaction(Long id, TransactionRequest request);

    /**
     * 根据 ID 删除一条收支账单记录。
     */
    void deleteTransaction(Long id);
}
