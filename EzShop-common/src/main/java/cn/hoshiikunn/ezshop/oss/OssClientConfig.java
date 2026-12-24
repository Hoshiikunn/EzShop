package cn.hoshiikunn.ezshop.oss;

import lombok.Data;

/**
 * OSS 客户端配置类
 * <p>
 * 由各服务的 {@link OssConfigProvider} 实现取出并解密后组装
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Data
public class OssClientConfig {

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
     * AccessKey
     */
    private String accessKey;

    /**
     * SecretKey
     */
    private String secretKey;

    /**
     * 对象键前缀
     */
    private String prefix;

    /**
     * 访问域名
     */
    private String domain;
}