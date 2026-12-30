package cn.hoshiikunn.ezshop.modules.member.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.service.impl.AppAuthServiceImpl;
import cn.hoshiikunn.ezshop.modules.app.wechat.WeChatClient;
import cn.hoshiikunn.ezshop.modules.security.member.SecurityMember;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static cn.hoshiikunn.ezshop.result.ResultCode.UNAUTHORIZED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 会员登出 测试
 *
 * @author Hoshiikunn 2026-12-30
 */
@DisplayName("会员登出")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class AppMemberLogoutTest {

    private static final Long MEMBER_ID = 1L;

    @Mock
    private AppMemberService appMemberService;

    @Mock
    private WeChatClient weChatClient;

    @Mock
    private TokenService appTokenService;

    private AppAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AppAuthServiceImpl(appMemberService, weChatClient, appTokenService);
    }

    @Test
    @DisplayName("登出 删除当前会员令牌")
    void shouldRemoveCurrentMemberToken() {
        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.logout();
        }

        verify(appTokenService).removeToken(MEMBER_ID);
    }

    @Test
    @DisplayName("未登录登出 拒绝 401 不删令牌")
    void shouldRejectWhenNotLoggedIn() {
        BusinessException e;
        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenThrow(new BusinessException(UNAUTHORIZED));
            e = assertThrows(BusinessException.class, () -> service.logout());
        }

        assertEquals(UNAUTHORIZED.getCode(), e.getCode());
        verify(appTokenService, never()).removeToken(any());
    }
}
