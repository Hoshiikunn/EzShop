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

import java.time.Duration;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * OSS签名 测试
 *
 * @author Hoshiikunn 2026-12-10
 */
@DisplayName("OSS签名")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssSignTest {

    private static final String OBJECT_KEY = "admin/avatar/2026/12/10/a.jpg";
    private static final String SIGNED_URL = "https://hoshiikunn-ezshop-dev.oss-cn-chengdu.aliyuncs.com/admin/avatar/2026/12/10/a.jpg?Signature=abc";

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
    @DisplayName("按场景生成签名 URL")
    void shouldSignObjectKey() {
        OssClientConfig config = config();
        when(provider.getConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.sign(config, OBJECT_KEY, Duration.ofHours(1))).thenReturn(SIGNED_URL);

        String url = service.sign(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY);

        assertEquals(SIGNED_URL, url);
        verify(provider).getConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey());
        verify(client).sign(config, OBJECT_KEY, Duration.ofHours(1));
    }

    @Test
    @DisplayName("按配置键生成签名 URL")
    void shouldSignByConfigKey() {
        OssClientConfig config = config();
        when(provider.getConfig("internal")).thenReturn(config);
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.sign(config, OBJECT_KEY, Duration.ofHours(1))).thenReturn(SIGNED_URL);

        String url = service.sign("internal", OBJECT_KEY);

        assertEquals(SIGNED_URL, url);
        verify(provider).getConfig("internal");
        verify(client).sign(config, OBJECT_KEY, Duration.ofHours(1));
    }

    @Test
    @DisplayName("按配置键签名 配置不存在透传异常")
    void shouldThrowWhenConfigKeyMissing() {
        when(provider.getConfig("missing"))
                .thenThrow(new BusinessException(OSS_CONFIG_NOT_EXIST, "OSS配置「missing」不存在"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.sign("missing", OBJECT_KEY));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        verifyNoInteractions(registry, client);
    }

    @Test
    @DisplayName("服务商取值非法 拒绝")
    void shouldRejectWhenProviderInvalid() {
        OssClientConfig config = config();
        config.setProvider("foo");
        when(provider.getConfig(OssSceneEnum.ADMIN_AVATAR.getConfigKey())).thenReturn(config);

        BusinessException e = assertThrows(BusinessException.class, () -> service.sign(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY));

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
