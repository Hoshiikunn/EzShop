package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.SysProfileVO;
import cn.hoshiikunn.ezshop.oss.OssSceneEnum;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.USER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.ADMIN_AVATAR;
import static cn.hoshiikunn.ezshop.result.ResultCode.BAD_REQUEST;
import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static cn.hoshiikunn.ezshop.result.ResultCode.NOT_IMPLEMENTED;
import static cn.hoshiikunn.ezshop.result.ResultCode.PAYLOAD_TOO_LARGE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 个人中心头像 测试
 *
 * @author Hoshiikunn 2026-12-10
 */
@DisplayName("个人中心头像")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysProfileAvatarTest {

    private static final Long USER_ID = 1L;
    private static final String OLD_OBJECT_KEY = "admin/user/avatar/2026/12/09/old.jpg";
    private static final String NEW_OBJECT_KEY = "admin/user/avatar/2026/12/10/new.jpg";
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
        when(ossUploadService.sign(ADMIN_AVATAR, OLD_OBJECT_KEY)).thenReturn(SIGNED_URL);

        SysProfileVO vo;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            vo = service.getProfile();
        }

        assertEquals(SIGNED_URL, vo.getAvatarKey());
        assertEquals("hoshii", vo.getUsername());
        verify(ossUploadService).sign(ADMIN_AVATAR, OLD_OBJECT_KEY);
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
        when(ossUploadService.sign(ADMIN_AVATAR, OLD_OBJECT_KEY)).thenThrow(new RuntimeException("sign failed"));

        SysProfileVO vo;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            vo = service.getProfile();
        }

        assertNull(vo.getAvatarKey());
        assertEquals("hoshii", vo.getUsername());
        verify(ossUploadService).sign(ADMIN_AVATAR, OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 用户不存在 拒绝且不上传")
    void shouldRejectWhenUserMissing() {
        when(userService.getById(USER_ID)).thenReturn(null);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        verify(ossUploadService, never()).upload(any(MultipartFile.class), any(OssSceneEnum.class));
    }

    @Test
    @DisplayName("更换头像 未登记旧头像 事务外直接删除")
    void shouldDeleteUnmarkedOldKeyOutsideTransaction() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L)).thenReturn(OLD_OBJECT_KEY);

        OssUploadResult result;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            result = service.changeAvatar(avatarFile());
        }

        assertEquals(NEW_OBJECT_KEY, result.getObjectKey());
        verify(ossUploadService).delete(ADMIN_AVATAR, OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 无未登记旧头像 跳过清理")
    void shouldSkipCleanupWhenNoUnmarkedOldKey() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L)).thenReturn(null);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            service.changeAvatar(avatarFile());
        }

        verify(ossUploadService, never()).delete(any(), anyString());
    }

    @Test
    @DisplayName("旧头像清理失败 不影响本次更换")
    void shouldTolerateCleanupFailure() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L)).thenReturn(OLD_OBJECT_KEY);
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(ossUploadService).delete(ADMIN_AVATAR, OLD_OBJECT_KEY);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            assertDoesNotThrow(() -> service.changeAvatar(avatarFile()));
        }

        verify(userService).updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L);
    }

    @Test
    @DisplayName("更换头像 落库失败 回收新上传的文件")
    void shouldRecycleNewAvatarWhenUpdateFails() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L))
                .thenThrow(new BusinessException(USER_NOT_FOUND, "头像更换失败，请刷新后重试"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
        verify(ossUploadService).delete(ADMIN_AVATAR, NEW_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 回收文件失败 仍返回原有的失败提示")
    void shouldKeepOriginalErrorWhenRecycleFails() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L))
                .thenThrow(new BusinessException(USER_NOT_FOUND, "头像更换失败，请刷新后重试"));
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(ossUploadService).delete(ADMIN_AVATAR, NEW_OBJECT_KEY);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
    }

    @Test
    @DisplayName("更换头像 落库报用户不存在 回收新上传的文件")
    void shouldRecycleNewAvatarWhenUpdateReportsUserMissing() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L))
                .thenThrow(new BusinessException(USER_NOT_FOUND));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals(USER_NOT_FOUND.getMsg(), e.getMsg());
        verify(ossUploadService).delete(ADMIN_AVATAR, NEW_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 登记等运行时异常 回收新上传的文件")
    void shouldRecycleNewAvatarWhenDbFails() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenReturn(new OssUploadResult(NEW_OBJECT_KEY, SIGNED_URL));
        when(userService.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L))
                .thenThrow(new RuntimeException("db down"));

        RuntimeException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(RuntimeException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals("db down", e.getMessage());
        verify(ossUploadService).delete(ADMIN_AVATAR, NEW_OBJECT_KEY);
    }

    @Test
    @DisplayName("更换头像 配置禁用 转译管理端文案")
    void shouldTranslateDisabledConfigMessage() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(OSS_CONFIG_DISABLED, "OSS配置已禁用"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(OSS_CONFIG_DISABLED.getCode(), e.getCode());
        assertEquals("更换头像失败，请联系管理员", e.getMsg());
        assertEquals("OSS配置已禁用", e.getCause().getMessage());
        verify(userService, never()).updateAvatarKey(any(), anyString(), anyLong());
    }

    @Test
    @DisplayName("更换头像 大小超限 原样透传")
    void shouldPassthroughSizeExceeded() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(PAYLOAD_TOO_LARGE, "系统用户头像大小不能超过 2MB"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(PAYLOAD_TOO_LARGE.getCode(), e.getCode());
        assertEquals("系统用户头像大小不能超过 2MB", e.getMsg());
    }

    @Test
    @DisplayName("更换头像 运营商未接入 转译管理端文案")
    void shouldTranslateProviderNotSupported() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(NOT_IMPLEMENTED, "OSS服务商「腾讯云」上传暂未接入"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(NOT_IMPLEMENTED.getCode(), e.getCode());
        assertEquals("更换头像失败，请联系管理员", e.getMsg());
        assertEquals("OSS服务商「腾讯云」上传暂未接入", e.getCause().getMessage());
    }

    @Test
    @DisplayName("更换头像 上传失败 转译管理端文案")
    void shouldTranslateUploadFailure() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件上传失败，请稍后重试"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
        assertEquals("更换头像失败，请联系管理员", e.getMsg());
        assertEquals("文件上传失败，请稍后重试", e.getCause().getMessage());
    }

    @Test
    @DisplayName("更换头像 配置不存在 转译管理端文案")
    void shouldTranslateConfigMissing() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(OSS_CONFIG_NOT_EXIST, "OSS配置「internal」不存在"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("更换头像失败，请联系管理员", e.getMsg());
        assertEquals("OSS配置「internal」不存在", e.getCause().getMessage());
    }

    @Test
    @DisplayName("更换头像 其他业务错误 原样透传")
    void shouldPassthroughOtherBusinessException() {
        when(userService.getById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(ossUploadService.upload(any(MultipartFile.class), eq(ADMIN_AVATAR)))
                .thenThrow(new BusinessException(BAD_REQUEST, "上传文件不能为空"));

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(USER_ID);
            e = assertThrows(BusinessException.class, () -> service.changeAvatar(avatarFile()));
        }

        assertEquals(BAD_REQUEST.getCode(), e.getCode());
        assertEquals("上传文件不能为空", e.getMsg());
        verify(userService, never()).updateAvatarKey(any(), anyString(), anyLong());
    }

    /**
     * 构造一条用户实体
     */
    private SysUserEntitySys user(String avatarKey) {
        SysUserEntitySys user = new SysUserEntitySys();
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
