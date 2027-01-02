package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.USER_NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/**
 * 用户启停 测试
 *
 * @author Hoshiikunn 2026-12-25
 */
@DisplayName("用户启停")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserStatusTest {

    private static final Long USER_ID = 1L;

    private static final Long OPERATOR_ID = 2L;

    @Mock
    private TokenService tokenService;

    @Mock
    private AuthzCacheService authzCacheService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private OssFileRecorder ossFileRecorder;

    @Mock
    private SysUserDao userDao;

    private SysUserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysUserServiceImpl(tokenService, authzCacheService, userRoleService, ossUploadService, ossFileRecorder);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", userDao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", SysUserEntitySys.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysUserEntitySys.class);
    }

    @Test
    @DisplayName("禁用成功 踢令牌")
    void shouldRemoveTokenWhenDisableSuccess() {
        when(userDao.selectById(USER_ID)).thenReturn(user(1));
        when(userDao.updateById(any(SysUserEntitySys.class))).thenReturn(1);

        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
            service.changeUserStatus(dto(0));
        }

        verify(tokenService).removeToken(USER_ID);
        verify(authzCacheService).evict(USER_ID);
    }

    @Test
    @DisplayName("启用成功 不踢令牌")
    void shouldNotRemoveTokenWhenEnableSuccess() {
        when(userDao.selectById(USER_ID)).thenReturn(user(0));
        when(userDao.updateById(any(SysUserEntitySys.class))).thenReturn(1);

        service.changeUserStatus(dto(1));

        verify(tokenService, never()).removeToken(anyLong());
        verify(authzCacheService).evict(USER_ID);
    }

    @Test
    @DisplayName("乐观锁失败 拒绝 不踢令牌")
    void shouldThrowWhenOptimisticLockFails() {
        when(userDao.selectById(USER_ID)).thenReturn(user(1));
        when(userDao.updateById(any(SysUserEntitySys.class))).thenReturn(0);

        BusinessException e;
        try (MockedStatic<SecurityUser> security = mockStatic(SecurityUser.class)) {
            security.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
            e = assertThrows(BusinessException.class, () -> service.changeUserStatus(dto(0)));
        }

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("被修改的用户不存在", e.getMsg());
        verify(tokenService, never()).removeToken(anyLong());
        verifyNoInteractions(authzCacheService);
    }

    /**
     * 构造一条用户实体
     */
    private SysUserEntitySys user(Integer status) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(USER_ID);
        user.setUsername("user1");
        user.setStatus(status);
        user.setIsSuperAdmin(0);
        user.setVersion(5);
        return user;
    }

    /**
     * 构造一条启停参数
     */
    private SysUserStatusDTO dto(Integer status) {
        SysUserStatusDTO dto = new SysUserStatusDTO();
        dto.setId(USER_ID);
        dto.setStatus(status);
        return dto;
    }
}
