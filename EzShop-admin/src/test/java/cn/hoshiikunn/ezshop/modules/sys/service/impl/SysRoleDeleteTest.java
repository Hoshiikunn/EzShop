package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色删除 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("角色删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysRoleDeleteTest {

    private static final Long ROLE_ID = 5L;

    @Mock
    private SysRoleMenuService roleMenuService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysRoleDao roleDao;

    private SysRoleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysRoleServiceImpl(roleMenuService, userRoleService, authzCacheService);
        ReflectionTestUtils.setField(service, "baseMapper", roleDao);
    }

    private SysRoleEntitySys existing() {
        SysRoleEntitySys role = new SysRoleEntitySys();
        role.setId(ROLE_ID);
        return role;
    }

    @Test
    @DisplayName("角色不存在 拒绝")
    void roleMissingRejected() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.deleteRole(ROLE_ID, false));

        assertEquals(103001, e.getCode());
    }

    @Test
    @DisplayName("有用户绑定且未强制 拒绝并提示数量")
    void boundWithoutForceRejected() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        when(userRoleService.countByRoleId(ROLE_ID)).thenReturn(3L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.deleteRole(ROLE_ID, false));

        assertEquals(103004, e.getCode());
        assertTrue(e.getMsg().contains("3"));
        verify(roleDao, never()).deleteById(ROLE_ID);
    }

    @Test
    @DisplayName("强制删除 先解绑用户再删角色")
    void forceDeleteUnbindsUsers() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        when(userRoleService.countByRoleId(ROLE_ID)).thenReturn(3L);
        when(roleDao.deleteById(ROLE_ID)).thenReturn(1);

        service.deleteRole(ROLE_ID, true);

        verify(userRoleService).deleteByRoleId(ROLE_ID);
        verify(roleMenuService).deleteByRoleId(ROLE_ID);
        verify(roleDao).deleteById(ROLE_ID);
    }

    @Test
    @DisplayName("无用户绑定 直接删除")
    void unboundDeleteDirect() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        when(userRoleService.countByRoleId(ROLE_ID)).thenReturn(0L);
        when(roleDao.deleteById(ROLE_ID)).thenReturn(1);

        service.deleteRole(ROLE_ID, false);

        verify(userRoleService, never()).deleteByRoleId(ROLE_ID);
        verify(roleMenuService).deleteByRoleId(ROLE_ID);
        verify(roleDao).deleteById(ROLE_ID);
    }
}
