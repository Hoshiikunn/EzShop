package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.online.SysOnlineUserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 在线会话列表 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("在线会话列表")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOnlineListTest {

    @Mock
    private TokenService tokenService;

    @Mock
    private SysUserService userService;

    private SysOnlineServiceImpl onlineService;

    @BeforeEach
    void setUp() {
        onlineService = new SysOnlineServiceImpl(tokenService, userService);
    }

    private SysUserEntitySys user(Long id, String username, Date lastLoginTime) {
        SysUserEntitySys user = new SysUserEntitySys();
        user.setId(id);
        user.setUsername(username);
        user.setRealName("姓名" + id);
        user.setLastLoginIp("1.2.3." + id);
        user.setLastLoginTime(lastLoginTime);
        return user;
    }

    @Test
    @DisplayName("无在线用户返回空列表且不查库")
    void emptyOnlineSkipsDb() {
        when(tokenService.listOnlineUserIds()).thenReturn(Collections.emptySet());

        assertEquals(0, onlineService.listOnline().size());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("字段映射完整 按最后登录时间倒序")
    void mapsFieldsAndSortsByLastLoginDesc() {
        Date older = new Date(System.currentTimeMillis() - 3600_000L);
        Date newer = new Date();
        when(tokenService.listOnlineUserIds()).thenReturn(new HashSet<>(Arrays.asList(1L, 2L)));
        when(userService.listByIds(anyCollection()))
                .thenReturn(Arrays.asList(user(1L, "admin", older), user(2L, "hoshi", newer)));

        List<SysOnlineUserVO> list = onlineService.listOnline();

        assertEquals(2, list.size());
        assertEquals(2L, list.get(0).getUserId());
        assertEquals("hoshi", list.get(0).getUsername());
        assertEquals("姓名2", list.get(0).getRealName());
        assertEquals("1.2.3.2", list.get(0).getLastLoginIp());
        assertEquals(newer, list.get(0).getLastLoginTime());
        assertEquals(1L, list.get(1).getUserId());
    }
}
