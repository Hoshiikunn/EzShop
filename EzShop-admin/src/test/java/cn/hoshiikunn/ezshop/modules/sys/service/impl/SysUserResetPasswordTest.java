package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserResetPasswordVO;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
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
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 重置密码 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("重置密码")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserResetPasswordTest {

    private static final Long OPERATOR_ID = 2L;

    private static final Long TARGET_ID = 1L;

    @Mock
    private TokenService tokenService;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private OssFileRecorder ossFileRecorder;

    @Mock
    private SysUserDao userDao;

    private SysUserServiceImpl service;

    private MockedStatic<SecurityUser> securityUserMock;

    @BeforeEach
    void setUp() {
        service = new SysUserServiceImpl(tokenService, authzCacheService, userRoleService, ossUploadService, ossFileRecorder);
        ReflectionTestUtils.setField(service, "baseMapper", userDao);
        securityUserMock = mockStatic(SecurityUser.class);
        securityUserMock.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
    }

    @AfterEach
    void tearDown() {
        securityUserMock.close();
    }

    private SysUserEntitySys target(int superAdmin) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(TARGET_ID);
        user.setUsername("admin");
        user.setIsSuperAdmin(superAdmin);
        user.setVersion(1);
        return user;
    }

    @Test
    @DisplayName("禁止重置当前登录账号")
    void selfResetForbidden() {
        BusinessException e = assertThrows(BusinessException.class, () -> service.resetPassword(OPERATOR_ID));

        assertEquals(102013, e.getCode());
    }

    @Test
    @DisplayName("目标不存在 拒绝")
    void targetMissingRejected() {
        when(userDao.selectById(TARGET_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.resetPassword(TARGET_ID));

        assertEquals(102001, e.getCode());
    }

    @Test
    @DisplayName("超级管理员不可被重置")
    void superAdminResetForbidden() {
        when(userDao.selectById(TARGET_ID)).thenReturn(target(1));

        BusinessException e = assertThrows(BusinessException.class, () -> service.resetPassword(TARGET_ID));

        assertEquals(102012, e.getCode());
    }

    @Test
    @DisplayName("成功 返回6位新密码并使旧令牌失效")
    void successReturnsPasswordAndKicksToken() {
        when(userDao.selectById(TARGET_ID)).thenReturn(target(0));
        when(userDao.updateById(any(SysUserEntitySys.class))).thenReturn(1);

        SysUserResetPasswordVO vo = service.resetPassword(TARGET_ID);

        assertEquals("admin", vo.getUsername());
        assertEquals(6, vo.getResetPassword().length());
        ArgumentCaptor<SysUserEntitySys> captor = ArgumentCaptor.forClass(SysUserEntitySys.class);
        verify(userDao).updateById(captor.capture());
        assertTrue(BCrypt.checkpw(vo.getResetPassword(), captor.getValue().getPassword()));
        assertEquals(1, captor.getValue().getVersion());
        verify(tokenService).removeToken(TARGET_ID);
        verify(authzCacheService).evict(TARGET_ID);
    }

    @Test
    @DisplayName("乐观锁失败 拒绝")
    void optimisticLockFailureRejected() {
        when(userDao.selectById(TARGET_ID)).thenReturn(target(0));
        when(userDao.updateById(any(SysUserEntitySys.class))).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class, () -> service.resetPassword(TARGET_ID));

        assertEquals(102001, e.getCode());
        assertEquals("密码重置失败，请刷新后重试", e.getMsg());
        verify(authzCacheService, never()).evict(anyLong());
    }
}
