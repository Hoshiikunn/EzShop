package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Arrays;

import static cn.hoshiikunn.ezshop.result.ResultCode.NOT_IMPLEMENTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * OSS存储客户端注册表 测试
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@DisplayName("OSS存储客户端注册表")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssStorageClientRegistryTest {

    @Mock
    private OssStorageClient aliyunClient;

    @Mock
    private OssStorageClient qcloudClient;

    @Test
    @DisplayName("按运营商取已注册策略")
    void shouldReturnClientWhenWired() {
        when(aliyunClient.provider()).thenReturn(OssProviderEnum.ALIYUN);
        when(qcloudClient.provider()).thenReturn(OssProviderEnum.QCLOUD);
        OssStorageClientRegistry registry = new OssStorageClientRegistry(Arrays.asList(aliyunClient, qcloudClient));

        assertSame(aliyunClient, registry.get(OssProviderEnum.ALIYUN));
        assertSame(qcloudClient, registry.get(OssProviderEnum.QCLOUD));
    }

    @Test
    @DisplayName("运营商未接入 拒绝")
    void shouldRejectWhenProviderNotWired() {
        when(aliyunClient.provider()).thenReturn(OssProviderEnum.ALIYUN);
        OssStorageClientRegistry registry = new OssStorageClientRegistry(Arrays.asList(aliyunClient));

        BusinessException e = assertThrows(BusinessException.class, () -> registry.get(OssProviderEnum.QINIU));

        assertEquals(NOT_IMPLEMENTED.getCode(), e.getCode());
        assertEquals("OSS服务商「qiniu」上传暂未接入", e.getMsg());
    }

    @Test
    @DisplayName("重复注册同一运营商 启动失败")
    void shouldFailWhenDuplicateProvider() {
        when(aliyunClient.provider()).thenReturn(OssProviderEnum.ALIYUN);

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new OssStorageClientRegistry(Arrays.asList(aliyunClient, aliyunClient)));

        assertEquals("OSS 存储客户端策略重复注册: ALIYUN", e.getMessage());
    }
}
