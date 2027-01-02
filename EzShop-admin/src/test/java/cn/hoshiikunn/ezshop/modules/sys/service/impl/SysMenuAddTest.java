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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 菜单新增 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("菜单新增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysMenuAddTest {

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

    @Mock
    private MenuValidator validator;

    private SysMenuServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysMenuServiceImpl(validatorRegistry, roleMenuService, redisUtils, authzCacheService);
        ReflectionTestUtils.setField(service, "baseMapper", menuDao);
        ReflectionTestUtils.setField(service, "entityClass", SysMenuEntitySys.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysMenuEntitySys.class);
    }

    private SysMenuDTO dto(Long pid, String type) {
        SysMenuDTO dto = new SysMenuDTO();
        dto.setPid(pid);
        dto.setMenuName("测试菜单");
        dto.setMenuType(type);
        dto.setSort(1);
        return dto;
    }

    private SysMenuEntitySys parent(String type) {
        SysMenuEntitySys parent = new SysMenuEntitySys();
        parent.setId(10L);
        parent.setMenuType(type);
        return parent;
    }

    @Test
    @DisplayName("权限点不可挂根")
    void permissionAtRootRejected() {
        BusinessException e = assertThrows(BusinessException.class, () -> service.addMenu(dto(0L, "F")));

        assertEquals(104004, e.getCode());
    }

    @Test
    @DisplayName("父菜单不存在 拒绝")
    void parentMissingRejected() {
        when(menuDao.selectById(10L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.addMenu(dto(10L, "C")));

        assertEquals(104001, e.getCode());
    }

    @Test
    @DisplayName("目录下不可挂权限点")
    void permissionUnderDirectoryRejected() {
        when(menuDao.selectById(10L)).thenReturn(parent("M"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.addMenu(dto(10L, "F")));

        assertEquals(104004, e.getCode());
    }

    @Test
    @DisplayName("同级名称已存在 拒绝")
    void sameLevelNameExistsRejected() {
        when(validatorRegistry.getValidator("M")).thenReturn(validator);
        when(menuDao.selectCount(any())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.addMenu(dto(0L, "M")));

        assertEquals(104003, e.getCode());
    }

    @Test
    @DisplayName("根目录新增成功 校验器分发并清缓存")
    void rootDirectorySuccess() {
        when(validatorRegistry.getValidator("M")).thenReturn(validator);
        when(menuDao.selectCount(any())).thenReturn(0L);
        when(menuDao.insert(any(SysMenuEntitySys.class))).thenReturn(1);

        service.addMenu(dto(0L, "M"));

        verify(validator).validateFields(any(SysMenuDTO.class));
        verify(menuDao).insert(any(SysMenuEntitySys.class));
        verify(redisUtils).delete(CACHE_KEY);
    }

    @Test
    @DisplayName("目录下挂菜单成功 走新增场景校验")
    void menuUnderDirectorySuccess() {
        when(menuDao.selectById(10L)).thenReturn(parent("M"));
        when(validatorRegistry.getValidator("C")).thenReturn(validator);
        when(menuDao.selectCount(any())).thenReturn(0L);
        when(menuDao.insert(any(SysMenuEntitySys.class))).thenReturn(1);

        service.addMenu(dto(10L, "C"));

        verify(validator).validateFields(any(SysMenuDTO.class));
        verify(validator).validateOnCreate(any(SysMenuDTO.class), any(SysMenuEntitySys.class));
        verify(redisUtils).delete(CACHE_KEY);
    }
}
