package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleStatusDTO;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 角色启停 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("角色启停")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysRoleStatusTest {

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
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysRoleEntitySys.class);
    }

    private SysRoleStatusDTO dto(int status) {
        SysRoleStatusDTO dto = new SysRoleStatusDTO();
        dto.setId(ROLE_ID);
        dto.setStatus(status);
        return dto;
    }

    private SysRoleEntitySys existing(int status) {
        SysRoleEntitySys role = new SysRoleEntitySys();
        role.setId(ROLE_ID);
        role.setStatus(status);
        return role;
    }

    @Test
    @DisplayName("角色不存在 拒绝")
    void roleMissingRejected() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.changeRoleStatus(dto(0)));

        assertEquals(103001, e.getCode());
    }

    @Test
    @DisplayName("已是目标状态 直接返回不更新")
    void sameStatusSkipsUpdate() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing(1));

        service.changeRoleStatus(dto(1));

        verify(roleDao, never()).update(any(), any());
    }

    @Test
    @DisplayName("状态变更 走wrapper更新不刷审计")
    void statusChangeUsesWrapperUpdate() {
        when(roleDao.selectById(ROLE_ID)).thenReturn(existing(1));
        when(roleDao.update(isNull(), any())).thenReturn(1);
        when(userRoleService.getUserIdsByRoleId(ROLE_ID)).thenReturn(Collections.singleton(1L));

        service.changeRoleStatus(dto(0));

        verify(roleDao).update(isNull(), any());
        verify(authzCacheService).evict(Collections.singleton(1L));
    }
}
