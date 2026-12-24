package cn.hoshiikunn.ezshop.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * IP 归属地工具测试类
 *
 * @author Hoshiikunn
 * @date 2026-11-30
 */
@DisplayName("IP 归属地工具")
public class AddressUtilsTest {

    @Test
    @DisplayName("内网 IP 返回 内网IP")
    void getRealAddressInnerIp() {
        assertEquals("内网IP",
                AddressUtils.getRealAddress("127.0.0.1"),
                "内网 IP 应直接返回内网IP文案");
    }

    @Test
    @DisplayName("公网 IP 解析出归属地")
    void getRealAddressPublicIp() {
        String location = AddressUtils.getRealAddress("114.114.114.114");
        assertTrue(location.contains("中国"));
        assertTrue(location.contains("江苏"));
    }

    @Test
    @DisplayName("非法输入返回 未知")
    void getRealAddressInvalid() {
        assertEquals("未知", AddressUtils.getRealAddress("not-an-ip"));
    }

    @Test
    @DisplayName("IPv6 暂不解析返回 未知")
    void getRealAddressIpv6() {
        assertEquals("未知", AddressUtils.getRealAddress("240e:1234::1"));
    }
}
