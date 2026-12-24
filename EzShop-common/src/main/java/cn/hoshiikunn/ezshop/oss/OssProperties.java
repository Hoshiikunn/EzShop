package cn.hoshiikunn.ezshop.oss;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * OSS 配置属性类
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Data
@Component
@ConfigurationProperties(prefix = "oss")
public class OssProperties {

    /**
     * 介质上传约束
     */
    private Map<OssMediaTypeEnum, MediaConstraint> uploadConstraint = new EnumMap<>(OssMediaTypeEnum.class);

    /**
     * 签名 URL 有效期
     * <p>
     * 默认 1h
     */
    private Duration urlExpire = Duration.ofHours(1);

    /**
     * 介质约束项
     */
    @Data
    public static class MediaConstraint {

        /**
         * 最大文件大小
         */
        private DataSize maxSize;

        /**
         * 最长时长
         */
        private Duration maxDuration;

        /**
         * 扩展名白名单
         */
        private List<String> allowedTypes;
    }
}