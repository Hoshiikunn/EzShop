package cn.hoshiikunn.ezshop.modules.app.security.token;

import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;

/**
 * 会员令牌业务层
 *
 * @author Hoshiikunn 2026-12-28
 */
public interface TokenService {

    /**
     * 签发令牌
     *
     * @param memberId 会员ID
     * @return 令牌信息
     */
    AppLoginVO issueToken(Long memberId);

    /**
     * 校验令牌
     *
     * @param token 令牌字符串
     * @return 会员ID；无效返回 null
     */
    Long verifyToken(String token);

    /**
     * 移除令牌（登出/强制下线）
     *
     * @param memberId 会员ID
     */
    void removeToken(Long memberId);
}
