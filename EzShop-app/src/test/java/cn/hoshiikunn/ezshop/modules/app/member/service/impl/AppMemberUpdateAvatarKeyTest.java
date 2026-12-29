package cn.hoshiikunn.ezshop.modules.app.member.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.app.member.dao.AppMemberDao;
import cn.hoshiikunn.ezshop.modules.app.member.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.member.wechat.WeChatClient;
import cn.hoshiikunn.ezshop.modules.app.security.token.TokenService;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploaderType;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.common.result.AppResultCode.MEMBER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.MEMBER_AVATAR;
import static cn.hoshiikunn.ezshop.oss.OssUploaderType.MEMBER;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 会员头像对象键落库登记 测试
 *
 * @author Hoshiikunn 2026-12-29
 */
@DisplayName("会员头像对象键落库登记")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class AppMemberUpdateAvatarKeyTest {

    private static final Long MEMBER_ID = 1L;

    private static final String OLD_OBJECT_KEY = "app/member/avatar/2026/12/09/old.jpg";

    private static final String NEW_OBJECT_KEY = "app/member/avatar/2026/12/10/new.jpg";

    @Mock
    private WeChatClient weChatClient;

    @Mock
    private TokenService appTokenService;

    @Mock
    private OssFileRecorder ossFileRecorder;

    @Mock
    private AppMemberDao memberDao;

    private AppMemberServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AppMemberServiceImpl(weChatClient, appTokenService, ossFileRecorder);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", memberDao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", AppMemberEntity.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AppMemberEntity.class);
    }

    @Test
    @DisplayName("更换成功 登记新头像 旧头像已登记则标记")
    void shouldRegisterAndMarkOldAvatar() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(member(OLD_OBJECT_KEY));
        when(memberDao.updateById(any(AppMemberEntity.class))).thenReturn(1);
        when(ossFileRecorder.markPendingClean(OLD_OBJECT_KEY)).thenReturn(true);

        String unmarked = service.updateAvatarKey(MEMBER_ID, NEW_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder).registerUsed(MEMBER_AVATAR, NEW_OBJECT_KEY, 3L, MEMBER);
        verify(ossFileRecorder).markPendingClean(OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("旧头像未登记 返回旧键交调用方直删")
    void shouldReturnOldKeyWhenUnregistered() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(member(OLD_OBJECT_KEY));
        when(memberDao.updateById(any(AppMemberEntity.class))).thenReturn(1);
        when(ossFileRecorder.markPendingClean(OLD_OBJECT_KEY)).thenReturn(false);

        String unmarked = service.updateAvatarKey(MEMBER_ID, NEW_OBJECT_KEY, 3L);

        assertEquals(OLD_OBJECT_KEY, unmarked);
        verify(ossFileRecorder).registerUsed(MEMBER_AVATAR, NEW_OBJECT_KEY, 3L, MEMBER);
    }

    @Test
    @DisplayName("无旧头像 不标记")
    void shouldSkipMarkWhenOldAbsent() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(member(null));
        when(memberDao.updateById(any(AppMemberEntity.class))).thenReturn(1);

        String unmarked = service.updateAvatarKey(MEMBER_ID, NEW_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder).registerUsed(MEMBER_AVATAR, NEW_OBJECT_KEY, 3L, MEMBER);
        verify(ossFileRecorder, never()).markPendingClean(anyString());
    }

    @Test
    @DisplayName("新旧对象键相同 不标记")
    void shouldSkipMarkWhenSameKey() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(member(OLD_OBJECT_KEY));
        when(memberDao.updateById(any(AppMemberEntity.class))).thenReturn(1);

        String unmarked = service.updateAvatarKey(MEMBER_ID, OLD_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder, never()).markPendingClean(anyString());
    }

    @Test
    @DisplayName("会员不存在 拒绝")
    void shouldThrowWhenMemberMissing() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateAvatarKey(MEMBER_ID, NEW_OBJECT_KEY, 3L));

        assertEquals(MEMBER_NOT_FOUND.getCode(), e.getCode());
        assertEquals(MEMBER_NOT_FOUND.getMsg(), e.getMsg());
        verifyNoInteractions(ossFileRecorder);
    }

    @Test
    @DisplayName("落库失败 拒绝 不登记")
    void shouldThrowWhenUpdateFails() {
        when(memberDao.selectById(MEMBER_ID)).thenReturn(member(OLD_OBJECT_KEY));
        when(memberDao.updateById(any(AppMemberEntity.class))).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateAvatarKey(MEMBER_ID, NEW_OBJECT_KEY, 3L));

        assertEquals(MEMBER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
        verify(ossFileRecorder, never()).registerUsed(any(), anyString(), anyLong(), any(OssUploaderType.class));
    }

    /**
     * 构造一条会员实体
     */
    private AppMemberEntity member(String avatarKey) {
        AppMemberEntity member = new AppMemberEntity();
        member.setId(MEMBER_ID);
        member.setNickname("微信用户");
        member.setAvatarKey(avatarKey);
        return member;
    }
}
