package cn.hoshiikunn.ezshop.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import javax.servlet.http.HttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * IP 工具测试类
 *
 * @author Hoshiikunn
 * @date 2026-11-30
 */
@DisplayName("IP 工具")
public class IpUtilsTest {

    @Test
    @DisplayName("优先取 X-Real-IP")
    void getClientIpXRealIp() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getHeader("X-Real-IP")).thenReturn("1.2.3.4");

        assertEquals("1.2.3.4", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("X-Real-IP 缺失时取 X-Forwarded-For 链首")
    void getClientIpXForwardedFor() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getHeader("X-Real-IP")).thenReturn(null);
        Mockito.when(request.getHeader("X-Forwarded-For")).thenReturn("5.6.7.8, 9.10.11.12");

        assertEquals("5.6.7.8", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("X-Real-IP 为 unknown 时忽略")
    void getClientIpUnknownRealIp() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getHeader("X-Real-IP")).thenReturn("unknown");
        Mockito.when(request.getHeader("X-Forwarded-For")).thenReturn("5.6.7.8");

        assertEquals("5.6.7.8", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("两个头都没有时取 remoteAddr")
    void getClientIpRemoteAddr() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRemoteAddr()).thenReturn("13.14.15.16");

        assertEquals("13.14.15.16", IpUtils.getClientIp(request));
    }

    @Test
    @DisplayName("IPv6 回环地址归一化为 127.0.0.1")
    void getClientIpIpv6Loopback() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getRemoteAddr()).thenReturn("0:0:0:0:0:0:0:1");

        assertEquals("127.0.0.1", IpUtils.getClientIp(request));
    }
}
