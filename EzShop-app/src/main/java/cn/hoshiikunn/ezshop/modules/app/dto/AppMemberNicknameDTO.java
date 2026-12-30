package cn.hoshiikunn.ezshop.modules.app.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import java.io.Serializable;

/**
 * 修改会员昵称参数
 *
 * @author Hoshiikunn 2026-12-29
 */
@Data
@Schema(description = "修改会员昵称参数")
public class AppMemberNicknameDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "新昵称", requiredMode = Schema.RequiredMode.REQUIRED)   
    @NotBlank(message = "新昵称为必填项")
    @Pattern(regexp = "^[^\\p{Cntrl}\\u200B\\uFEFF]*$", message = "昵称不可含控制字符或零宽字符")
    private String newNickname;
}
