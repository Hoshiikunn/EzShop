package cn.hoshiikunn.ezshop.modules.security.authz;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 授权缓存配置
 *
 * @author Hoshiikunn 2027-01-02
 */
@Data
@ConfigurationProperties(prefix = "authz-cache")
public class AuthzCacheProperties {

    /**
     * 快照有效期
     */
    private Duration expire = Duration.ofMinutes(10);
}
