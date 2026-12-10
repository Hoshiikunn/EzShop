package cn.hoshiikunn.ezshop.modules.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * OSS 服务商枚举类
 */
@Getter
@AllArgsConstructor
public enum SysOssProviderEnum {

    /**
     * 阿里云
     */
    ALIYUN("aliyun"),

    /**
     * 腾讯云
     */
    QCLOUD("qcloud"),

    /**
     * 华为云
     */
    HUAWEI("huawei"),

    /**
     * 七牛云
     */
    QINIU("qiniu"),

    /**
     * MinIO
     */
    MINIO("minio");

    private final String value;

    /**
     * 按取值解析服务商
     *
     * @param value 服务商取值
     * @return 服务商枚举 不匹配返回 null
     */
    public static SysOssProviderEnum fromValue(String value) {
        for (SysOssProviderEnum provider : values()) {
            if (provider.getValue().equals(value)) {
                return provider;
            }
        }
        return null;
    }
}
