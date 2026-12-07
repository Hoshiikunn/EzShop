package cn.hoshiikunn.ezshop.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * OSS配置列表
 */
@Data
@Schema(description = "OSS配置列表")
public class SysOssConfigListVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID")
    private Long id;

    @Schema(description = "配置名称")
    private String configName;

    @Schema(description = "配置键")
    private String configKey;

    @Schema(description = "服务商")
    private String provider;

    @Schema(description = "接入域名")
    private String endpoint;

    @Schema(description = "存储桶名称")
    private String bucketName;

    @Schema(description = "AccessKey")
    private String accessKey;

    @Schema(description = "状态 0-禁用 1-启用")
    private Integer status;

    @Schema(description = "更新时间")
    private Date updateTime;
}
