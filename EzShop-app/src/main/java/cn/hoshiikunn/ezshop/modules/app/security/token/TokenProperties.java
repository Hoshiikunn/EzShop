package cn.hoshiikunn.ezshop.modules.app.security.token;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 会员令牌配置
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@ConfigurationProperties(prefix = "app.token")
public class TokenProperties {

    /**
     * 签名密钥
     */
    private String secret;

    /**
     * 令牌有效期
     */
    private Duration expire = Duration.ofHours(8);
}
