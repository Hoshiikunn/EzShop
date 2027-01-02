package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.NOT_SUPER_ADMIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * 用户批量删除 守卫测试类
 *
 * @author Hoshiikunn 2026-11-30
 */
@DisplayName("用户批量删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class SysUserBatchDeleteTest {

    /**
     * 操作人ID
     */
    private static final Long OPERATOR_ID = 999L;

    @Mock
    private TokenService tokenService;
    @Mock
    private AuthzCacheService authzCacheService;
    @Mock
    private SysUserRoleService userRoleService;
    @Mock
    private OssUploadService ossUploadService;
    @Mock
    private SysUserDao userDao;
    @Mock
    private OssFileRecorder ossFileRecorder;

    /**
     * 被标记为待清理的头像对象键
     */
    @Captor
    private ArgumentCaptor<Collection<String>> avatarKeysCaptor;

    private MockedStatic<SecurityUser> securityUserMock;
    private SysUserServiceImpl service;

    @BeforeEach
    void setUp() {
        // 构造真实实例后转 spy
        service = spy(new SysUserServiceImpl(tokenService, authzCacheService, userRoleService, ossUploadService, ossFileRecorder));
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", userDao);
        // 静态方法 requireUserId 固定返回操作人ID
        securityUserMock = mockStatic(SecurityUser.class);
        securityUserMock.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
    }

    @AfterEach
    void tearDown() {
        securityUserMock.close();
    }

    @Test
    @DisplayName("空集合拒绝 -> 请选择要删除的用户")
    void batchDeleteUsersEmpty() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.batchDeleteUsers(new HashSet<>()));

        assertEquals(USER_IDS_REQUIRED.getCode(), e.getCode());
        assertEquals(USER_IDS_REQUIRED.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("超过上限拒绝 -> 单次最多删除 100 个用户")
    void batchDeleteUsersSizeExceeded() {
        Set<Long> ids = LongStream.rangeClosed(1, 101).boxed().collect(Collectors.toSet());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.batchDeleteUsers(ids));

        assertEquals(USER_IDS_SIZE_EXCEEDED.getCode(), e.getCode());
        assertEquals(USER_IDS_SIZE_EXCEEDED.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("部分用户不存在拒绝")
    void batchDeleteUsersPartialMissing() {
        doReturn(Collections.singletonList(user(1L))).when(service).listByIds(anyCollection());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.batchDeleteUsers(new HashSet<>(Arrays.asList(1L, 2L))));

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("部分用户不存在或已被删除，请刷新后重试", e.getMsg());
    }

    @Test
    @DisplayName("不能删除当前登录账号")
    void batchDeleteUsersContainsSelf() {
        doReturn(Collections.singletonList(user(OPERATOR_ID))).when(service).listByIds(anyCollection());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.batchDeleteUsers(new HashSet<>(Collections.singletonList(OPERATOR_ID))));

        assertEquals(USER_SELF_DELETE_FORBIDDEN.getCode(), e.getCode());
        assertEquals(USER_SELF_DELETE_FORBIDDEN.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("批次包含超管整体拒绝")
    void batchDeleteUsersContainsSuperAdmin() {
        doReturn(Arrays.asList(user(1L), superAdmin(2L)))
                .when(service).listByIds(anyCollection());

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.batchDeleteUsers(new HashSet<>(Arrays.asList(1L, 2L))));

        assertEquals(USER_SUPER_ADMIN_DELETE_FORBIDDEN.getCode(), e.getCode());
        assertEquals(USER_SUPER_ADMIN_DELETE_FORBIDDEN.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("正常批次：墓碑更新、解绑角色、踢令牌")
    void batchDeleteUsersSuccess() {
        doReturn(Arrays.asList(user(1L), user(2L))).when(service).listByIds(anyCollection());
        doReturn(2).when(userDao).updateBatchTombstones(anyList(), eq(OPERATOR_ID));

        service.batchDeleteUsers(new HashSet<>(Arrays.asList(1L, 2L)));

        verify(userDao).updateBatchTombstones(anyList(), eq(OPERATOR_ID));
        verify(userRoleService).deleteByUserIds(new HashSet<>(Arrays.asList(1L, 2L)));
        verify(tokenService).removeToken(1L);
        verify(tokenService).removeToken(2L);
        verify(authzCacheService).evict(new HashSet<>(Arrays.asList(1L, 2L)));
    }

    @Test
    @DisplayName("正常批次：有头像的用户 其头像标记为待清理")
    void batchDeleteUsersMarksAvatarPendingClean() {
        doReturn(Arrays.asList(user(1L, "admin/avatar/a.jpg"), user(2L, "admin/avatar/b.jpg"), user(3L, null)))
                .when(service).listByIds(anyCollection());
        doReturn(3).when(userDao).updateBatchTombstones(anyList(), eq(OPERATOR_ID));

        service.batchDeleteUsers(new HashSet<>(Arrays.asList(1L, 2L, 3L)));

        // 没有头像的用户不会被传入
        verify(ossFileRecorder).markPendingClean(avatarKeysCaptor.capture());
        assertEquals(new HashSet<>(Arrays.asList("admin/avatar/a.jpg", "admin/avatar/b.jpg")),
                avatarKeysCaptor.getValue());
    }

    /**
     * 构造带头像的普通用户
     */
    private SysUserEntitySys user(Long id, String avatarKey) {
        SysUserEntitySys user = user(id);
        user.setAvatarKey(avatarKey);
        return user;
    }

    /**
     * 构造普通用户
     */
    private SysUserEntitySys user(Long id) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(id);
        user.setUsername("user" + id);
        user.setIsSuperAdmin(NOT_SUPER_ADMIN.getValue());
        return user;
    }

    /**
     * 构造超级管理员
     */
    private SysUserEntitySys superAdmin(Long id) {
        SysUserEntitySys user = user(id);
        user.setIsSuperAdmin(IS_SUPER_ADMIN.getValue());
        return user;
    }
}
