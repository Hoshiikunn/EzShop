package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserInitVO;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.crypto.digest.BCrypt;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户新增 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("用户新增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysUserAddTest {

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
        ReflectionTestUtils.setField(service, "baseMapper", userDao);
        ReflectionTestUtils.setField(service, "entityClass", SysUserEntitySys.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysUserEntitySys.class);
    }

    private SysUserDTO dto() {
        SysUserDTO dto = new SysUserDTO();
        dto.setUsername("newuser");
        dto.setRealName("新用户");
        dto.setGender(1);
        dto.setMobile("");
        dto.setEmail("");
        dto.setRoleIds(Collections.singleton(10L));
        return dto;
    }

    @Test
    @DisplayName("用户名已存在 拒绝")
    void usernameExistsRejected() {
        when(userDao.selectCount(any())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.addUser(dto()));

        assertEquals(102002, e.getCode());
    }

    @Test
    @DisplayName("手机号已被使用 拒绝")
    void mobileExistsRejected() {
        SysUserDTO dto = dto();
        dto.setMobile("13800000000");
        when(userDao.selectCount(any())).thenReturn(0L, 1L);

        BusinessException e = assertThrows(BusinessException.class, () -> service.addUser(dto));

        assertEquals(102003, e.getCode());
    }

    @Test
    @DisplayName("成功 初始密码6位可校验 空串归一 角色绑定")
    void successWithInitPasswordAndRoles() {
        when(userDao.selectCount(any())).thenReturn(0L);
        doAnswer(invocation -> {
            SysUserEntitySys entity = invocation.getArgument(0);
            entity.setId(1L);
            return 1;
        }).when(userDao).insert(any(SysUserEntitySys.class));

        SysUserInitVO vo = service.addUser(dto());

        assertEquals("newuser", vo.getUsername());
        assertEquals(6, vo.getInitPassword().length());
        ArgumentCaptor<SysUserEntitySys> captor = ArgumentCaptor.forClass(SysUserEntitySys.class);
        verify(userDao).insert(captor.capture());
        SysUserEntitySys saved = captor.getValue();
        assertTrue(BCrypt.checkpw(vo.getInitPassword(), saved.getPassword()));
        assertEquals(1, saved.getStatus());
        assertEquals(0, saved.getIsSuperAdmin());
        assertNull(saved.getMobile());
        assertNull(saved.getEmail());
        verify(userRoleService).saveOrUpdate(1L, Collections.singleton(10L));
    }
}
