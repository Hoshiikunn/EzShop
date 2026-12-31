package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.limit.LoginLimitProperties;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysLoginDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysAuthService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysLoginLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.LoginTokenVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuTreeVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import cn.hutool.crypto.digest.BCrypt;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.LoginStatusEnum.FAIL;
import static cn.hoshiikunn.ezshop.modules.sys.enums.LoginStatusEnum.SUCCESS;
import static cn.hoshiikunn.ezshop.modules.sys.enums.UserStatusEnum.DISABLE;
import static cn.hoshiikunn.ezshop.result.ResultCode.UNAUTHORIZED;

/**
 * 认证业务实现类
 *
 * @author Hoshiikunn 2026-10-22
 */
@Service
@RequiredArgsConstructor
public class SysAuthServiceImpl implements SysAuthService {

    private final SysUserService userService;
    private final TokenService tokenService;
    private final SysMenuService menuService;
    private final SysLoginLogService loginLogService;
    private final SysCaptchaService captchaService;
    private final RedisUtils redisUtils;
    private final LoginLimitProperties loginLimitProperties;

    private static final String LOGIN_BAN_KEY_PREFIX = "auth:admin:login:ban:";
    private static final String LOGIN_FAIL_KEY_PREFIX = "auth:admin:login:fail:";
    private static final String LOGIN_LEVEL_KEY_PREFIX = "auth:admin:login:level:";

    @Override
    public LoginTokenVO login(HttpServletRequest request, SysLoginDTO dto) {
        String username = dto.getUsername();
        String password = dto.getPassword();
        String clientIp = IpUtils.getClientIp(request);

        // 一次性验证码令牌校验
        captchaService.consumeLoginToken(dto.getCaptchaToken(), clientIp);

        // 限流检查
        if (redisUtils.getString(LOGIN_BAN_KEY_PREFIX + clientIp) != null) {
            loginLogService.recordLogin(username, request, FAIL, LOGIN_RATE_LIMITED.getMsg());
            throw new BusinessException(LOGIN_RATE_LIMITED);
        }

        // 用户不存在或密码错误
        SysUserEntitySys userEntity = userService.getUserEntityByUsername(username);
        if (userEntity == null || !BCrypt.checkpw(password, userEntity.getPassword())) {
            recordLoginFailure(clientIp);
            loginLogService.recordLogin(username, request, FAIL, USERNAME_OR_PASSWORD_ERROR.getMsg());
            throw new BusinessException(USERNAME_OR_PASSWORD_ERROR);
        }

        // 用户是否被禁用
        if (DISABLE.getValue().equals(userEntity.getStatus())) {
            loginLogService.recordLogin(username, request, FAIL, USER_DISABLED.getMsg());
            throw new BusinessException(USER_DISABLED);
        }

        Long userId = userEntity.getId();
        LoginTokenVO token = tokenService.issueToken(userId);
        // 成功登录清零案底
        redisUtils.deleteString(LOGIN_FAIL_KEY_PREFIX + clientIp);
        redisUtils.deleteString(LOGIN_LEVEL_KEY_PREFIX + clientIp);
        // 回写登录IP和登录时间
        userService.updateLastLoginInfo(clientIp, userId);
        // 写入登录日志
        loginLogService.recordLogin(userEntity.getUsername(), request, SUCCESS, "登录成功");

        return token;
    }

    /**
     * 记录登录失败
     * <p>
     * 窗口内达上限触发阶梯封禁
     *
     * @param clientIp 客户端IP
     */
    private void recordLoginFailure(String clientIp) {
        long fails = redisUtils.increment(LOGIN_FAIL_KEY_PREFIX + clientIp, loginLimitProperties.getFailWindow());
        if (fails >= loginLimitProperties.getMaxFails()) {
            long strikes = redisUtils.increment(LOGIN_LEVEL_KEY_PREFIX + clientIp, loginLimitProperties.getStrikeExpire());
            Duration ban = strikes <= 1 ? loginLimitProperties.getFirstBan() : loginLimitProperties.getRepeatBan();
            redisUtils.setString(LOGIN_BAN_KEY_PREFIX + clientIp, "1", ban);
            redisUtils.deleteString(LOGIN_FAIL_KEY_PREFIX + clientIp);
        }
    }

    @Override
    public void logout() {
        tokenService.removeToken(SecurityUser.requireUserId());
    }

    @Override
    public List<SysMenuTreeVO> getNavMenus() {
        Long userId = SecurityUser.requireUserId();
        SysUserEntitySys user = userService.getById(userId);
        if (user == null || DISABLE.getValue().equals(user.getStatus())) {
            throw new BusinessException(UNAUTHORIZED);
        }

        boolean superAdmin = IS_SUPER_ADMIN.getValue().equals(user.getIsSuperAdmin());

        return menuService.getNavMenus(userId, superAdmin);
    }
}
