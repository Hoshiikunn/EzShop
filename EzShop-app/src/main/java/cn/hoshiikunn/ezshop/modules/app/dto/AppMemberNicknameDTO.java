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
    @Pattern(regexp = "(?U)^\\s*(?!_)(?!.*__)(?!.*_\\s*$)(?!\\d+\\s*$)[A-Za-z0-9_\\u4e00-\\u9fa5]{2,16}\\s*$",
            message = "昵称需为 2~16 位中文、英文、数字或下划线，不能以下划线开头或结尾、含连续下划线或为纯数字")
    private String newNickname;
}
