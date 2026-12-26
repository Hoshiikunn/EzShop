package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.dao.SysDashboardDao;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.LoginTrendItemVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.SysDashboardVO;
import cn.hutool.core.date.DateUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 仪表盘统计 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("仪表盘统计")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysDashboardStatsTest {

    @Mock
    private SysDashboardDao dashboardDao;

    private SysDashboardServiceImpl dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new SysDashboardServiceImpl(dashboardDao);
    }

    private SysDashboardVO overview() {
        SysDashboardVO vo = new SysDashboardVO();
        vo.setUserTotal(10L);
        vo.setUserEnabled(8L);
        vo.setTodayLoginTotal(12L);
        vo.setTodayLoginSuccess(9L);
        vo.setOssFileTotal(30L);
        vo.setOssFilePendingClean(4L);
        return vo;
    }

    private LoginTrendItemVO row(String date, long total, long success) {
        LoginTrendItemVO item = new LoginTrendItemVO();
        item.setDate(date);
        item.setTotal(total);
        item.setSuccess(success);
        return item;
    }

    @Test
    @DisplayName("计数透传 趋势缺日补零且升序")
    void statsFillsMissingDays() {
        Date today = DateUtil.beginOfDay(new Date());
        String todayStr = DateUtil.formatDate(today);
        String threeDaysAgo = DateUtil.formatDate(DateUtil.offsetDay(today, -3));
        when(dashboardDao.selectOverview()).thenReturn(overview());
        when(dashboardDao.selectLoginTrend(any(Date.class)))
                .thenReturn(Arrays.asList(row(threeDaysAgo, 5L, 4L), row(todayStr, 12L, 9L)));

        SysDashboardVO vo = dashboardService.getStats();

        assertEquals(10L, vo.getUserTotal());
        assertEquals(8L, vo.getUserEnabled());
        assertEquals(12L, vo.getTodayLoginTotal());
        assertEquals(9L, vo.getTodayLoginSuccess());
        assertEquals(30L, vo.getOssFileTotal());
        assertEquals(4L, vo.getOssFilePendingClean());
        List<LoginTrendItemVO> trend = vo.getLoginTrend();
        assertEquals(7, trend.size());
        assertEquals(DateUtil.formatDate(DateUtil.offsetDay(today, -6)), trend.get(0).getDate());
        assertEquals(todayStr, trend.get(6).getDate());
        assertEquals(0L, trend.get(0).getTotal());
        assertEquals(5L, trend.get(3).getTotal());
        assertEquals(4L, trend.get(3).getSuccess());
        assertEquals(12L, trend.get(6).getTotal());
    }

    @Test
    @DisplayName("趋势无数据 7 天全零")
    void emptyTrendAllZero() {
        when(dashboardDao.selectOverview()).thenReturn(overview());
        when(dashboardDao.selectLoginTrend(any(Date.class))).thenReturn(Collections.emptyList());

        List<LoginTrendItemVO> trend = dashboardService.getStats().getLoginTrend();

        assertEquals(7, trend.size());
        for (LoginTrendItemVO item : trend) {
            assertEquals(0L, item.getTotal());
            assertEquals(0L, item.getSuccess());
        }
    }
}
