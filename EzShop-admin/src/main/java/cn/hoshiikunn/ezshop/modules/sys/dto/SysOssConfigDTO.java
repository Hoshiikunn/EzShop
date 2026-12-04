package cn.hoshiikunn.ezshop.modules.sys.dto;

import cn.hoshiikunn.ezshop.validation.group.AddGroup;
import cn.hoshiikunn.ezshop.validation.group.UpdateGroup;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Null;
import javax.validation.constraints.Pattern;
import java.io.Serializable;

/**
 * OSS配置参数
 */
@Data
@Schema(description = "OSS配置参数")
public class SysOssConfigDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID")
    @Null(message = "配置ID必须为空", groups = AddGroup.class)
    @NotNull(message = "配置ID不能为空", groups = UpdateGroup.class)
    private Long id;

    @Schema(description = "配置名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "配置名称为必填项")
    @Length(max = 50, message = "配置名称长度不可超过 50 字符")
    private String configName;

    @Schema(description = "配置键", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "配置键为必填项", groups = AddGroup.class)
    @Null(message = "配置键不允许修改", groups = UpdateGroup.class)
    @Length(max = 64, message = "配置键长度不可超过 64 字符", groups = AddGroup.class)
    @Pattern(
            regexp = "^[a-z][a-z0-9-]{1,63}$",
            message = "配置键需以小写字母开头，只能包含小写字母、数字、短横线",
            groups = AddGroup.class
    )
    private String configKey;

    @Schema(description = "服务商", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "服务商为必填项")
    @Length(max = 32, message = "服务商长度不可超过 32 字符")
    private String provider;

    @Schema(description = "接入域名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接入域名为必填项")
    @Length(max = 255, message = "接入域名长度不可超过 255 字符")
    @Pattern(regexp = "^https?://\\S+$", message = "接入域名需以 http:// 或 https:// 开头")
    private String endpoint;

    @Schema(description = "地域")
    @Length(max = 64, message = "地域长度不可超过 64 字符")
    private String region;

    @Schema(description = "存储桶名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "存储桶名称为必填项")
    @Pattern(
            regexp = "^[a-z0-9][a-z0-9-]{1,61}[a-z0-9]$",
            message = "存储桶名称需为 3-63 位小写字母、数字或短横线，且以字母或数字开头结尾"
    )
    private String bucketName;

    @Schema(description = "对象键前缀")
    @Length(max = 255, message = "对象键前缀长度不可超过 255 字符")
    private String prefix;

    @Schema(description = "访问域名")
    @Length(max = 255, message = "访问域名长度不可超过 255 字符")
    @Pattern(regexp = "^(https?://\\S+)?$", message = "访问域名需以 http:// 或 https:// 开头")
    private String domain;

    @Schema(description = "AccessKey", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "AccessKey为必填项")
    @Length(max = 128, message = "AccessKey长度不可超过 128 字符")
    private String accessKey;

    @Schema(description = "SecretKey", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "SecretKey为必填项", groups = AddGroup.class)
    @Length(max = 255, message = "SecretKey长度不可超过 255 字符")
    private String secretKey;

    @Schema(description = "是否默认 0-否 1-是", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "是否默认为必填项")
    @Range(min = 0, max = 1, message = "是否默认取值只能为 0(否) 1(是)")
    private Integer isDefault;

    @Schema(description = "备注")
    @Length(max = 255, message = "备注长度不可超过 255 字符")
    private String remark;
}
