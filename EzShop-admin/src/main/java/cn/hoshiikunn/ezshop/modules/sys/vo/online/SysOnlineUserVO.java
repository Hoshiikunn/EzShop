package cn.hoshiikunn.ezshop.modules.sys.vo.online;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 在线会话信息
 *
 * @author Hoshiikunn 2026-12-26
 */
@Data
@Schema(description = "在线会话信息")
public class SysOnlineUserVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "最后登录IP")
    private String lastLoginIp;

    @Schema(description = "最后登录时间")
    private Date lastLoginTime;

}
