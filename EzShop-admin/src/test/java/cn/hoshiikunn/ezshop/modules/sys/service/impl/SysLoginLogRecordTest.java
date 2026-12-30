package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.dao.SysLoginLogDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysLoginLogEntitySys;
import cn.hoshiikunn.ezshop.utils.AddressUtils;
import cn.hoshiikunn.ezshop.utils.IpUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import javax.servlet.http.HttpServletRequest;

import static cn.hoshiikunn.ezshop.modules.sys.enums.LoginStatusEnum.SUCCESS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 登录日志记录 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("登录日志记录")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysLoginLogRecordTest {

    private static final String IP = "1.2.3.4";

    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    @Mock
    private SysLoginLogDao loginLogDao;

    @Mock
    private HttpServletRequest request;

    private SysLoginLogServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysLoginLogServiceImpl();
        ReflectionTestUtils.setField(service, "baseMapper", loginLogDao);
    }

    @Test
    @DisplayName("完整记录IP地点与浏览器标识")
    void recordsFullContext() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
             MockedStatic<AddressUtils> addressUtils = mockStatic(AddressUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            addressUtils.when(() -> AddressUtils.getRealAddress(IP)).thenReturn("内网IP");
            when(request.getHeader("User-Agent")).thenReturn(UA);

            service.recordLogin("admin", request, SUCCESS, "登录成功");

            ArgumentCaptor<SysLoginLogEntitySys> captor = ArgumentCaptor.forClass(SysLoginLogEntitySys.class);
            verify(loginLogDao).insert(captor.capture());
            SysLoginLogEntitySys saved = captor.getValue();
            assertEquals("admin", saved.getUsername());
            assertEquals(IP, saved.getIp());
            assertEquals("内网IP", saved.getLoginLocation());
            assertEquals(1, saved.getStatus());
            assertEquals("登录成功", saved.getMessage());
            assertNotEquals("未知", saved.getOs());
            assertNotEquals("未知", saved.getBrowser());
        }
    }

    @Test
    @DisplayName("无User-Agent 操作系统与浏览器记未知")
    void missingUserAgentFallsBackToUnknown() {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
             MockedStatic<AddressUtils> addressUtils = mockStatic(AddressUtils.class)) {
            ipUtils.when(() -> IpUtils.getClientIp(request)).thenReturn(IP);
            addressUtils.when(() -> AddressUtils.getRealAddress(IP)).thenReturn("内网IP");
            when(request.getHeader("User-Agent")).thenReturn(null);

            service.recordLogin("admin", request, SUCCESS, "登录成功");

            ArgumentCaptor<SysLoginLogEntitySys> captor = ArgumentCaptor.forClass(SysLoginLogEntitySys.class);
            verify(loginLogDao).insert(captor.capture());
            assertEquals("未知", captor.getValue().getOs());
            assertEquals("未知", captor.getValue().getBrowser());
        }
    }
}
