package cn.hoshiikunn.ezshop.modules.sys.dao;

import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.LoginTrendItemVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.dashboard.SysDashboardVO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Date;
import java.util.List;

/**
 * 仪表盘数据访问层
 *
 * @author Hoshiikunn 2026-12-26
 */
@Mapper
public interface SysDashboardDao {

    /**
     * 统计概览 用户/今日登录/OSS 文件一次取回
     */
    SysDashboardVO selectOverview();

    /**
     * 登录趋势 按日聚合
     *
     * @param since 起始日期(含)
     */
    List<LoginTrendItemVO> selectLoginTrend(Date since);
}
