package cn.hoshiikunn.ezshop.modules.app.member.wechat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 微信小程序配置
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@ConfigurationProperties(prefix = "wechat")
public class WeChatProperties {

    /**
     * 小程序 appid
     */
    private String appid;

    /**
     * 小程序 secret
     */
    private String secret;
}
