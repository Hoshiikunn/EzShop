package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.validator.MenuValidatorRegistry;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 菜单删除 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("菜单删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysMenuDeleteTest {

    private static final Long MENU_ID = 20L;

    private static final String CACHE_KEY = "sys:menu:all";

    @Mock
    private MenuValidatorRegistry validatorRegistry;

    @Mock
    private SysRoleMenuService roleMenuService;

    @Mock
    private RedisUtils redisUtils;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysMenuDao menuDao;

    private SysMenuServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysMenuServiceImpl(validatorRegistry, roleMenuService, redisUtils, authzCacheService);
        ReflectionTestUtils.setField(service, "baseMapper", menuDao);
        ReflectionTestUtils.setField(service, "entityClass", SysMenuEntitySys.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysMenuEntitySys.class);
    }

    private SysMenuEntitySys existing() {
        SysMenuEntitySys menu = new SysMenuEntitySys();
        menu.setId(MENU_ID);
        menu.setMenuType("F");
        return menu;
    }

    @Test
    @DisplayName("菜单不存在 拒绝")
    void menuMissingRejected() {
        when(menuDao.selectById(MENU_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.deleteMenu(MENU_ID));

        assertEquals(104001, e.getCode());
        assertEquals("被删除的菜单不存在", e.getMsg());
    }

    @Test
    @DisplayName("存在子菜单 不可删除")
    void hasChildrenRejected() {
        when(menuDao.selectById(MENU_ID)).thenReturn(existing());
        when(menuDao.selectCount(any())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.deleteMenu(MENU_ID));

        assertEquals(104009, e.getCode());
        verify(menuDao, never()).deleteById(MENU_ID);
    }

    @Test
    @DisplayName("叶子删除 同步解绑角色并清缓存")
    void leafDeleteUnbindsAndClearsCache() {
        when(menuDao.selectById(MENU_ID)).thenReturn(existing());
        when(menuDao.selectCount(any())).thenReturn(0L);
        when(menuDao.deleteById(MENU_ID)).thenReturn(1);

        service.deleteMenu(MENU_ID);

        verify(menuDao).deleteById(MENU_ID);
        verify(roleMenuService).deleteByMenuId(MENU_ID);
        verify(redisUtils).delete(CACHE_KEY);
    }
}
