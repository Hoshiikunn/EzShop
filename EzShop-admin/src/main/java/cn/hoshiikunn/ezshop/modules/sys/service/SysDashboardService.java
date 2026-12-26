package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.SysDashboardVO;

/**
 * 仪表盘统计 业务层
 *
 * @author Hoshiikunn 2026-12-26
 */
public interface SysDashboardService {

    /**
     * 统计概览 含近 7 日登录趋势
     *
     * @return 概览
     */
    SysDashboardVO getStats();
}
