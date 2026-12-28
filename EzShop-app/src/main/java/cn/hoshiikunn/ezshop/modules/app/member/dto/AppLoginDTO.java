package cn.hoshiikunn.ezshop.modules.app.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 会员微信登录参数
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@Schema(description = "会员微信登录参数")
public class AppLoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "wx.login 取得的临时凭证", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "登录凭证为必填项")
    private String code;
}
