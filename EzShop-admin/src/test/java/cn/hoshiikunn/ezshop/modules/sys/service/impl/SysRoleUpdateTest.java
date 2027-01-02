package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色修改 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("角色修改")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysRoleUpdateTest {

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
        role.setRoleKey("operator");
        role.setStatus(1);
        return role;
    }

    private SysRoleDTO dto() {
        SysRoleDTO dto = new SysRoleDTO();
        dto.setId(ROLE_ID);
        dto.setRoleName("运营改");
        dto.setSort(2);
        dto.setRemark("");
        dto.setMenuIds(Collections.singleton(100L));
        return dto;
    }

    @Test
    @DisplayName("角色不存在 拒绝")
    void roleMissingRejected() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateRole(dto()));

        assertEquals(103001, e.getCode());
        assertEquals("被修改的角色不存在", e.getMsg());
    }

    @Test
    @DisplayName("权限字符不可修改")
    void roleKeyNotModifiable() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        SysRoleDTO dto = dto();
        dto.setRoleKey("hacker");

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateRole(dto));

        assertEquals(103003, e.getCode());
    }

    @Test
    @DisplayName("成功 更新基础信息并全量替换菜单")
    void successUpdatesAndRebindsMenus() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        when(roleDao.updateById(any(SysRoleEntitySys.class))).thenReturn(1);

        service.updateRole(dto());

        ArgumentCaptor<SysRoleEntitySys> captor = ArgumentCaptor.forClass(SysRoleEntitySys.class);
        verify(roleDao).updateById(captor.capture());
        assertEquals("运营改", captor.getValue().getRoleName());
        assertEquals(2, captor.getValue().getSort());
        assertNull(captor.getValue().getRemark());
        assertNull(captor.getValue().getRoleKey());
        verify(roleMenuService).saveOrUpdate(ROLE_ID, Collections.singleton(100L));
    }

    @Test
    @DisplayName("并发删除 更新未生效拒绝")
    void concurrentDeleteRejected() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing());
        when(roleDao.updateById(any(SysRoleEntitySys.class))).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateRole(dto()));

        assertEquals(103001, e.getCode());
    }
}
