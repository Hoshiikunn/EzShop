package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色新增 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("角色新增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysRoleAddTest {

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
        ReflectionTestUtils.setField(service, "entityClass", SysRoleEntitySys.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysRoleEntitySys.class);
    }

    private SysRoleDTO dto() {
        SysRoleDTO dto = new SysRoleDTO();
        dto.setRoleName("运营");
        dto.setRoleKey("operator");
        dto.setSort(1);
        dto.setMenuIds(Collections.singleton(100L));
        return dto;
    }

    @Test
    @DisplayName("权限字符已存在 拒绝")
    void roleKeyExistsRejected() {
        when(roleDao.selectCount(any())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.addRole(dto()));

        assertEquals(103002, e.getCode());
    }

    @Test
    @DisplayName("并发唯一键冲突 转业务码")
    void duplicateKeyTranslated() {
        when(roleDao.selectCount(any())).thenReturn(0L);
        doThrow(new DuplicateKeyException("dup")).when(roleDao).insert(any(SysRoleEntitySys.class));

        BusinessException e = assertThrows(BusinessException.class, () -> service.addRole(dto()));

        assertEquals(103002, e.getCode());
    }

    @Test
    @DisplayName("成功 默认启用并绑定菜单")
    void successEnabledAndMenusBound() {
        when(roleDao.selectCount(any())).thenReturn(0L);
        doAnswer(invocation -> {
            SysRoleEntitySys entity = invocation.getArgument(0);
            entity.setId(5L);
            return 1;
        }).when(roleDao).insert(any(SysRoleEntitySys.class));

        service.addRole(dto());

        ArgumentCaptor<SysRoleEntitySys> captor = ArgumentCaptor.forClass(SysRoleEntitySys.class);
        verify(roleDao).insert(captor.capture());
        assertEquals(1, captor.getValue().getStatus());
        assertEquals(5L, captor.getValue().getId());
        verify(roleMenuService).saveOrUpdate(5L, Collections.singleton(100L));
    }
}
