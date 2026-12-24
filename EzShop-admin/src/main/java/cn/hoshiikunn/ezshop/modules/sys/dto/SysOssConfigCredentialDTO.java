package cn.hoshiikunn.ezshop.modules.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * OSS配置更换凭证参数
 *
 * @author Hoshiikunn
 * @date 2026-12-07
 */
@Data
@Schema(description = "OSS配置更换凭证参数")
public class SysOssConfigCredentialDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "配置ID不能为空")
    private Long id;

    @Schema(description = "AccessKey")
    @Length(max = 128, message = "AccessKey长度不可超过 128 字符")
    private String accessKey;

    @Schema(description = "SecretKey")
    @Length(max = 255, message = "SecretKey长度不可超过 255 字符")
    private String secretKey;
}
