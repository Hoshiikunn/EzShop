package cn.hoshiikunn.ezshop.modules.sys.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 仪表盘信息
 *
 * @author Hoshiikunn 2026-12-26
 */
@Data
@Schema(description = "仪表盘信息")
public class SysDashboardVO {

    /**
     * 用户总数
     */
    private Long userTotal;

    /**
     * 启用用户数
     */
    private Long userEnabled;

    /**
     * 今日登录次数
     */
    private Long todayLoginTotal;

    /**
     * 今日登录成功次数
     */
    private Long todayLoginSuccess;

    /**
     * OSS 文件记录总数
     */
    private Long ossFileTotal;

    /**
     * 待清理文件数
     */
    private Long ossFilePendingClean;

    /**
     * 近 7 日登录趋势
     */
    private List<LoginTrendItemVO> loginTrend;
}
