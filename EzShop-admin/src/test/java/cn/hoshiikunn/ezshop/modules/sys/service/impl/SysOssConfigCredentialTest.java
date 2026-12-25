package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigCredentialDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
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
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CREDENTIAL_REQUIRED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CREDENTIAL_MASKED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * OSS配置更换凭证 测试
 *
 * @author Hoshiikunn 2026-12-07
 */
@DisplayName("OSS配置更换凭证")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigCredentialTest {

    /**
     * 测试用 SecretKey 明文，用于断言
     */
    private static final String RAW_SECRET = "sk-real-secret-value";

    /**
     * 加解密组件 用于密文往返断言
     */
    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private SysOssConfigDao dao;

    @Mock
    private OssStorageClientRegistry registry;

    @Captor
    private ArgumentCaptor<SysOssConfigEntity> entityCaptor;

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
    void shouldThrowWhenConfigNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(credentialDto()));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_NOT_EXIST.getMsg(), e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("凭证全为空白 拒绝")
    void shouldRejectWhenBothCredentialsBlank() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setAccessKey("  ");
        dto.setSecretKey("");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(dto));

        assertEquals(OSS_CREDENTIAL_REQUIRED.getCode(), e.getCode());
        assertEquals(OSS_CREDENTIAL_REQUIRED.getMsg(), e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("仅更换 AccessKey 去空白后入库 SecretKey 沿用原值")
    void shouldUpdateAccessKeyOnlyWhenOnlyAccessKeyPresent() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.updateById(any(SysOssConfigEntity.class))).thenReturn(1);
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setAccessKey(" LTAI5tBr31XcMkcY ");

        service.changeOssConfigCredential(dto);

        verify(dao).updateById(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals(1L, entity.getId());
        assertEquals("LTAI5tBr31XcMkcY", entity.getAccessKey());
        assertNull(entity.getSecretKey());
    }

    @Test
    @DisplayName("仅更换 SecretKey 去空白后入库 AccessKey 沿用原值")
    void shouldUpdateSecretKeyOnlyWhenOnlySecretKeyPresent() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.updateById(any(SysOssConfigEntity.class))).thenReturn(1);
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setSecretKey(" sk-new-secret-value ");

        service.changeOssConfigCredential(dto);

        verify(dao).updateById(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals(1L, entity.getId());
        assertNull(entity.getAccessKey());
        // SK 密文落库 不等于明文 且可解密回明文
        assertNotEquals("sk-new-secret-value", entity.getSecretKey());
        assertEquals("sk-new-secret-value", stringEncryptor.decrypt(entity.getSecretKey()));
    }

    @Test
    @DisplayName("两项同时更换 去空白后入库")
    void shouldUpdateBothCredentialsWhenBothPresent() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.updateById(any(SysOssConfigEntity.class))).thenReturn(1);
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setAccessKey(" LTAI5tBr31XcMkcY ");
        dto.setSecretKey(" sk-new-secret-value ");

        service.changeOssConfigCredential(dto);

        verify(dao).updateById(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals("LTAI5tBr31XcMkcY", entity.getAccessKey());
        // SK 密文落库 不等于明文 且可解密回明文
        assertNotEquals("sk-new-secret-value", entity.getSecretKey());
        assertEquals("sk-new-secret-value", stringEncryptor.decrypt(entity.getSecretKey()));
    }

    @Test
    @DisplayName("更新行数为 0 抛出 OSS配置不存在")
    void shouldThrowWhenNoRowUpdated() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.updateById(any(SysOssConfigEntity.class))).thenReturn(0);
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setAccessKey("LTAI5tBr31XcMkcY");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(dto));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_NOT_EXIST.getMsg(), e.getMsg());
    }

    /**
     * 构造一条配置实体
     */
    @Test
    @DisplayName("SecretKey 为掩码串 拒绝")
    void shouldRejectWhenSecretKeyMasked() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setSecretKey("abcdef****wxyz");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(dto));

        assertEquals(OSS_CREDENTIAL_MASKED.getCode(), e.getCode());
        assertEquals(OSS_CREDENTIAL_MASKED.getMsg(), e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("AccessKey 为掩码串 拒绝")
    void shouldRejectWhenAccessKeyMasked() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setAccessKey("LTAI5t****Ab12");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(dto));

        assertEquals(OSS_CREDENTIAL_MASKED.getCode(), e.getCode());
        assertEquals(OSS_CREDENTIAL_MASKED.getMsg(), e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("短凭证掩码形态 纯星号 拒绝")
    void shouldRejectWhenPureMask() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        SysOssConfigCredentialDTO dto = credentialDto();
        dto.setSecretKey("****");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigCredential(dto));

        assertEquals(OSS_CREDENTIAL_MASKED.getCode(), e.getCode());
        assertEquals(OSS_CREDENTIAL_MASKED.getMsg(), e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    private SysOssConfigEntity config(Long id) {
        SysOssConfigEntity config = new SysOssConfigEntity();
        config.setId(id);
        config.setConfigName("阿里云-生产");
        config.setConfigKey("aliyun-prod");
        config.setProvider("ALIYUN");
        config.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        config.setBucketName("ezshop");
        config.setAccessKey("LTAI5tBr31XcMkcY");
        config.setSecretKey(RAW_SECRET);
        config.setStatus(1);
        return config;
    }

    /**
     * 构造一条更换凭证参数
     */
    private SysOssConfigCredentialDTO credentialDto() {
        SysOssConfigCredentialDTO dto = new SysOssConfigCredentialDTO();
        dto.setId(1L);
        return dto;
    }
}
