package cn.hoshiikunn.ezshop.modules.sys.vo.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 登录趋势项信息
 *
 * @author Hoshiikunn 2026-12-26
 */
@Data
@Schema(description = "登录趋势项信息")
public class LoginTrendItemVO {

    /**
     * 日期 yyyy-MM-dd
     */
    private String date;

    /**
     * 当日登录次数
     */
    private Long total;

    /**
     * 当日成功次数
     */
    private Long success;
}
