package cn.hoshiikunn.ezshop.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * OSS配置详情 VO
 *
 * @author Hoshiikunn
 * @date 2026-12-02
 */
@Data
@Schema(description = "OSS配置信息")
public class SysOssConfigInfoVO implements Serializable {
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

    @Schema(description = "地域")
    private String region;

    @Schema(description = "存储桶名称")
    private String bucketName;

    @Schema(description = "对象键前缀")
    private String prefix;

    @Schema(description = "访问域名")
    private String domain;

    @Schema(description = "AccessKey")
    private String accessKey;

    @Schema(description = "SecretKey")
    private String secretKey;

    @Schema(description = "状态 0-禁用 1-启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private Date createTime;

    @Schema(description = "更新时间")
    private Date updateTime;
}
