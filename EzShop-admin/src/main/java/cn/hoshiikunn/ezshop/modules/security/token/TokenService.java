package cn.hoshiikunn.ezshop.modules.security.token;

import cn.hoshiikunn.ezshop.modules.sys.vo.profile.LoginTokenVO;

import java.util.Set;

/**
 * 令牌业务层
 *
 * @author Hoshiikunn 2026-10-22
 */
public interface TokenService {

    /**
     * 签发令牌
     * <p>
     * 签发JWT令牌并存储redis
     *
     * @param userId 用户ID
     * @return 登录令牌
     */
    LoginTokenVO issueToken(Long userId);

    /**
     * 校验令牌
     *
     * @param token JWT 令牌
     * @return 有效返回 {@code userId}
     * <p>
     * 篡改 / 过期 / 登出 / 无效 返回 {@code null}
     */
    Long verifyToken(String token);

    /**
     * 移除令牌
     * <p>
     * 登出 / 失效指定用户的令牌
     *
     * @param userId 用户ID
     */
    void removeToken(Long userId);

    /**
     * 当前在线用户ID集合
     *
     * @return 用户ID集合
     */
    Set<Long> listOnlineUserIds();
}
