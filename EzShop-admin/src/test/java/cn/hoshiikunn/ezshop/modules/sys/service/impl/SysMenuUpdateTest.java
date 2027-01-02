package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.menu.SysMenuDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.validator.MenuValidator;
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

import java.util.Collections;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.MENU_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 菜单修改 测试
 *
 * @author Hoshiikunn 2026-12-25
 */
@DisplayName("菜单修改")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysMenuUpdateTest {

    private static final Long MENU_ID = 1L;

    private static final String MENU_CACHE_KEY = "sys:menu:all";

    @Mock
    private MenuValidatorRegistry validatorRegistry;

    @Mock
    private SysRoleMenuService roleMenuService;

    @Mock
    private RedisUtils redisUtils;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysMenuDao dao;

    @Mock
    private MenuValidator validator;

    private SysMenuServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysMenuServiceImpl(validatorRegistry, roleMenuService, redisUtils, authzCacheService);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", SysMenuEntitySys.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysMenuEntitySys.class);
        when(validatorRegistry.getValidator(anyString())).thenReturn(validator);
    }

    @Test
    @DisplayName("修改成功 权限未变化 不失效授权快照")
    void shouldNotEvictAuthzWhenPermsUnchanged() {
        when(dao.selectById(MENU_ID)).thenReturn(oldMenu());
        when(dao.updateById(any(SysMenuEntitySys.class))).thenReturn(1);

        SysMenuDTO dto = dto();
        dto.setPerms("sys:menu:update");
        service.updateMenu(dto);

        verify(redisUtils).delete(MENU_CACHE_KEY);
        verifyNoInteractions(authzCacheService);
    }

    @Test
    @DisplayName("权限标识变化 失效绑定用户授权快照")
    void shouldEvictBoundUsersWhenPermsChanged() {
        when(dao.selectById(MENU_ID)).thenReturn(oldMenu());
        when(dao.updateById(any(SysMenuEntitySys.class))).thenReturn(1);
        when(roleMenuService.getUserIdsByMenuId(MENU_ID)).thenReturn(Collections.singleton(1L));

        SysMenuDTO dto = dto();
        dto.setPerms("sys:menu:new");
        service.updateMenu(dto);

        verify(redisUtils).delete(MENU_CACHE_KEY);
        verify(authzCacheService).evict(Collections.singleton(1L));
    }

    @Test
    @DisplayName("更新影响 0 行 拒绝 不清缓存")
    void shouldThrowWhenUpdateAffectsZeroRows() {
        when(dao.selectById(MENU_ID)).thenReturn(oldMenu());
        when(dao.updateById(any(SysMenuEntitySys.class))).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateMenu(dto()));

        assertEquals(MENU_NOT_FOUND.getCode(), e.getCode());
        assertEquals("被修改的菜单不存在", e.getMsg());
        verify(redisUtils, never()).delete(anyString());
        verifyNoInteractions(authzCacheService);
    }

    /**
     * 构造一条旧菜单实体
     */
    private SysMenuEntitySys oldMenu() {
        SysMenuEntitySys menu = new SysMenuEntitySys();
        menu.setId(MENU_ID);
        menu.setPid(100L);
        menu.setMenuName("旧名称");
        menu.setMenuType("C");
        menu.setPerms("sys:menu:update");
        return menu;
    }

    /**
     * 构造一条修改参数
     */
    private SysMenuDTO dto() {
        SysMenuDTO dto = new SysMenuDTO();
        dto.setId(MENU_ID);
        dto.setPid(100L);
        dto.setMenuName("新名称");
        dto.setMenuType("C");
        dto.setSort(1);
        dto.setVisible(1);
        dto.setOpenStyle(0);
        return dto;
    }
}
