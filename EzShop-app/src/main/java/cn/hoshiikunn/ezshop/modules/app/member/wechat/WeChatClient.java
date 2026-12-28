package cn.hoshiikunn.ezshop.modules.app.member.wechat;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.WECHAT_LOGIN_FAILED;

/**
 * 微信接口客户端
 *
 * @author Hoshiikunn 2026-12-28
 */
@Component
@RequiredArgsConstructor
public class WeChatClient {

    private final WeChatProperties properties;

    private static final String CODE2SESSION_URL = "https://api.weixin.qq.com/sns/jscode2session";
    private static final int TIMEOUT_MILLIS = 5000;

    /**
     * 登录凭证换取会话
     *
     * @param code wx.login 临时凭证
     * @return 会话结果
     */
    public WeChatSession code2Session(String code) {
        String url = StrUtil.format("{}?appid={}&secret={}&js_code={}&grant_type=authorization_code",
                CODE2SESSION_URL, properties.getAppid(), properties.getSecret(), code);
        String body = HttpUtil.get(url, TIMEOUT_MILLIS);
        JSONObject json = JSONUtil.parseObj(body);

        Integer errcode = json.getInt("errcode");
        if (errcode != null && errcode != 0) {
            throw new BusinessException(WECHAT_LOGIN_FAILED);
        }
        String openid = json.getStr("openid");
        if (StrUtil.isBlank(openid)) {
            throw new BusinessException(WECHAT_LOGIN_FAILED);
        }

        WeChatSession session = new WeChatSession();
        session.setOpenid(openid);
        session.setUnionid(json.getStr("unionid"));
        session.setSessionKey(json.getStr("session_key"));
        return session;
    }
}
