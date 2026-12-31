package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * OSS删除 测试
 *
 * @author Hoshiikunn 2026-12-10
 */
@DisplayName("OSS删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssDeleteTest {

    private static final String OBJECT_KEY = "admin/avatar/2026/12/10/a.jpg";

    @Mock
    private OssConfigProvider provider;

    @Mock
    private OssStorageClientRegistry registry;

    @Mock
    private OssStorageClient client;

    private OssUploadServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new OssUploadServiceImpl(provider, registry, new OssProperties());
    }

    @Test
    @DisplayName("按场景删除对象")
    void shouldDeleteObject() {
        OssClientConfig config = config();
        when(provider.getConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);

        service.delete(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY);

        verify(client).delete(config, OBJECT_KEY);
    }

    @Test
    @DisplayName("服务商取值非法 拒绝")
    void shouldRejectWhenProviderInvalid() {
        OssClientConfig config = config();
        config.setProvider("foo");
        when(provider.getConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);

        BusinessException e = assertThrows(BusinessException.class, () -> service.delete(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY));

        assertEquals(INTERNAL_SERVER_ERROR.getCode(), e.getCode());
        assertEquals("OSS配置服务商取值非法", e.getMsg());
        verifyNoInteractions(registry, client);
    }

    /**
     * 构造一条 OSS 客户端配置
     */
    private OssClientConfig config() {
        OssClientConfig config = new OssClientConfig();
        config.setProvider("aliyun");
        config.setEndpoint("https://oss-cn-chengdu.aliyuncs.com");
        config.setBucketName("hoshiikunn-ezshop-dev");
        config.setAccessKey("ak-test");
        config.setSecretKey("sk-test");
        return config;
    }
}
