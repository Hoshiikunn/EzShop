package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleMenuEntity;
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
 * 角色菜单绑定 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("角色菜单绑定")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysRoleMenuSaveOrUpdateTest {

    private static final Long ROLE_ID = 5L;

    @Mock
    private SysMenuDao menuDao;

    @Mock
    private SysRoleMenuDao roleMenuDao;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private AuthzCacheService authzCacheService;

    private SysRoleMenuServiceImpl service;

    @BeforeEach
    void setUp() {
        service = spy(new SysRoleMenuServiceImpl(menuDao, userRoleService, authzCacheService));
        ReflectionTestUtils.setField(service, "baseMapper", roleMenuDao);
    }

    private SysMenuEntitySys menu(Long id) {
        SysMenuEntitySys menu = new SysMenuEntitySys();
        menu.setId(id);
        return menu;
    }

    @Test
    @DisplayName("空集合清空全部绑定")
    void emptyClearsBindings() {
        doNothing().when(service).deleteByRoleId(anyLong());

        service.saveOrUpdate(ROLE_ID, null);

        verify(service).deleteByRoleId(ROLE_ID);
        verify(service, never()).saveBatch(anyCollection());
    }

    @Test
    @DisplayName("含null元素 拒绝")
    void nullElementRejected() {
        Set<Long> menuIds = new HashSet<>(Arrays.asList(100L, null));

        BusinessException e = assertThrows(BusinessException.class, () -> service.saveOrUpdate(ROLE_ID, menuIds));

        assertEquals(104002, e.getCode());
        assertEquals("菜单ID不能为空", e.getMsg());
    }

    @Test
    @DisplayName("菜单不存在 拒绝")
    void menuMissingRejected() {
        when(menuDao.selectByIds(anyCollection())).thenReturn(Collections.singletonList(menu(100L)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.saveOrUpdate(ROLE_ID, new HashSet<>(Arrays.asList(100L, 101L))));

        assertEquals(104001, e.getCode());
        assertEquals("菜单不存在或不可绑定", e.getMsg());
    }

    @Test
    @DisplayName("成功 先删后插全量绑定")
    void successRebindsAll() {
        doNothing().when(service).deleteByRoleId(anyLong());
        doReturn(true).when(service).saveBatch(anyCollection());
        when(menuDao.selectByIds(anyCollection())).thenReturn(Arrays.asList(menu(100L), menu(101L)));
        Set<Long> userIds = Collections.singleton(1L);
        when(userRoleService.getUserIdsByRoleId(ROLE_ID)).thenReturn(userIds);

        service.saveOrUpdate(ROLE_ID, new HashSet<>(Arrays.asList(100L, 101L)));

        verify(service).deleteByRoleId(ROLE_ID);
        verify(authzCacheService).evict(userIds);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<SysRoleMenuEntity>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(service).saveBatch(captor.capture());
        List<SysRoleMenuEntity> saved = (List<SysRoleMenuEntity>) captor.getValue();
        assertEquals(2, saved.size());
        assertEquals(ROLE_ID, saved.get(0).getRoleId());
    }
}
