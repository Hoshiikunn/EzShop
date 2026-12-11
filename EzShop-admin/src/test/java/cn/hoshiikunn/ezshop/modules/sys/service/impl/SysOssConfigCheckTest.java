package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.oss.OssCheckResult;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.jasypt.encryption.StringEncryptor;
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

import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.DISABLE;
import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_CHECK_FAILED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_PROVIDER_NOT_SUPPORTED;
import static cn.hoshiikunn.ezshop.result.ResultCode.NOT_IMPLEMENTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * OSS配置 连通性测试 测试
 */
@DisplayName("OSS配置 连通性测试")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigCheckTest {

    private static final String RAW_SECRET = "sk-real-secret-value";

    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private SysOssConfigDao dao;

    @Mock
    private OssStorageClientRegistry registry;

    @Mock
    private OssStorageClient client;

    private SysOssConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssConfigServiceImpl(stringEncryptor, registry);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysOssConfigEntity.class);
    }

    @Test
    @DisplayName("配置不存在 拒绝")
    void shouldThrowWhenConfigMissing() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class, () -> service.checkConnectivity(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("被测试的OSS配置不存在", e.getMsg());
    }

    @Test
    @DisplayName("服务商取值非法 拒绝")
    void shouldRejectWhenProviderInvalid() {
        when(dao.selectById(1L)).thenReturn(entity(ENABLE.getValue(), "foo"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.checkConnectivity(1L));

        assertEquals(OSS_PROVIDER_NOT_SUPPORTED.getCode(), e.getCode());
        verifyNoInteractions(registry, client);
    }

    @Test
    @DisplayName("运营商未接入 原样透传")
    void shouldPropagateWhenProviderNotWired() {
        when(dao.selectById(1L)).thenReturn(entity(ENABLE.getValue(), "qcloud"));
        when(registry.get(OssProviderEnum.QCLOUD))
                .thenThrow(new BusinessException(NOT_IMPLEMENTED, "OSS服务商「qcloud」上传暂未接入"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.checkConnectivity(1L));

        assertEquals(NOT_IMPLEMENTED.getCode(), e.getCode());
        assertEquals("OSS服务商「qcloud」上传暂未接入", e.getMsg());
    }

    @Test
    @DisplayName("配置已禁用 探测不受影响")
    void shouldProbeWhenConfigDisabled() {
        when(dao.selectById(1L)).thenReturn(entity(DISABLE.getValue(), "aliyun"));
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.check(any(OssClientConfig.class))).thenReturn(new OssCheckResult(true, null));

        assertDoesNotThrow(() -> service.checkConnectivity(1L));

        // 禁用只拦写 探测属诊断读操作不受影响
        verify(client).check(any(OssClientConfig.class));
    }

    @Test
    @DisplayName("探测失败 转业务异常携带原因")
    void shouldThrowWithReasonWhenProbeFails() {
        when(dao.selectById(1L)).thenReturn(entity(ENABLE.getValue(), "aliyun"));
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.check(any(OssClientConfig.class))).thenReturn(new OssCheckResult(false, "凭证无效或错误"));

        BusinessException e = assertThrows(BusinessException.class, () -> service.checkConnectivity(1L));

        assertEquals(OSS_CONFIG_CHECK_FAILED.getCode(), e.getCode());
        assertEquals("连通性测试未通过，请检查 OSS 配置 (凭证无效或错误)", e.getMsg());
    }

    @Test
    @DisplayName("探测通过 SK解密后用于探测")
    void shouldPassWhenProbeSucceeds() {
        when(dao.selectById(1L)).thenReturn(entity(ENABLE.getValue(), "aliyun"));
        when(registry.get(OssProviderEnum.ALIYUN)).thenReturn(client);
        when(client.check(any(OssClientConfig.class))).thenReturn(new OssCheckResult(true, null));

        assertDoesNotThrow(() -> service.checkConnectivity(1L));

        // 探测用的客户端配置 SK 为解密后的明文
        ArgumentCaptor<OssClientConfig> captor = ArgumentCaptor.forClass(OssClientConfig.class);
        verify(client).check(captor.capture());
        assertEquals(RAW_SECRET, captor.getValue().getSecretKey());
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntity entity(Integer status, String provider) {
        SysOssConfigEntity entity = new SysOssConfigEntity();
        entity.setId(1L);
        entity.setConfigKey("admin");
        entity.setProvider(provider);
        entity.setEndpoint("https://oss-cn-chengdu.aliyuncs.com");
        entity.setBucketName("hoshiikunn-ezshop-dev");
        entity.setAccessKey("ak-test");
        entity.setSecretKey(stringEncryptor.encrypt(RAW_SECRET));
        entity.setStatus(status);
        return entity;
    }
}
