package cn.hoshiikunn.ezshop.modules.sys.vo.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;

/**
 * 拼图验证码登录令牌
 *
 * @author Hoshiikunn 2026-12-31
 */
@Data
@AllArgsConstructor
@Schema(description = "拼图验证码登录令牌")
public class SysCaptchaTokenVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "安全验证令牌")
    private String token;
}
