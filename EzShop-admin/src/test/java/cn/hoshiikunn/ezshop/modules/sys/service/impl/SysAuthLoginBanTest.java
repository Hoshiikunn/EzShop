package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.limit.LoginLimitProperties;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysLoginDTO;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysLoginLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hoshiikunn.ezshop.utils.IpUtils;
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

import static cn.hoshiikunn.ezshop.modules.sys.enums.LoginStatusEnum.FAIL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 登录 IP 封禁拒绝 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("登录 IP 封禁拒绝")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysAuthLoginBanTest {

    private static final String IP = "1.2.3.4";

    private static final String BAN_KEY = "auth:admin:login:ban:" + IP;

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

    private SysLoginDTO dto() {
        SysLoginDTO dto = new SysLoginDTO();
        dto.setUsername("admin");
        dto.setPassword("wrongpass");
        return dto;
    }

    @Test
    @DisplayName("封禁期内直接拒绝并记录失败日志")
    void bannedIpRejected() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            when(redisUtils.getString(BAN_KEY)).thenReturn("1");

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.login(request, dto()));

            assertEquals(101002, ex.getCode());
            assertEquals("尝试次数过多，请稍后再试", ex.getMsg());
            verify(loginLogService).recordLogin(eq("admin"), eq(request), eq(FAIL),
                    eq("尝试次数过多，请稍后再试"));
            verifyNoInteractions(userService, tokenService);
        }
    }
}
