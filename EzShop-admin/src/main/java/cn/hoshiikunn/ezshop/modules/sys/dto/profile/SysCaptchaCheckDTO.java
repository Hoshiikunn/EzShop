package cn.hoshiikunn.ezshop.modules.sys.dto.profile;

import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 拼图验证码校验参数
 *
 * @author Hoshiikunn 2026-12-31
 */
@Data
@Schema(description = "拼图验证码校验参数")
public class SysCaptchaCheckDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "验证码ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "验证码ID为必填项")
    @Length(max = 64, message = "验证码ID格式错误")
    private String id;

    @Schema(description = "验证码拖动数据", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "验证数据为必填项")
    private ImageCaptchaTrack data;
}
