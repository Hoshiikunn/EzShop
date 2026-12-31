package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.limit.LoginLimitProperties;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysLoginDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysCaptchaService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysLoginLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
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
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录失败阶梯封禁 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("登录失败阶梯封禁")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysAuthLoginFailEscalationTest {

    private static final String IP = "1.2.3.4";

    private static final String FAIL_KEY = "auth:admin:login:fail:" + IP;

    private static final String LEVEL_KEY = "auth:admin:login:level:" + IP;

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

    private SysLoginDTO dto(String password) {
        SysLoginDTO dto = new SysLoginDTO();
        dto.setUsername("admin");
        dto.setPassword(password);
        return dto;
    }

    @Test
    @DisplayName("未达上限只计数不封禁")
    void belowThresholdNoBan() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            when(userService.getUserEntityByUsername("admin")).thenReturn(null);
            when(redisUtils.increment(FAIL_KEY, Duration.ofMinutes(1))).thenReturn(4L);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.login(request, dto("wrongpass")));

            assertEquals(101001, ex.getCode());
            verify(redisUtils, never()).setString(anyString(), anyString(), any(Duration.class));
        }
    }

    @Test
    @DisplayName("首次达上限封禁10分钟并清空失败计数")
    void firstStrikeBansTenMinutes() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            when(userService.getUserEntityByUsername("admin")).thenReturn(null);
            when(redisUtils.increment(FAIL_KEY, Duration.ofMinutes(1))).thenReturn(5L);
            when(redisUtils.increment(LEVEL_KEY, Duration.ofHours(24))).thenReturn(1L);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.login(request, dto("wrongpass")));

            assertEquals(101001, ex.getCode());
            verify(redisUtils).setString(BAN_KEY, "1", Duration.ofMinutes(10));
            verify(redisUtils).deleteString(FAIL_KEY);
        }
    }

    @Test
    @DisplayName("再次达上限封禁24小时")
    void secondStrikeBansTwentyFourHours() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            when(userService.getUserEntityByUsername("admin")).thenReturn(null);
            when(redisUtils.increment(FAIL_KEY, Duration.ofMinutes(1))).thenReturn(5L);
            when(redisUtils.increment(LEVEL_KEY, Duration.ofHours(24))).thenReturn(2L);

            assertThrows(BusinessException.class, () -> authService.login(request, dto("wrongpass")));

            verify(redisUtils).setString(BAN_KEY, "1", Duration.ofHours(24));
        }
    }

    @Test
    @DisplayName("禁用分支不计失败次数")
    void disabledNotCounted() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            SysUserEntitySys user = new SysUserEntitySys();
            user.setUsername("admin");
            user.setPassword(BCrypt.hashpw("rightpass"));
            user.setStatus(0);
            when(userService.getUserEntityByUsername("admin")).thenReturn(user);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> authService.login(request, dto("rightpass")));

            assertEquals(102009, ex.getCode());
            verify(redisUtils, never()).increment(anyString(), any(Duration.class));
        }
    }
}
