package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigAddDTO;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_KEY_EXISTS;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CREDENTIAL_MASKED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_PROVIDER_NOT_SUPPORTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * OSS配置新增 测试
 *
 * @author Hoshiikunn 2026-12-04
 */
@DisplayName("OSS配置新增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigSaveTest {

    /**
     * 初始状态
     */
    private static final int ENABLED = 1;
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
    @DisplayName("配置键已存在 拒绝")
    void shouldRejectWhenConfigKeyExists() {
        when(dao.selectCount(any())).thenReturn(1L);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.addOssConfig(configDto()));

        assertEquals(OSS_CONFIG_KEY_EXISTS.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_KEY_EXISTS.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("服务商不受支持 拒绝")
    void shouldRejectWhenProviderNotSupported() {
        SysOssConfigAddDTO dto = configDto();
        dto.setProvider("unknown");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.addOssConfig(dto));

        assertEquals(OSS_PROVIDER_NOT_SUPPORTED.getCode(), e.getCode());
        assertEquals(OSS_PROVIDER_NOT_SUPPORTED.getMsg(), e.getMsg());
        // 服务商校验前置 未触达数据库
        verify(dao, never()).insert(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("可选字段空串归一为 null")
    void shouldNormalizeBlankOptionalFieldsToNull() {
        when(dao.selectCount(any())).thenReturn(0L);
        SysOssConfigAddDTO dto = configDto();
        dto.setRegion("");
        dto.setPrefix("  ");
        dto.setDomain("");
        dto.setRemark("");

        service.addOssConfig(dto);

        verify(dao).insert(entityCaptor.capture());
        assertNull(entityCaptor.getValue().getRegion());
        assertNull(entityCaptor.getValue().getPrefix());
        assertNull(entityCaptor.getValue().getDomain());
        assertNull(entityCaptor.getValue().getRemark());
    }

    @Test
    @DisplayName("并发撞唯一键 转业务异常")
    void shouldTranslateDuplicateKeyExceptionWhenConfigKeyConflicts() {
        when(dao.selectCount(any())).thenReturn(0L);
        doThrow(new DuplicateKeyException("uk_config_key")).when(dao).insert(any(SysOssConfigEntity.class));

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.addOssConfig(configDto()));

        assertEquals(OSS_CONFIG_KEY_EXISTS.getCode(), e.getCode());
    }

    @Test
    @DisplayName("必填字段逐项拷贝到实体")
    void shouldCopyRequiredFieldsWhenSaving() {
        when(dao.selectCount(any())).thenReturn(0L);

        service.addOssConfig(configDto());

        verify(dao).insert(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals("阿里云-生产", entity.getConfigName());
        assertEquals("aliyun-prod", entity.getConfigKey());
        assertEquals("aliyun", entity.getProvider());
        assertEquals("https://oss-cn-shenzhen.aliyuncs.com", entity.getEndpoint());
        assertEquals("ezshop", entity.getBucketName());
        assertEquals("LTAI5tBr31XcMkcY", entity.getAccessKey());
        // SK 密文落库 不等于明文 且可解密回明文
        assertNotEquals(RAW_SECRET, entity.getSecretKey());
        assertEquals(RAW_SECRET, stringEncryptor.decrypt(entity.getSecretKey()));
        assertEquals(ENABLED, entity.getStatus());
    }

    @Test
    @DisplayName("凭证 首尾空白去除后入库")
    void shouldTrimCredentialsWhenSaving() {
        when(dao.selectCount(any())).thenReturn(0L);
        SysOssConfigAddDTO dto = configDto();
        dto.setAccessKey(" LTAI5tBr31XcMkcY ");
        dto.setSecretKey(" sk-real-secret-value ");

        service.addOssConfig(dto);

        verify(dao).insert(entityCaptor.capture());
        assertEquals("LTAI5tBr31XcMkcY", entityCaptor.getValue().getAccessKey());
        String storedSecret = entityCaptor.getValue().getSecretKey();
        // SK 密文落库 不等于明文 且可解密回明文
        assertNotEquals(RAW_SECRET, storedSecret);
        assertEquals(RAW_SECRET, stringEncryptor.decrypt(storedSecret));
    }

    /**
     * 构造一条新增配置参数
     */
    @Test
    @DisplayName("SecretKey 为掩码串 拒绝")
    void shouldRejectWhenSecretKeyMasked() {
        when(dao.selectCount(any())).thenReturn(0L);
        SysOssConfigAddDTO dto = configDto();
        dto.setSecretKey("abcdef****wxyz");

        BusinessException e = assertThrows(BusinessException.class, () -> service.addOssConfig(dto));

        assertEquals(OSS_CREDENTIAL_MASKED.getCode(), e.getCode());
        assertEquals(OSS_CREDENTIAL_MASKED.getMsg(), e.getMsg());
        verify(dao, never()).insert(any(SysOssConfigEntity.class));
    }

    private SysOssConfigAddDTO configDto() {
        SysOssConfigAddDTO dto = new SysOssConfigAddDTO();
        dto.setConfigName("阿里云-生产");
        dto.setConfigKey("aliyun-prod");
        dto.setProvider("aliyun");
        dto.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        dto.setBucketName("ezshop");
        dto.setAccessKey("LTAI5tBr31XcMkcY");
        dto.setSecretKey(RAW_SECRET);
        return dto;
    }
}
