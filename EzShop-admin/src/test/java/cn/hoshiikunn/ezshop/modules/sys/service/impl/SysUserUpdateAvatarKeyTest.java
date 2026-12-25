package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntity;
import cn.hoshiikunn.ezshop.modules.sys.oss.SysOssFileRecorder;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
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

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.USER_NOT_FOUND;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.AVATAR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 用户头像对象键更换 测试
 *
 * @author Hoshiikunn 2026-12-25
 */
@DisplayName("用户头像对象键更换")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserUpdateAvatarKeyTest {

    private static final Long USER_ID = 1L;

    private static final String OLD_OBJECT_KEY = "admin/avatar/2026/12/09/old.jpg";

    private static final String NEW_OBJECT_KEY = "admin/avatar/2026/12/10/new.jpg";

    @Mock
    private TokenService tokenService;

    @Mock
    private SysUserRoleService userRoleService;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private SysOssFileRecorder ossFileRecorder;

    @Mock
    private SysUserDao userDao;

    private SysUserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysUserServiceImpl(tokenService, userRoleService, ossUploadService, ossFileRecorder);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", userDao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", SysUserEntity.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysUserEntity.class);
    }

    @Test
    @DisplayName("更换成功 登记新头像 旧头像已登记则标记")
    void shouldRegisterAndMarkOldAvatar() {
        when(userDao.selectById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);
        when(ossFileRecorder.markPendingClean(OLD_OBJECT_KEY)).thenReturn(true);

        String unmarked = service.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder).registerUsed(AVATAR, NEW_OBJECT_KEY, 3L);
        verify(ossFileRecorder).markPendingClean(OLD_OBJECT_KEY);
    }

    @Test
    @DisplayName("旧头像未登记 返回旧键交调用方直删")
    void shouldReturnOldKeyWhenUnregistered() {
        when(userDao.selectById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);
        when(ossFileRecorder.markPendingClean(OLD_OBJECT_KEY)).thenReturn(false);

        String unmarked = service.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L);

        assertEquals(OLD_OBJECT_KEY, unmarked);
        verify(ossFileRecorder).registerUsed(AVATAR, NEW_OBJECT_KEY, 3L);
    }

    @Test
    @DisplayName("无旧头像 不标记")
    void shouldSkipMarkWhenOldAbsent() {
        when(userDao.selectById(USER_ID)).thenReturn(user(null));
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);

        String unmarked = service.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder).registerUsed(AVATAR, NEW_OBJECT_KEY, 3L);
        verify(ossFileRecorder, never()).markPendingClean(anyString());
    }

    @Test
    @DisplayName("新旧对象键相同 不标记")
    void shouldSkipMarkWhenSameKey() {
        when(userDao.selectById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);

        String unmarked = service.updateAvatarKey(USER_ID, OLD_OBJECT_KEY, 3L);

        assertNull(unmarked);
        verify(ossFileRecorder, never()).markPendingClean(anyString());
    }

    @Test
    @DisplayName("用户不存在 拒绝")
    void shouldThrowWhenUserMissing() {
        when(userDao.selectById(USER_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L));

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals(USER_NOT_FOUND.getMsg(), e.getMsg());
        verifyNoInteractions(ossFileRecorder);
    }

    @Test
    @DisplayName("乐观锁失败 拒绝 不登记")
    void shouldThrowWhenOptimisticLockFails() {
        when(userDao.selectById(USER_ID)).thenReturn(user(OLD_OBJECT_KEY));
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateAvatarKey(USER_ID, NEW_OBJECT_KEY, 3L));

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("头像更换失败，请刷新后重试", e.getMsg());
        verify(ossFileRecorder, never()).registerUsed(any(), anyString(), anyLong());
    }

    /**
     * 构造一条用户实体
     */
    private SysUserEntity user(String avatarKey) {
        SysUserEntity user = new SysUserEntity();
        user.setId(USER_ID);
        user.setUsername("hoshii");
        user.setAvatarKey(avatarKey);
        user.setVersion(5);
        return user;
    }
}
