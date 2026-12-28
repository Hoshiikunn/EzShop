package cn.hoshiikunn.ezshop.modules.app.member.wechat;

import lombok.Data;

/**
 * 微信 code2session 会话结果
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
public class WeChatSession {

    /**
     * 用户唯一标识
     */
    private String openid;

    /**
     * 开放平台统一标识
     */
    private String unionid;

    /**
     * 会话密钥
     */
    private String sessionKey;
}
