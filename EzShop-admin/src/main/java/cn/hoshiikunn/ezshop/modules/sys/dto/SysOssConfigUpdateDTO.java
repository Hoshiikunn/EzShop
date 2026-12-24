package cn.hoshiikunn.ezshop.modules.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import java.io.Serializable;

/**
 * OSS配置修改参数
 *
 * @author Hoshiikunn
 * @date 2026-12-07
 */
@Data
@Schema(description = "OSS配置修改参数")
public class SysOssConfigUpdateDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "配置ID不能为空")
    private Long id;

    @Schema(description = "配置名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "配置名称为必填项")
    @Length(max = 50, message = "配置名称长度不可超过 50 字符")
    private String configName;

    @Schema(description = "服务商", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "服务商为必填项")
    @Length(max = 32, message = "服务商长度不可超过 32 字符")
    private String provider;

    @Schema(description = "接入域名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接入域名为必填项")
    @Length(max = 255, message = "接入域名长度不可超过 255 字符")
    @Pattern(regexp = "^(https?://\\S+|\\s*)$", message = "接入域名需以 http:// 或 https:// 开头")
    private String endpoint;

    @Schema(description = "地域")
    @Length(max = 64, message = "地域长度不可超过 64 字符")
    private String region;

    @Schema(description = "存储桶名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "存储桶名称为必填项")
    @Pattern(
            regexp = "^([a-z0-9][a-z0-9-]{1,61}[a-z0-9]|\\s*)$",
            message = "存储桶名称需为 3-63 位小写字母、数字或短横线，且以字母或数字开头结尾"
    )
    private String bucketName;

    @Schema(description = "对象键前缀")
    @Length(max = 255, message = "对象键前缀长度不可超过 255 字符")
    private String prefix;

    @Schema(description = "访问域名")
    @Length(max = 255, message = "访问域名长度不可超过 255 字符")
    @Pattern(regexp = "^(https?://\\S+|\\s*)$", message = "访问域名需以 http:// 或 https:// 开头")
    private String domain;

    @Schema(description = "备注")
    @Length(max = 255, message = "备注长度不可超过 255 字符")
    private String remark;
}
