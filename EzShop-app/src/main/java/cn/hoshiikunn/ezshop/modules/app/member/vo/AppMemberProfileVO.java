package cn.hoshiikunn.ezshop.modules.app.member.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 会员个人资料
 *
 * @author Hoshiikunn 2026-12-29
 */
@Data
@Schema(description = "会员个人资料")
public class AppMemberProfileVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "会员ID")
    private Long memberId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像签名访问 URL")
    private String avatarKey;
}
