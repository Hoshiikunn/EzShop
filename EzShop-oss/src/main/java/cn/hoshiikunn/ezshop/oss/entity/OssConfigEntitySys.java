package cn.hoshiikunn.ezshop.oss.entity;

import cn.hoshiikunn.ezshop.base.SysBaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * OSS 配置实体类
 *
 * @author Hoshiikunn 2026-12-29
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_oss_config")
public class OssConfigEntitySys extends SysBaseEntity {

    /**
     * 配置键
     */
    private String configKey;

    /**
     * 服务商
     */
    private String provider;

    /**
     * 接入域名
     */
    private String endpoint;

    /**
     * 地域
     */
    private String region;

    /**
     * 存储桶名称
     */
    private String bucketName;

    /**
     * 对象键前缀
     */
    private String prefix;

    /**
     * 访问域名
     */
    private String domain;

    /**
     * AccessKey
     */
    private String accessKey;

    /**
     * SecretKey（加密存储）
     */
    private String secretKey;

    /**
     * 状态 0-禁用 1-启用
     */
    private Integer status;
}
