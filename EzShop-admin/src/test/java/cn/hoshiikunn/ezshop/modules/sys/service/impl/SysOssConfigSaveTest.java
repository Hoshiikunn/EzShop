package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * OSS配置新增 测试
 */
@DisplayName("OSS配置新增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigSaveTest {

    /**
     * 是否默认
     */
    private static final int NOT_DEFAULT = 0;
    private static final int DEFAULT = 1;
    /**
     * 初始状态
     */
    private static final int ENABLED = 1;
    /**
     * 测试用 SecretKey 明文，用于断言
     */
    private static final String RAW_SECRET = "sk-real-secret-value";

    @Mock
    private SysOssConfigDao dao;

    @Captor
    private ArgumentCaptor<SysOssConfigEntity> entityCaptor;

    private SysOssConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssConfigServiceImpl();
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
                () -> service.addOssConfig(configDto(DEFAULT)));

        assertEquals(OSS_CONFIG_KEY_EXISTS.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_KEY_EXISTS.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("标记默认 先清空旧默认再插入")
    void shouldClearOldDefaultWhenMarkedDefault() {
        when(dao.selectCount(any())).thenReturn(0L);

        service.addOssConfig(configDto(DEFAULT));

        verify(dao).update(isNull(), any());
        verify(dao).insert(entityCaptor.capture());
        assertEquals(DEFAULT, entityCaptor.getValue().getIsDefault());
    }

    @Test
    @DisplayName("非默认 不清空旧默认")
    void shouldNotClearOldDefaultWhenNotMarkedDefault() {
        when(dao.selectCount(any())).thenReturn(0L);

        service.addOssConfig(configDto(NOT_DEFAULT));

        verify(dao, never()).update(any(), any());
        verify(dao).insert(entityCaptor.capture());
        assertEquals(NOT_DEFAULT, entityCaptor.getValue().getIsDefault());
    }

    @Test
    @DisplayName("可选字段空串归一为 null")
    void shouldNormalizeBlankOptionalFieldsToNull() {
        when(dao.selectCount(any())).thenReturn(0L);
        SysOssConfigDTO dto = configDto(NOT_DEFAULT);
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
                () -> service.addOssConfig(configDto(DEFAULT)));

        assertEquals(OSS_CONFIG_KEY_EXISTS.getCode(), e.getCode());
    }

    @Test
    @DisplayName("必填字段逐项拷贝到实体")
    void shouldCopyRequiredFieldsWhenSaving() {
        when(dao.selectCount(any())).thenReturn(0L);

        service.addOssConfig(configDto(NOT_DEFAULT));

        verify(dao).insert(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals("阿里云-生产", entity.getConfigName());
        assertEquals("aliyun-prod", entity.getConfigKey());
        assertEquals("ALIYUN", entity.getProvider());
        assertEquals("https://oss-cn-shenzhen.aliyuncs.com", entity.getEndpoint());
        assertEquals("ezshop", entity.getBucketName());
        assertEquals("LTAI5tBr31XcMkcY", entity.getAccessKey());
        assertEquals(RAW_SECRET, entity.getSecretKey());
        assertEquals(ENABLED, entity.getStatus());
    }

    /**
     * 构造一条新增配置参数
     */
    private SysOssConfigDTO configDto(Integer isDefault) {
        SysOssConfigDTO dto = new SysOssConfigDTO();
        dto.setConfigName("阿里云-生产");
        dto.setConfigKey("aliyun-prod");
        dto.setProvider("ALIYUN");
        dto.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        dto.setBucketName("ezshop");
        dto.setAccessKey("LTAI5tBr31XcMkcY");
        dto.setSecretKey(RAW_SECRET);
        dto.setIsDefault(isDefault);
        return dto;
    }
}
