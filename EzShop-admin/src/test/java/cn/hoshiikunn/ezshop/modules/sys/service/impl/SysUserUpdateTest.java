package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntity;
import cn.hoshiikunn.ezshop.modules.sys.oss.SysOssFileRecorder;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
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
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.USER_SUPER_ADMIN_UPDATE_FORBIDDEN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.NOT_SUPER_ADMIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * 用户修改 头像回收 测试
 *
 * @author Hoshiikunn 2026-12-15
 */
@DisplayName("用户修改")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserUpdateTest {

    private static final Long USER_ID = 1L;

    private static final Long OPERATOR_ID = 2L;

    private static final String OLD_AVATAR_KEY = "admin/avatar/2026/12/09/old.jpg";

    private static final String NEW_AVATAR_KEY = "admin/avatar/2026/12/15/new.jpg";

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

    private MockedStatic<SecurityUser> securityUserMock;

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
        // 守卫依赖当前登录人 静态 mock 在 setUp 开启 用例内按需打桩
        securityUserMock = mockStatic(SecurityUser.class);
    }

    @AfterEach
    void tearDown() {
        securityUserMock.close();
    }

    @Test
    @DisplayName("头像被更换 旧头像标记为待清理")
    void shouldMarkOldAvatarWhenChanged() {
        stubUpdateSuccess();

        service.updateUser(dto(NEW_AVATAR_KEY));

        verify(ossFileRecorder).markPendingClean(OLD_AVATAR_KEY);
    }

    @Test
    @DisplayName("头像被清空 旧头像标记为待清理")
    void shouldMarkOldAvatarWhenCleared() {
        stubUpdateSuccess();

        service.updateUser(dto(""));

        verify(ossFileRecorder).markPendingClean(OLD_AVATAR_KEY);
    }

    @Test
    @DisplayName("头像未变化 不标记")
    void shouldNotMarkWhenAvatarUnchanged() {
        stubUpdateSuccess();

        service.updateUser(dto(OLD_AVATAR_KEY));

        verify(ossFileRecorder, never()).markPendingClean(anyString());
    }

    @Test
    @DisplayName("用户不存在 拒绝")
    void shouldThrowWhenUserNotExist() {
        when(userDao.selectById(USER_ID)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateUser(dto(NEW_AVATAR_KEY)));

        assertEquals(USER_NOT_FOUND.getCode(), e.getCode());
        assertEquals("被修改的用户不存在", e.getMsg());
        verifyNoInteractions(ossFileRecorder);
    }

    @Test
    @DisplayName("非超管修改超管 拒绝")
    void shouldRejectWhenNonSuperUpdatesSuper() {
        stubOperator(NOT_SUPER_ADMIN.getValue());
        when(userDao.selectById(USER_ID)).thenReturn(superUser());

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateUser(dto(NEW_AVATAR_KEY)));

        assertEquals(USER_SUPER_ADMIN_UPDATE_FORBIDDEN.getCode(), e.getCode());
        assertEquals("禁止修改超级管理员", e.getMsg());
        verify(userDao, never()).updateById(any(SysUserEntity.class));
        verifyNoInteractions(ossFileRecorder);
    }

    @Test
    @DisplayName("操作者不存在 视同非超管 修改超管拒绝")
    void shouldRejectWhenOperatorMissing() {
        securityUserMock.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
        when(userDao.selectById(OPERATOR_ID)).thenReturn(null);
        when(userDao.selectById(USER_ID)).thenReturn(superUser());

        BusinessException e = assertThrows(BusinessException.class, () -> service.updateUser(dto(NEW_AVATAR_KEY)));

        assertEquals(USER_SUPER_ADMIN_UPDATE_FORBIDDEN.getCode(), e.getCode());
    }

    @Test
    @DisplayName("超管修改超管 放行")
    void shouldAllowWhenSuperUpdatesSuper() {
        stubOperator(IS_SUPER_ADMIN.getValue());
        when(userDao.selectById(USER_ID)).thenReturn(superUser());
        when(userDao.selectCount(any())).thenReturn(0L);
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);

        service.updateUser(dto(NEW_AVATAR_KEY));

        verify(ossFileRecorder).markPendingClean(OLD_AVATAR_KEY);
    }

    /**
     * 打桩当前操作人
     */
    private void stubOperator(Integer superFlag) {
        securityUserMock.when(SecurityUser::requireUserId).thenReturn(OPERATOR_ID);
        SysUserEntity operator = new SysUserEntity();
        operator.setId(OPERATOR_ID);
        operator.setIsSuperAdmin(superFlag);
        when(userDao.selectById(OPERATOR_ID)).thenReturn(operator);
    }

    /**
     * 构造一个超管目标用户
     */
    private SysUserEntity superUser() {
        SysUserEntity user = new SysUserEntity();
        user.setId(USER_ID);
        user.setUsername("admin");
        user.setIsSuperAdmin(IS_SUPER_ADMIN.getValue());
        user.setAvatarKey(OLD_AVATAR_KEY);
        user.setVersion(1);
        return user;
    }

    /**
     * 准备一次成功的修改：被修改的用户存在 唯一字段无冲突 更新生效
     */
    private void stubUpdateSuccess() {
        stubOperator(NOT_SUPER_ADMIN.getValue());
        SysUserEntity user = new SysUserEntity();
        user.setId(USER_ID);
        user.setUsername("user1");
        user.setAvatarKey(OLD_AVATAR_KEY);
        user.setVersion(1);
        when(userDao.selectById(USER_ID)).thenReturn(user);
        when(userDao.selectCount(any())).thenReturn(0L);
        when(userDao.updateById(any(SysUserEntity.class))).thenReturn(1);
    }

    /**
     * 构造一条修改参数
     */
    private SysUserDTO dto(String avatarKey) {
        SysUserDTO dto = new SysUserDTO();
        dto.setId(USER_ID);
        dto.setUsername("user1");
        dto.setRealName("测试用户");
        dto.setGender(1);
        dto.setAvatarKey(avatarKey);
        return dto;
    }
}
