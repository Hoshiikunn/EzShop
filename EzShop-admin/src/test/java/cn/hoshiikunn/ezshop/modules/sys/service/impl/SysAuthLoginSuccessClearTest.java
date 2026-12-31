package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.security.limit.LoginLimitProperties;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysLoginDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysLoginLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.LoginTokenVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import cn.hutool.crypto.digest.BCrypt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.http.HttpServletRequest;

import static cn.hoshiikunn.ezshop.modules.sys.enums.LoginStatusEnum.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录成功清零案底 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("登录成功清零案底")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysAuthLoginSuccessClearTest {

    private static final String IP = "1.2.3.4";

    private static final String FAIL_KEY = "auth:admin:login:fail:" + IP;

    private static final String LEVEL_KEY = "auth:admin:login:level:" + IP;

    @Mock
    private SysUserService userService;

    @Mock
    private TokenService tokenService;

    @Mock
    private SysMenuService menuService;

    @Mock
    private SysLoginLogService loginLogService;

    @Mock
    private SysCaptchaService captchaService;

    @Mock
    private RedisUtils redisUtils;

    @Mock
    private HttpServletRequest request;

    private SysAuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new SysAuthServiceImpl(userService, tokenService, menuService,
                loginLogService, captchaService, redisUtils, new LoginLimitProperties());
    }

    @Test
    @DisplayName("成功登录清零失败计数与案底并记录成功日志")
    void successClearsStrikes() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            SysUserEntitySys user = new SysUserEntitySys();
            user.setId(1L);
            user.setUsername("admin");
            user.setPassword(BCrypt.hashpw("rightpass"));
            user.setStatus(1);
            when(userService.getUserEntityByUsername("admin")).thenReturn(user);
            LoginTokenVO token = new LoginTokenVO();
            when(tokenService.issueToken(1L)).thenReturn(token);

            SysLoginDTO dto = new SysLoginDTO();
            dto.setUsername("admin");
            dto.setPassword("rightpass");

            assertSame(token, authService.login(request, dto));
            verify(redisUtils).deleteString(FAIL_KEY);
            verify(redisUtils).deleteString(LEVEL_KEY);
            verify(loginLogService).recordLogin(eq("admin"), eq(request), eq(SUCCESS), eq("登录成功"));
        }
    }
}
