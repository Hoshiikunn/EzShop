package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserRoleEntity;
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

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户角色绑定 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("用户角色绑定")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserRoleSaveOrUpdateTest {

    private static final Long USER_ID = 1L;

    @Mock
    private SysRoleDao roleDao;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysUserRoleDao userRoleDao;

    private SysUserRoleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = spy(new SysUserRoleServiceImpl(roleDao, authzCacheService));
        ReflectionTestUtils.setField(service, "baseMapper", userRoleDao);
    }

    private SysRoleEntitySys role(Long id, int status) {
        SysRoleEntitySys role = new SysRoleEntitySys();
        role.setId(id);
        role.setStatus(status);
        return role;
    }

    @Test
    @DisplayName("空集合清空全部绑定")
    void emptyClearsBindings() {
        doNothing().when(service).deleteByUserId(anyLong());

        service.saveOrUpdate(USER_ID, Collections.emptySet());

        verify(service).deleteByUserId(USER_ID);
        verify(service, never()).saveBatch(anyCollection());
    }

    @Test
    @DisplayName("含null元素 拒绝")
    void nullElementRejected() {
        Set<Long> roleIds = new HashSet<>(Arrays.asList(10L, null));

        BusinessException e = assertThrows(BusinessException.class, () -> service.saveOrUpdate(USER_ID, roleIds));

        assertEquals(103005, e.getCode());
        assertEquals("角色ID不能为空", e.getMsg());
    }

    @Test
    @DisplayName("角色不存在 拒绝")
    void roleMissingRejected() {
        when(roleDao.selectByIds(anyCollection())).thenReturn(Collections.singletonList(role(10L, 1)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.saveOrUpdate(USER_ID, new HashSet<>(Arrays.asList(10L, 11L))));

        assertEquals(103001, e.getCode());
        assertEquals("角色不存在或不可绑定", e.getMsg());
    }

    @Test
    @DisplayName("禁用角色不可绑定")
    void disabledRoleRejected() {
        when(roleDao.selectByIds(anyCollection())).thenReturn(Collections.singletonList(role(10L, 0)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.saveOrUpdate(USER_ID, Collections.singleton(10L)));

        assertEquals(103001, e.getCode());
    }

    @Test
    @DisplayName("成功 先删后插全量绑定")
    void successRebindsAll() {
        doNothing().when(service).deleteByUserId(anyLong());
        doReturn(true).when(service).saveBatch(anyCollection());
        when(roleDao.selectByIds(anyCollection())).thenReturn(Arrays.asList(role(10L, 1), role(11L, 1)));

        service.saveOrUpdate(USER_ID, new HashSet<>(Arrays.asList(10L, 11L)));

        verify(service).deleteByUserId(USER_ID);
        verify(authzCacheService).evict(USER_ID);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<SysUserRoleEntity>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(service).saveBatch(captor.capture());
        List<SysUserRoleEntity> saved = (List<SysUserRoleEntity>) captor.getValue();
        assertEquals(2, saved.size());
        assertEquals(USER_ID, saved.get(0).getUserId());
    }
}
