package cn.hoshiikunn.ezshop.modules.member.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.service.impl.AppAuthServiceImpl;
import cn.hoshiikunn.ezshop.modules.app.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.modules.app.wechat.WeChatClient;
import cn.hoshiikunn.ezshop.modules.app.wechat.WeChatSession;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import org.springframework.dao.DuplicateKeyException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import javax.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员微信登录 测试
 *
 * @author Hoshiikunn 2026-12-28
 */
@DisplayName("会员微信登录")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class AppMemberLoginTest {

    private static final String OPENID = "openid-001";

    @Mock
    private AppMemberService appMemberService;

    @Mock
    private WeChatClient weChatClient;

    @Mock
    private TokenService appTokenService;

    @Mock
    private HttpServletRequest request;

    private AppAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AppAuthServiceImpl(appMemberService, weChatClient, appTokenService);
    }

    private WeChatSession session() {
        WeChatSession session = new WeChatSession();
        session.setOpenid(OPENID);
        return session;
    }

    private AppMemberEntity member(int status) {
        AppMemberEntity member = new AppMemberEntity();
        member.setId(1L);
        member.setOpenid(OPENID);
        member.setNickname("小明");
        member.setStatus(status);
        return member;
    }

    private AppLoginVO tokenVO() {
        AppLoginVO vo = new AppLoginVO();
        vo.setToken("token-xyz");
        return vo;
    }

    @Test
    @DisplayName("新会员自动注册并签发令牌")
    void newMemberRegisters() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn("1.2.3.4");
            when(weChatClient.code2Session("code")).thenReturn(session());
            when(appMemberService.getByOpenid(OPENID)).thenReturn(null);
            when(appMemberService.save(any(AppMemberEntity.class))).thenAnswer(invocation -> {
                AppMemberEntity entity = invocation.getArgument(0);
                entity.setId(1L);
                return true;
            });
            when(appTokenService.issueToken(1L)).thenReturn(tokenVO());
            when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

            AppLoginVO vo = service.login("code", request);

            assertEquals("token-xyz", vo.getToken());
            assertEquals(1L, vo.getMemberId());
            assertEquals("微信用户", vo.getNickname());
            ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
            verify(appMemberService).save(captor.capture());
            assertEquals(OPENID, captor.getValue().getOpenid());
            assertEquals(1, captor.getValue().getStatus());
        }
    }

    @Test
    @DisplayName("并发首登 撞唯一索引重查后正常登录")
    void concurrentFirstLoginRecovers() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn("1.2.3.4");
            when(weChatClient.code2Session("code")).thenReturn(session());
            when(appMemberService.getByOpenid(OPENID)).thenReturn(null).thenReturn(member(1));
            when(appMemberService.save(any(AppMemberEntity.class)))
                    .thenThrow(new DuplicateKeyException("uk_openid"));
            when(appTokenService.issueToken(1L)).thenReturn(tokenVO());
            when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

            AppLoginVO vo = service.login("code", request);

            assertEquals("token-xyz", vo.getToken());
            assertEquals(1L, vo.getMemberId());
            assertEquals("小明", vo.getNickname());
            verify(appMemberService, times(2)).getByOpenid(OPENID);
        }
    }

    @Test
    @DisplayName("老会员直接登录不重复注册")
    void existingMemberLogin() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn("1.2.3.4");
            when(weChatClient.code2Session("code")).thenReturn(session());
            when(appMemberService.getByOpenid(OPENID)).thenReturn(member(1));
            when(appTokenService.issueToken(1L)).thenReturn(tokenVO());
            when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

            AppLoginVO vo = service.login("code", request);

            assertEquals("小明", vo.getNickname());
            verify(appMemberService, never()).save(any(AppMemberEntity.class));
        }
    }

    @Test
    @DisplayName("禁用会员拒绝登录")
    void disabledMemberRejected() {
        when(weChatClient.code2Session("code")).thenReturn(session());
        when(appMemberService.getByOpenid(OPENID)).thenReturn(member(0));

        BusinessException e = assertThrows(BusinessException.class, () -> service.login("code", request));

        assertEquals(201002, e.getCode());
        verify(appTokenService, never()).issueToken(any());
    }
}
