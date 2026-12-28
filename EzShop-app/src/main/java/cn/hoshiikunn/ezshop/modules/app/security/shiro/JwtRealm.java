package cn.hoshiikunn.ezshop.modules.app.security.shiro;

import cn.hoshiikunn.ezshop.modules.app.member.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.member.enums.MemberStatusEnum;
import cn.hoshiikunn.ezshop.modules.app.member.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.security.token.TokenService;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.authc.AuthenticationInfo;
import org.apache.shiro.authc.AuthenticationToken;
import org.apache.shiro.authc.ExpiredCredentialsException;
import org.apache.shiro.authc.SimpleAuthenticationInfo;
import org.apache.shiro.authz.AuthorizationInfo;
import org.apache.shiro.authz.SimpleAuthorizationInfo;
import org.apache.shiro.realm.AuthorizingRealm;
import org.apache.shiro.subject.PrincipalCollection;
import org.springframework.stereotype.Component;

/**
 * 会员端校验核心
 * <p>
 * 认证返回 memberId 主体
 *
 * @author Hoshiikunn 2026-12-28
 */
@Component
@RequiredArgsConstructor
public class JwtRealm extends AuthorizingRealm {

    private final TokenService appTokenService;

    private final AppMemberService appMemberService;

    @Override
    public boolean supports(AuthenticationToken token) {
        return token instanceof JwtToken;
    }

    @Override
    protected AuthenticationInfo doGetAuthenticationInfo(AuthenticationToken authenticationToken) {
        String jwt = (String) authenticationToken.getPrincipal();
        Long memberId = appTokenService.verifyToken(jwt);
        if (memberId == null || !isActiveMember(appMemberService.getById(memberId))) {
            throw new ExpiredCredentialsException();
        }
        // principal 放 memberId
        return new SimpleAuthenticationInfo(memberId, jwt, getName());
    }

    @Override
    protected AuthorizationInfo doGetAuthorizationInfo(PrincipalCollection principals) {
        // 会员端无 RBAC，不授予角色与权限
        return new SimpleAuthorizationInfo();
    }

    /**
     * 是否为活跃会员
     *
     * @param member 会员实体
     * @return 存在且启用返回 {@code true}
     */
    private boolean isActiveMember(AppMemberEntity member) {
        return member != null && MemberStatusEnum.ENABLE.getValue().equals(member.getStatus());
    }
}
