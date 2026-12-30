package cn.hoshiikunn.ezshop.modules.member.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.dto.AppMemberNicknameDTO;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.service.AppMemberService;
import cn.hoshiikunn.ezshop.modules.app.service.impl.AppProfileServiceImpl;
import cn.hoshiikunn.ezshop.modules.security.member.SecurityMember;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.core.util.StrUtil;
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

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.result.ResultCode.BAD_REQUEST;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 会员修改昵称 测试
 *
 * @author Hoshiikunn 2026-12-29
 */
@DisplayName("会员修改昵称")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class AppMemberChangeNicknameTest {

    private static final Long MEMBER_ID = 1L;

    @Mock
    private AppMemberService appMemberService;

    @Mock
    private OssUploadService ossUploadService;

    private AppProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AppProfileServiceImpl(appMemberService, ossUploadService);
    }

    @Test
    @DisplayName("修改成功 仅更新昵称")
    void shouldUpdateNickname() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto("新昵称"));
        }

        ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
        verify(appMemberService).updateById(captor.capture());
        assertEquals(MEMBER_ID, captor.getValue().getId());
        assertEquals("新昵称", captor.getValue().getNickname());
    }

    @Test
    @DisplayName("昵称未变化 直接返回不更新")
    void shouldSkipWhenNicknameUnchanged() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("新昵称"));

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto("新昵称"));
        }

        verify(appMemberService, never()).updateById(any(AppMemberEntity.class));
    }

    @Test
    @DisplayName("会员不存在 拒绝")
    void shouldThrowWhenMemberMissing() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(null);

        BusinessException e;
        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeNickname(dto("新昵称")));
        }

        assertEquals(MEMBER_NOT_FOUND.getCode(), e.getCode());
        assertEquals(MEMBER_NOT_FOUND.getMsg(), e.getMsg());
        verify(appMemberService, never()).updateById(any(AppMemberEntity.class));
    }

    @Test
    @DisplayName("落库失败 拒绝")
    void shouldThrowWhenUpdateFails() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(false);

        BusinessException e;
        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeNickname(dto("新昵称")));
        }

        assertEquals(MEMBER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("昵称修改失败，请刷新后重试", e.getMsg());
    }

    @Test
    @DisplayName("修改成功 去除首尾半角空格")
    void shouldTrimLeadingTrailingSpaces() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto(" 小明 "));
        }

        ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
        verify(appMemberService).updateById(captor.capture());
        assertEquals("小明", captor.getValue().getNickname());
    }

    @Test
    @DisplayName("修改成功 去除首尾全角空格")
    void shouldTrimFullWidthSpaces() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto("　小明　"));
        }

        ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
        verify(appMemberService).updateById(captor.capture());
        assertEquals("小明", captor.getValue().getNickname());
    }

    @Test
    @DisplayName("修改成功 中文英文数字下划线混合")
    void shouldAcceptMixedValid() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto("小明abc_123"));
        }

        ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
        verify(appMemberService).updateById(captor.capture());
        assertEquals("小明abc_123", captor.getValue().getNickname());
    }

    @Test
    @DisplayName("trim 后未变化 直接返回不更新")
    void shouldSkipWhenUnchangedAfterTrim() {
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("新昵称"));

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto(" 新昵称 "));
        }

        verify(appMemberService, never()).updateById(any(AppMemberEntity.class));
    }

    @Test
    @DisplayName("超过 30 码点 拒绝长度")
    void shouldRejectTooLong() {
        BusinessException e;
        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeNickname(dto(StrUtil.repeat('a', 31))));
        }

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("昵称长度不可超过 30 个字符", e.getMsg());
        verifyNoInteractions(appMemberService);
    }

    @Test
    @DisplayName("恰好 30 码点 通过")
    void shouldAcceptMaxLength() {
        String nickname = StrUtil.repeat('a', 30);
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto(nickname));
        }

        ArgumentCaptor<AppMemberEntity> captor = ArgumentCaptor.forClass(AppMemberEntity.class);
        verify(appMemberService).updateById(captor.capture());
        assertEquals(nickname, captor.getValue().getNickname());
    }

    @Test
    @DisplayName("30 个 emoji 按码点计 通过")
    void shouldCountEmojiByCodePoint() {
        String nickname = StrUtil.repeat("😀", 30);
        when(appMemberService.getById(MEMBER_ID)).thenReturn(member("旧昵称"));
        when(appMemberService.updateById(any(AppMemberEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityMember> security = mockStatic(SecurityMember.class)) {
            security.when(SecurityMember::requireMemberId).thenReturn(MEMBER_ID);
            service.changeNickname(dto(nickname));
        }

        verify(appMemberService).updateById(any(AppMemberEntity.class));
    }

    /**
     * 构造修改昵称参数
     */
    private AppMemberNicknameDTO dto(String newNickname) {
        AppMemberNicknameDTO dto = new AppMemberNicknameDTO();
        dto.setNewNickname(newNickname);
        return dto;
    }

    /**
     * 构造一条会员实体
     */
    private AppMemberEntity member(String nickname) {
        AppMemberEntity member = new AppMemberEntity();
        member.setId(MEMBER_ID);
        member.setNickname(nickname);
        return member;
    }
}
