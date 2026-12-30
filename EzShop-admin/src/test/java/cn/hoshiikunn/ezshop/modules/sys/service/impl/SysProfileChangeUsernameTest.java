package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysProfileUsernameDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 个人中心修改用户名 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("个人中心修改用户名")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysProfileChangeUsernameTest {

    private static final Long USER_ID = 1L;

    @Mock
    private SysUserService userService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private TokenService tokenService;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private LambdaQueryChainWrapper<SysUserEntitySys> usernameChain;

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
        user.setUsername("oldname");
        user.setVersion(1);
        return user;
    }

    private SysProfileUsernameDTO dto(String newUsername) {
        SysProfileUsernameDTO dto = new SysProfileUsernameDTO();
        dto.setNewUsername(newUsername);
        return dto;
    }

    @Test
    @DisplayName("用户名未变化 直接返回")
    void unchangedSkipsUpdate() {
        when(userService.getById(USER_ID)).thenReturn(user());

        service.changeUsername(dto("oldname"));

        verify(userService, never()).updateById(any(SysUserEntitySys.class));
    }

    @Test
    @DisplayName("新用户名已被占用 拒绝")
    void duplicateUsernameRejected() {
        when(userService.getById(USER_ID)).thenReturn(user());
        when(userService.lambdaQuery()).thenReturn(usernameChain);
        when(usernameChain.eq(any(), any())).thenReturn(usernameChain);
        when(usernameChain.ne(any(), any())).thenReturn(usernameChain);
        when(usernameChain.exists()).thenReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> service.changeUsername(dto("newname")));

        assertEquals(102002, e.getCode());
    }

    @Test
    @DisplayName("成功 只更新用户名并携带旧版本")
    void successUpdatesUsernameOnly() {
        when(userService.getById(USER_ID)).thenReturn(user());
        when(userService.lambdaQuery()).thenReturn(usernameChain);
        when(usernameChain.eq(any(), any())).thenReturn(usernameChain);
        when(usernameChain.ne(any(), any())).thenReturn(usernameChain);
        when(usernameChain.exists()).thenReturn(false);
        when(userService.updateById(any(SysUserEntitySys.class))).thenReturn(true);

        service.changeUsername(dto("newname"));

        ArgumentCaptor<SysUserEntitySys> captor = ArgumentCaptor.forClass(SysUserEntitySys.class);
        verify(userService).updateById(captor.capture());
        assertEquals("newname", captor.getValue().getUsername());
        assertEquals(1, captor.getValue().getVersion());
    }

    @Test
    @DisplayName("乐观锁失败 拒绝")
    void optimisticLockFailureRejected() {
        when(userService.getById(USER_ID)).thenReturn(user());
        when(userService.lambdaQuery()).thenReturn(usernameChain);
        when(usernameChain.eq(any(), any())).thenReturn(usernameChain);
        when(usernameChain.ne(any(), any())).thenReturn(usernameChain);
        when(usernameChain.exists()).thenReturn(false);
        when(userService.updateById(any(SysUserEntitySys.class))).thenReturn(false);

        BusinessException e = assertThrows(BusinessException.class, () -> service.changeUsername(dto("newname")));

        assertEquals(102001, e.getCode());
        assertEquals("用户名修改失败，请刷新后重试", e.getMsg());
    }
}
