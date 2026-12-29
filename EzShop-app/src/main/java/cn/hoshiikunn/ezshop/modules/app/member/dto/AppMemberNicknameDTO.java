package cn.hoshiikunn.ezshop.modules.app.member.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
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
    @Length(max = 50, message = "昵称长度不可超过 50 字符")
    private String newNickname;
}
