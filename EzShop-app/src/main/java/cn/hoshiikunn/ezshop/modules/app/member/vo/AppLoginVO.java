package cn.hoshiikunn.ezshop.modules.app.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 会员登录令牌信息
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@Schema(description = "会员登录令牌信息")
public class AppLoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "令牌")
    private String token;

    @Schema(description = "过期时间")
    private Date expiresAt;

    @Schema(description = "会员ID")
    private Long memberId;

    @Schema(description = "昵称")
    private String nickname;
}
