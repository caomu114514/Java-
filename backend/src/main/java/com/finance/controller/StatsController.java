package com.finance.controller;

import com.finance.common.Result;
import com.finance.service.StatsService;
import com.finance.vo.DashboardStatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 月度收支统计汇总看板 REST 接口控制器（Controller 控制层）
 *
 * <p>【类定位与作用】：
 * 专门为系统默认首页“收支统计汇总”（{@code DashboardView.vue}）提供按月聚合的统计数据接口。
 *
 * <p>【上下游关联总览】：
 * - 上游前端调用方：{@code DashboardView.vue} 的 {@code fetchDashboard()} -> {@code frontend/src/api/finance.js} 的 {@code statsApi.dashboard(params)}。
 * - 下游业务层：{@link StatsService}（实现类为 {@link com.finance.service.impl.StatsServiceImpl}）。
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    /**
     * 查询指定月份的收支统计汇总数据接口：{@code GET /api/stats/dashboard}。
     *
     * <p>【请求示例】：
     * {@code GET /api/stats/dashboard?year=2026&month=12}
     *
     * <p>【前后端调用链】：
     * 前端进入首页、切换月份选择器、或在顶栏“记一笔”保存账单后触发 {@code finance-record-updated} 事件
     * -> 都会调用本接口 -> {@link StatsService#getDashboardStats(Integer, Integer)} 实时重新汇总并返回该月统计数据。
     *
     * @param year  目标年份（可选，不传默认取当前年）
     * @param month 目标月份 1~12（可选，不传默认取当前月）
     * @return 当月统计看板完整汇总视图对象
     */
    @GetMapping("/dashboard")
    public Result<DashboardStatsVO> dashboard(
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "month", required = false) Integer month) {
        return Result.success(statsService.getDashboardStats(year, month));
    }
}
