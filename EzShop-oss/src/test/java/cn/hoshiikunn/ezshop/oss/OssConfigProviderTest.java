package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.oss.dao.OssConfigDao;
import cn.hoshiikunn.ezshop.oss.entity.OssConfigEntitySys;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * OSS 配置提供者 测试
 *
 * @author Hoshiikunn 2026-12-29
 */
@DisplayName("OSS 配置提供者")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssConfigProviderTest {

    private static final String RAW_SECRET = "sk-real-secret-value";

    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private OssConfigDao dao;

    private OssConfigProviderImpl provider;

    @BeforeEach
    void setUp() {
        provider = new OssConfigProviderImpl(stringEncryptor);
        ReflectionTestUtils.setField(provider, "entityClass", OssConfigEntitySys.class);
        ReflectionTestUtils.setField(provider, "baseMapper", dao);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                OssConfigEntitySys.class);
    }

    private OssConfigEntitySys entity(int status) {
        OssConfigEntitySys entity = new OssConfigEntitySys();
        entity.setConfigKey("internal");
        entity.setProvider("aliyun");
        entity.setEndpoint("https://oss-cn-chengdu.aliyuncs.com");
        entity.setRegion("cn-chengdu");
        entity.setBucketName("hoshiikunn-ezshop-dev");
        entity.setAccessKey("ak-test");
        entity.setSecretKey(stringEncryptor.encrypt(RAW_SECRET));
        entity.setPrefix("ezshop");
        entity.setStatus(status);
        return entity;
    }

    @Test
    @DisplayName("配置不存在 拒绝")
    void shouldThrowWhenConfigMissing() {
        when(dao.selectOne(any())).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> provider.getEnabledConfig("internal"));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("OSS配置「internal」不存在", e.getMsg());
    }

    @Test
    @DisplayName("配置已禁用 获取启用配置拒绝")
    void shouldThrowWhenConfigDisabled() {
        when(dao.selectOne(any())).thenReturn(entity(0));

        BusinessException e = assertThrows(BusinessException.class, () -> provider.getEnabledConfig("internal"));

        assertEquals(OSS_CONFIG_DISABLED.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_DISABLED.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("获取启用配置 返回客户端配置 SK解密")
    void shouldReturnClientConfigWithDecryptedSecret() {
        OssConfigEntitySys entity = entity(1);
        when(dao.selectOne(any())).thenReturn(entity);

        OssClientConfig config = provider.getEnabledConfig("internal");

        assertEquals("aliyun", config.getProvider());
        assertEquals("https://oss-cn-chengdu.aliyuncs.com", config.getEndpoint());
        assertEquals("cn-chengdu", config.getRegion());
        assertEquals("hoshiikunn-ezshop-dev", config.getBucketName());
        assertEquals("ak-test", config.getAccessKey());
        assertEquals("ezshop", config.getPrefix());
        assertEquals(RAW_SECRET, config.getSecretKey());
        assertNotEquals(entity.getSecretKey(), config.getSecretKey());
    }

    @Test
    @DisplayName("getConfig 不校验启用状态 禁用也返回")
    void shouldReturnConfigRegardlessOfStatus() {
        when(dao.selectOne(any())).thenReturn(entity(0));

        OssClientConfig config = provider.getConfig("internal");

        assertEquals(RAW_SECRET, config.getSecretKey());
    }
}
