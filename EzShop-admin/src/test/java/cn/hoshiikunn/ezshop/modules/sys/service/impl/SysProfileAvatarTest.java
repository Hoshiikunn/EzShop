package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysProfileVO;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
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

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.AVATAR;
import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 个人中心头像 测试
 */
@DisplayName("个人中心头像")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysProfileAvatarTest {

    private static final Long USER_ID = 1L;
    private static final String OLD_OBJECT_KEY = "admin/avatar/2026/12/09/old.jpg";
    private static final String NEW_OBJECT_KEY = "admin/avatar/2026/12/10/new.jpg";
    private static final String SIGNED_URL = "https://hoshiikunn-ezshop-dev.oss-cn-chengdu.aliyuncs.com/" + NEW_OBJECT_KEY + "?Signature=abc";

    @Mock
    private SysUserService userService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private TokenService tokenService;

    @Mock
    private OssUploadService ossUploadService;

    private SysProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysProfileServiceImpl(userService, userRoleService, tokenService, ossUploadService);
    }

    @Test
    @DisplayName("个人资料 头像现签访问 URL")
    void shouldSignAvatarWhenPresent() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.sign(AVATAR, OLD_OBJECT_KEY)).thenReturn(SIGNED_URL);

        SysProfileVO vo;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            vo = service.getProfile();
        }

        assertEquals(SIGNED_URL, vo.getAvatarKey());
        assertEquals("hoshii", vo.getUsername());
        verify(ossUploadService).sign(AVATAR, OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("个人资料 无头像 不签发")
    void shouldNotSignWhenAvatarAbsent() {
        when(userService.getById(USER_ID)).thenReturn(user(null));

        SysProfileVO vo;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            vo = service.getProfile();
        }

        assertNull(vo.getAvatarKey());
        verify(ossUploadService, never()).sign(any(), anyString());
    }

    @Test
    @DisplayName("更换头像 落库对象键并清理旧头像")
    void shouldStoreObjectKeyAndCleanupOldAvatar() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.updateAvatar(NEW_OBJECT_KEY);
        }

        ArgumentCaptor<SysUserEntity> captor = ArgumentCaptor.forClass(SysUserEntity.class);
        verify(userService).updateById(captor.capture());
        assertEquals(USER_ID, captor.getValue().getId());
        assertEquals(NEW_OBJECT_KEY, captor.getValue().getAvatarKey());
        assertEquals(5, captor.getValue().getVersion());
        verify(ossUploadService).delete(AVATAR, OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 无旧头像 跳过清理")
    void shouldSkipCleanupWhenOldAvatarAbsent() {
        when(userService.getById(USER_ID)).thenReturn(user(null));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.updateAvatar(NEW_OBJECT_KEY);
        }

        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("更换头像 新旧对象键相同 跳过清理")
    void shouldSkipCleanupWhenSameObjectKey() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.updateAvatar(OLD_OBJECT_KEY);
        }

        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("旧头像清理失败 不影响本次更换")
    void shouldTolerateCleanupFailure() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(ossUploadService).delete(AVATAR, OLD_OBJECT_KEY);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            assertDoesNotThrow(() -> service.updateAvatar(NEW_OBJECT_KEY));
        }

        verify(userService).updateById(any(SysUserEntity.class));
    }

    /**
     * 构造一条用户实体
     */
    private SysUserEntity user(String avatarKey) {
        SysUserEntity user = new SysUserEntity();
        user.setId(USER_ID);
        user.setUsername("hoshii");
        user.setAvatarKey(avatarKey);
        user.setVersion(5);
        return user;
    }
}
