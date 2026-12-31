package cn.hoshiikunn.ezshop.modules.sys.dto.profile;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 账号密码登录参数
 *
 * @author Hoshiikunn 2026-10-22
 */
@Data
@Schema(description = "账号密码登录参数")
public class SysLoginDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名为必填项")
    @Length(min = 4, max = 20, message = "用户名或密码错误")
    private String username;

    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码为必填项")
    @Length(min = 6, max = 32, message = "用户名或密码错误")
    private String password;

    @Schema(description = "安全验证令牌", requiredMode = Schema.RequiredMode.REQUIRED)
    @Length(max = 64, message = "安全验证令牌格式错误")
    private String captchaToken;
}
