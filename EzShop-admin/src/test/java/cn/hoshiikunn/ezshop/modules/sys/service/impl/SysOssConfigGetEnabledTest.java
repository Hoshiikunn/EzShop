package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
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

import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.DISABLE;
import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * OSS配置 启用配置获取 测试
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@DisplayName("OSS配置 启用配置获取")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigGetEnabledTest {

    private static final String RAW_SECRET = "sk-real-secret-value";

    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private SysOssConfigDao dao;

    @Mock
    private OssStorageClientRegistry registry;

    private SysOssConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssConfigServiceImpl(stringEncryptor, registry);
        ReflectionTestUtils.setField(service, "entityClass", SysOssConfigEntity.class);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysOssConfigEntity.class);
    }

    @Test
    @DisplayName("配置不存在 拒绝")
    void shouldThrowWhenConfigMissing() {
        when(dao.selectOne(any())).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.getEnabledConfig("admin"));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("OSS配置「admin」不存在", e.getMsg());
    }

    @Test
    @DisplayName("配置已禁用 拒绝")
    void shouldThrowWhenConfigDisabled() {
        SysOssConfigEntity entity = new SysOssConfigEntity();
        entity.setConfigKey("admin");
        entity.setProvider("aliyun");
        entity.setStatus(DISABLE.getValue());
        when(dao.selectOne(any())).thenReturn(entity);

        BusinessException e = assertThrows(BusinessException.class, () -> service.getEnabledConfig("admin"));

        assertEquals(OSS_CONFIG_DISABLED.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_DISABLED.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("返回客户端配置 SK解密")
    void shouldReturnClientConfigWithDecryptedSecret() {
        SysOssConfigEntity entity = new SysOssConfigEntity();
        entity.setConfigKey("admin");
        entity.setProvider("aliyun");
        entity.setEndpoint("https://oss-cn-chengdu.aliyuncs.com");
        entity.setRegion("cn-chengdu");
        entity.setBucketName("hoshiikunn-ezshop-dev");
        entity.setAccessKey("ak-test");
        entity.setSecretKey(stringEncryptor.encrypt(RAW_SECRET));
        entity.setPrefix("ezshop");
        entity.setStatus(ENABLE.getValue());
        when(dao.selectOne(any())).thenReturn(entity);

        OssClientConfig config = service.getEnabledConfig("admin");

        assertEquals("aliyun", config.getProvider());
        assertEquals("https://oss-cn-chengdu.aliyuncs.com", config.getEndpoint());
        assertEquals("cn-chengdu", config.getRegion());
        assertEquals("hoshiikunn-ezshop-dev", config.getBucketName());
        assertEquals("ak-test", config.getAccessKey());
        assertEquals("ezshop", config.getPrefix());
        assertEquals(RAW_SECRET, config.getSecretKey());
        assertNotEquals(entity.getSecretKey(), config.getSecretKey());
    }
}
