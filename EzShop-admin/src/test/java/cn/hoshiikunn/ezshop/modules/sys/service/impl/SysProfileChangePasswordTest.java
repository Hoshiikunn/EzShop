package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysProfilePasswordDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.crypto.digest.BCrypt;
import org.junit.jupiter.api.AfterEach;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 个人中心修改密码 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("个人中心修改密码")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysProfileChangePasswordTest {

    private static final Long USER_ID = 1L;

    @Mock
    private SysUserService userService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private TokenService tokenService;

    @Mock
    private OssUploadService ossUploadService;

    private SysProfileServiceImpl service;

    private MockedStatic<SecurityUser> securityUserMock;

    @BeforeEach
    void setUp() {
        service = new SysProfileServiceImpl(userService, userRoleService, tokenService, ossUploadService);
        securityUserMock = mockStatic(SecurityUser.class);
        securityUserMock.when(SecurityUser::requireUserId).thenReturn(USER_ID);
    }

    @AfterEach
    void tearDown() {
        securityUserMock.close();
    }

    private SysUserEntitySys user() {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(USER_ID);
        user.setPassword(BCrypt.hashpw("oldpass123"));
        user.setVersion(1);
        return user;
    }

    private SysProfilePasswordDTO dto(String oldPassword, String newPassword) {
        SysProfilePasswordDTO dto = new SysProfilePasswordDTO();
        dto.setOldPassword(oldPassword);
        dto.setNewPassword(newPassword);
        return dto;
    }

    @Test
    @DisplayName("用户不存在 拒绝")
    void userMissingRejected() {
        when(userService.getById(USER_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changePassword(dto("oldpass123", "newpass123")));

        assertEquals(102001, e.getCode());
    }

    @Test
    @DisplayName("原密码不正确 拒绝")
    void oldPasswordWrongRejected() {
        when(userService.getById(USER_ID)).thenReturn(user());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changePassword(dto("wrongpass", "newpass123")));

        assertEquals(102010, e.getCode());
    }

    @Test
    @DisplayName("新旧密码相同 拒绝")
    void samePasswordRejected() {
        when(userService.getById(USER_ID)).thenReturn(user());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changePassword(dto("oldpass123", "oldpass123")));

        assertEquals(102011, e.getCode());
    }

    @Test
    @DisplayName("成功 更新密码并强制重新登录")
    void successUpdatesAndForcesRelogin() {
        when(userService.getById(USER_ID)).thenReturn(user());
        when(userService.updateById(any(SysUserEntitySys.class))).thenReturn(true);

        service.changePassword(dto("oldpass123", "newpass123"));

        ArgumentCaptor<SysUserEntitySys> captor = ArgumentCaptor.forClass(SysUserEntitySys.class);
        verify(userService).updateById(captor.capture());
        assertTrue(BCrypt.checkpw("newpass123", captor.getValue().getPassword()));
        assertEquals(1, captor.getValue().getVersion());
        verify(tokenService).removeToken(USER_ID);
    }

    @Test
    @DisplayName("乐观锁失败 拒绝")
    void optimisticLockFailureRejected() {
        when(userService.getById(USER_ID)).thenReturn(user());
        when(userService.updateById(any(SysUserEntitySys.class))).thenReturn(false);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changePassword(dto("oldpass123", "newpass123")));

        assertEquals(102001, e.getCode());
        assertEquals("密码修改失败，请刷新后重试", e.getMsg());
    }
}
