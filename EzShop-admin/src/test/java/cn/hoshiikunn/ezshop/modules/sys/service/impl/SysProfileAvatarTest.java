package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntity;
import cn.hoshiikunn.ezshop.modules.sys.oss.SysOssFileRecorder;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysProfileVO;
import cn.hoshiikunn.ezshop.oss.OssSceneEnum;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.USER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.AVATAR;
import static cn.hoshiikunn.ezshop.result.ResultCode.BAD_REQUEST;
import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 个人中心头像 测试
 *
 * @author Hoshiikunn
 * @date 2026-12-10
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

    @Mock
    private SysOssFileRecorder ossFileRecorder;

    private SysProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysProfileServiceImpl(userService, userRoleService, tokenService, ossUploadService, ossFileRecorder);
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
        verify(ossUploadService, never()).sign(any(OssSceneEnum.class), anyString());
    }

    @Test
    @DisplayName("个人资料 签名失败 降级返回")
    void shouldDegradeWhenSignFails() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.sign(AVATAR, OLD_OBJECT_KEY)).thenThrow(new RuntimeException("sign failed"));

        SysProfileVO vo;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            vo = service.getProfile();
        }

        assertNull(vo.getAvatarKey());
        assertEquals("hoshii", vo.getUsername());
        verify(ossUploadService).sign(AVATAR, OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 落库对象键 旧头像未登记时直接删除")
    void shouldStoreObjectKeyAndCleanupOldAvatar() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        OssUploadResult result;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            result = service.changeAvatar(avatarFile());
        }

        assertEquals(NEW_OBJECT_KEY, result.getObjectKey());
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
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(null));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.changeAvatar(avatarFile());
        }

        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("更换头像 新旧对象键相同 跳过清理")
    void shouldSkipCleanupWhenSameObjectKey() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(OLD_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.changeAvatar(avatarFile());
        }

        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("旧头像清理失败 不影响本次更换")
    void shouldTolerateCleanupFailure() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(ossUploadService).delete(AVATAR, OLD_OBJECT_KEY);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            assertDoesNotThrow(() -> service.changeAvatar(avatarFile()));
        }

        verify(userService).updateById(any(SysUserEntity.class));
    }

    @Test
    @DisplayName("更换头像 保存成功 登记新头像的文件记录")
    void shouldRegisterNewAvatarAfterSaved() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(null));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.changeAvatar(avatarFile());
        }

        // 文件大小取自上传文件
        verify(ossFileRecorder).registerUsed(AVATAR, NEW_OBJECT_KEY, 3L);
    }

    @Test
    @DisplayName("更换头像 旧头像已登记 标记为待清理 不直接删除")
    void shouldMarkOldAvatarWhenRegistered() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(true);
        when(ossFileRecorder.markPendingClean(OLD_OBJECT_KEY)).thenReturn(true);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.changeAvatar(avatarFile());
        }

        verify(ossFileRecorder).markPendingClean(OLD_OBJECT_KEY);
        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("更换头像 保存失败 回收新上传的文件")
    void shouldRecycleNewAvatarWhenSaveFails() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(null));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(false);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
        verify(ossUploadService).delete(AVATAR, NEW_OBJECT_KEY);
        verify(ossFileRecorder, never()).registerUsed(any(), anyString(), anyLong());
    }

    @Test
    @DisplayName("更换头像 回收文件失败 仍返回原有的失败提示")
    void shouldKeepOriginalErrorWhenRecycleFails() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(user(null));
        when(userService.updateById(any(SysUserEntity.class))).thenReturn(false);
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(ossUploadService).delete(AVATAR, NEW_OBJECT_KEY);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
    }

    @Test
    @DisplayName("更换头像 用户不存在 回收新上传的文件")
    void shouldRecycleNewAvatarWhenUserMissing() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.getById(USER_ID)).thenReturn(null);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals(USER_NOT_FOUND.getMsg(), e.getMsg());
        verify(ossUploadService).delete(AVATAR, NEW_OBJECT_KEY);
        verify(ossFileRecorder, never()).registerUsed(any(), anyString(), anyLong());
    }

    @Test
    @DisplayName("更换头像 配置禁用 转译管理端文案")
    void shouldTranslateDisabledConfigMessage() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenThrow(new BusinessException(OSS_CONFIG_DISABLED, "OSS配置已禁用"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));

        assertEquals(OSS_CONFIG_DISABLED.getCode(), e.getCode());
        assertEquals("更换头像失败，请联系管理员", e.getMsg());
        assertEquals("OSS配置已禁用", e.getCause().getMessage());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("更换头像 其他业务错误 原样透传")
    void shouldPassthroughOtherBusinessException() {
        when(ossUploadService.upload(any(MultipartFile.class), eq(AVATAR)))
                .thenThrow(new BusinessException(BAD_REQUEST, "上传文件不能为空"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("上传文件不能为空", e.getMsg());
        verifyNoInteractions(userService);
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

    /**
     * 构造一条头像上传文件
     */
    private MultipartFile avatarFile() {
        return new MockMultipartFile("file", "avatar.jpg", "image/jpeg", new byte[3]);
    }
}
