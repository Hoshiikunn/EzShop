package cn.hoshiikunn.ezshop.modules.security.limit;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 登录限流配置
 *
 * @author Hoshiikunn 2026-12-25
 */
@Data
@ConfigurationProperties(prefix = "login-limit")
public class LoginLimitProperties {

    /**
     * 失败计数窗口
     */
    private Duration failWindow = Duration.ofMinutes(1);

    /**
     * 窗口内失败次数上限 达到即封禁
     */
    private int maxFails = 5;

    /**
     * 首次封禁时长
     */
    private Duration firstBan = Duration.ofMinutes(10);

    /**
     * 再次封禁时长
     */
    private Duration repeatBan = Duration.ofHours(24);

    /**
     * 封禁案底保留时长
     */
    private Duration strikeExpire = Duration.ofHours(24);
}
