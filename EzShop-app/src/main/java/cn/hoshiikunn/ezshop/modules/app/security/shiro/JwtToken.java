package cn.hoshiikunn.ezshop.modules.app.security.shiro;

import org.apache.shiro.authc.AuthenticationToken;

/**
 * JWT 认证令牌
 * <p>
 * Shiro 自定义令牌载体
 *
 * @author Hoshiikunn 2026-12-28
 */
public class JwtToken implements AuthenticationToken {

    /**
     * JWT 令牌字符串
     */
    private final String token;

    public JwtToken(String token) {
        this.token = token;
    }

    @Override
    public Object getPrincipal() {
        return token;
    }

    @Override
    public Object getCredentials() {
        return token;
    }
}
