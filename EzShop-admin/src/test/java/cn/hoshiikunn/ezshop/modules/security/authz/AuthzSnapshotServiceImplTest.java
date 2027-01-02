package cn.hoshiikunn.ezshop.modules.security.authz;

import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 用户授权快照 测试
 *
 * @author Hoshiikunn 2027-01-02
 */
@DisplayName("用户授权快照")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class AuthzSnapshotServiceImplTest {

    private static final Long USER_ID = 1L;

    @Mock
    private SysUserService userService;

    @Mock
    private AuthzCacheService authzCacheService;

    private AuthzSnapshotServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthzSnapshotServiceImpl(userService, authzCacheService);
    }

    @Test
    @DisplayName("缓存命中 不查库")
    void shouldReturnCachedSnapshotWithoutDbQuery() {
        AuthzSnapshot cached = new AuthzSnapshot(USER_ID, true, false,
                Collections.singleton("operator"), Collections.singleton("sys:user:query"));
        when(authzCacheService.get(USER_ID)).thenReturn(cached);

        AuthzSnapshot snapshot = service.getOrLoad(USER_ID);

        assertSame(cached, snapshot);
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("缓存未命中 普通用户加载角色权限并回填")
    void shouldLoadAndCacheNormalUserSnapshot() {
        when(authzCacheService.get(USER_ID)).thenReturn(null);
        when(userService.getById(USER_ID)).thenReturn(user(0, 1));
        when(userService.getRoleKeysByUserId(USER_ID)).thenReturn(Collections.singleton("operator"));
        when(userService.getPermsByUserId(USER_ID)).thenReturn(Collections.singleton("sys:user:query"));

        AuthzSnapshot snapshot = service.getOrLoad(USER_ID);

        assertEquals(USER_ID, snapshot.getUserId());
        assertEquals(Boolean.TRUE, snapshot.getEnabled());
        assertEquals(Boolean.FALSE, snapshot.getSuperAdmin());
        assertEquals(Collections.singleton("operator"), snapshot.getRoleKeys());
        assertEquals(Collections.singleton("sys:user:query"), snapshot.getPerms());
        verify(authzCacheService).put(snapshot);
    }

    @Test
    @DisplayName("缓存未命中 超管固定全量权限")
    void shouldLoadSuperAdminSnapshotWithAllPermissions() {
        when(authzCacheService.get(USER_ID)).thenReturn(null);
        when(userService.getById(USER_ID)).thenReturn(user(1, 1));
        when(userService.getRoleKeysByUserId(USER_ID)).thenReturn(Collections.singleton("admin"));

        AuthzSnapshot snapshot = service.getOrLoad(USER_ID);

        assertEquals(Boolean.TRUE, snapshot.getSuperAdmin());
        assertEquals(Collections.singleton("*"), snapshot.getPerms());
        verify(authzCacheService).put(snapshot);
    }

    @Test
    @DisplayName("用户禁用 返回空且不回填缓存")
    void shouldReturnNullWhenUserDisabled() {
        when(authzCacheService.get(USER_ID)).thenReturn(null);
        when(userService.getById(USER_ID)).thenReturn(user(0, 0));

        assertNull(service.getOrLoad(USER_ID));

        verify(authzCacheService, never()).put(any(AuthzSnapshot.class));
    }

    @Test
    @DisplayName("用户不存在 返回空且不回填缓存")
    void shouldReturnNullWhenUserMissing() {
        when(authzCacheService.get(USER_ID)).thenReturn(null);
        when(userService.getById(USER_ID)).thenReturn(null);

        assertNull(service.getOrLoad(USER_ID));

        verify(authzCacheService, never()).put(any(AuthzSnapshot.class));
    }

    /**
     * 构造一条用户实体
     */
    private SysUserEntitySys user(int superAdmin, int status) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(USER_ID);
        user.setUsername("admin");
        user.setIsSuperAdmin(superAdmin);
        user.setStatus(status);
        return user;
    }
}
