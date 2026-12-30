package com.finance.service;

import com.finance.vo.DashboardStatsVO;

/**
 * 月度收支统计汇总业务层接口（Service 接口层）
 *
 * <p>【接口定位与作用】：
 * 定义系统首页“收支统计汇总”模块的月度财务统计查询能力。
 *
 * <p>【上下游关联类】：
 * - 上游调用方：{@link com.finance.controller.StatsController}
 * - 下游实现类：{@link com.finance.service.impl.StatsServiceImpl}
 */
public interface StatsService {

    /**
     * 获取指定年月的收支统计汇总数据。
     *
     * @param year  目标年份（如 2026；传 null 时默认取当前年份）
     * @param month 目标月份（1~12；传 null 时默认取当前月份）
     * @return 包含核心指标卡片、分类占比表、当月分日汇总表及 TOP5 排行的完整视图对象
     */
    DashboardStatsVO getDashboardStats(Integer year, Integer month);
}
