package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 强制下线 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("强制下线")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOnlineKickTest {

    private static final Long OPERATOR_ID = 99L;

    private static final Long TARGET_ID = 1L;

    @Mock
    private TokenService tokenService;

    @Mock
    private SysUserService userService;

    private SysOnlineServiceImpl onlineService;

    @BeforeEach
    void setUp() {
        onlineService = new SysOnlineServiceImpl(tokenService, userService);
    }

    private SysUserEntitySys target(int superAdmin) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(TARGET_ID);
        user.setUsername("admin");
        user.setIsSuperAdmin(superAdmin);
        return user;
    }

    @Test
    @DisplayName("禁止强制下线当前登录账号")
    void selfKickForbidden() {
        try (MockedStatic<SecurityUser> securityUser = mockStatic(SecurityUser.class)) {
            securityUser.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> onlineService.kick(OPERATOR_ID));

            assertEquals(101003, ex.getCode());
            assertEquals("不能强制下线当前登录账号", ex.getMsg());
            verifyNoInteractions(userService, tokenService);
        }
    }

    @Test
    @DisplayName("禁止强制下线超级管理员")
    void superAdminKickForbidden() {
        try (MockedStatic<SecurityUser> securityUser = mockStatic(SecurityUser.class)) {
            securityUser.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
            when(userService.getById(TARGET_ID)).thenReturn(target(1));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> onlineService.kick(TARGET_ID));

            assertEquals(101004, ex.getCode());
            assertEquals("不可强制下线超级管理员", ex.getMsg());
            verify(tokenService, never()).removeToken(TARGET_ID);
        }
    }

    @Test
    @DisplayName("普通用户强制下线删除令牌")
    void normalKickRemovesToken() {
        try (MockedStatic<SecurityUser> securityUser = mockStatic(SecurityUser.class)) {
            securityUser.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
            when(userService.getById(TARGET_ID)).thenReturn(target(0));

            onlineService.kick(TARGET_ID);

            verify(tokenService).removeToken(TARGET_ID);
        }
    }

    @Test
    @DisplayName("用户不存在静默幂等")
    void missingUserSilent() {
        try (MockedStatic<SecurityUser> securityUser = mockStatic(SecurityUser.class)) {
            securityUser.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
            when(userService.getById(TARGET_ID)).thenReturn(null);

            onlineService.kick(TARGET_ID);

            verify(tokenService, never()).removeToken(TARGET_ID);
        }
    }
}
