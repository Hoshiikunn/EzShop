package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.dao.SysDashboardDao;
import cn.hoshiikunn.ezshop.modules.sys.service.SysDashboardService;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.LoginTrendItemVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.SysDashboardVO;
import cn.hutool.core.date.DateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 仪表盘统计 业务实现类
 *
 * @author Hoshiikunn 2026-12-26
 */
@Service
@RequiredArgsConstructor
public class SysDashboardServiceImpl implements SysDashboardService {

    private final SysDashboardDao dashboardDao;

    private static final int TREND_DAYS = 7;

    @Override
    public SysDashboardVO getStats() {
        SysDashboardVO vo = dashboardDao.selectOverview();
        // 日界截零点 否则 >= 比较漏掉起始日上午数据
        Date today = DateUtil.beginOfDay(new Date());
        Date since = DateUtil.offsetDay(today, -(TREND_DAYS - 1));
        Map<String, LoginTrendItemVO> rowMap = dashboardDao.selectLoginTrend(since).stream()
                .collect(Collectors.toMap(LoginTrendItemVO::getDate, Function.identity()));

        List<LoginTrendItemVO> trend = new ArrayList<>(TREND_DAYS);
        for (int i = 0; i < TREND_DAYS; i++) {
            String day = DateUtil.formatDate(DateUtil.offsetDay(since, i));
            LoginTrendItemVO row = rowMap.get(day);
            if (row == null) {
                row = new LoginTrendItemVO();
                row.setDate(day);
                row.setTotal(0L);
                row.setSuccess(0L);
            }
            trend.add(row);
        }
        vo.setLoginTrend(trend);
        return vo;
    }
}
