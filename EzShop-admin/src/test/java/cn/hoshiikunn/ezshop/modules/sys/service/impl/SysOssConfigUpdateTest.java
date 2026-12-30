package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.oss.SysOssConfigUpdateDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntitySys;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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

import java.util.Map;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_PROVIDER_NOT_SUPPORTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * OSS配置修改 测试
 *
 * @author Hoshiikunn 2026-12-07
 */
@DisplayName("OSS配置修改")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigUpdateTest {

    /**
     * 加解密组件 用于构造 service
     */
    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private SysOssConfigDao dao;

    @Mock
    private OssStorageClientRegistry registry;

    @Captor
    private ArgumentCaptor<SysOssConfigEntitySys> entityCaptor;

    @Captor
    private ArgumentCaptor<Wrapper<SysOssConfigEntitySys>> wrapperCaptor;

    private SysOssConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssConfigServiceImpl(stringEncryptor, registry);
        ReflectionTestUtils.setField(service, "entityClass", SysOssConfigEntitySys.class);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysOssConfigEntitySys.class);
    }

    @Test
    @DisplayName("配置不存在 拒绝")
    void shouldRejectWhenConfigNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateOssConfig(updateDto()));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("被修改的OSS配置不存在", e.getMsg());
    }

    @Test
    @DisplayName("服务商不受支持 拒绝")
    void shouldRejectWhenProviderNotSupported() {
        SysOssConfigUpdateDTO dto = updateDto();
        dto.setProvider("foo");

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateOssConfig(dto));

        assertEquals(OSS_PROVIDER_NOT_SUPPORTED.getCode(), e.getCode());
        assertEquals(OSS_PROVIDER_NOT_SUPPORTED.getMsg(), e.getMsg());
        // 服务商校验前置 未触达数据库
        verify(dao, never()).update(any(SysOssConfigEntitySys.class), any());
    }

    @Test
    @DisplayName("可清空字段 空白即写入 NULL")
    void shouldClearOptionalFieldsWhenBlank() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.update(any(SysOssConfigEntitySys.class), any())).thenReturn(1);
        SysOssConfigUpdateDTO dto = updateDto();
        dto.setRegion("");
        dto.setPrefix("  ");
        dto.setDomain("");
        dto.setRemark("");

        service.updateOssConfig(dto);

        verify(dao).update(entityCaptor.capture(), wrapperCaptor.capture());
        LambdaUpdateWrapper<SysOssConfigEntitySys> wrapper =
                (LambdaUpdateWrapper<SysOssConfigEntitySys>) wrapperCaptor.getValue();
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("region"), sqlSet);
        assertTrue(sqlSet.contains("prefix"), sqlSet);
        assertTrue(sqlSet.contains("domain"), sqlSet);
        assertTrue(sqlSet.contains("remark"), sqlSet);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(null), "清空字段应绑定 NULL");
    }

    @Test
    @DisplayName("可清空字段 有值写入新值")
    void shouldWriteOptionalFieldsWhenPresent() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.update(any(SysOssConfigEntitySys.class), any())).thenReturn(1);
        SysOssConfigUpdateDTO dto = updateDto();
        dto.setRegion("cn-shenzhen");
        dto.setPrefix("ezshop/prod/");
        dto.setDomain("https://static.example.com");
        dto.setRemark("生产环境");

        service.updateOssConfig(dto);

        verify(dao).update(entityCaptor.capture(), wrapperCaptor.capture());
        LambdaUpdateWrapper<SysOssConfigEntitySys> wrapper =
                (LambdaUpdateWrapper<SysOssConfigEntitySys>) wrapperCaptor.getValue();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertTrue(params.containsValue("cn-shenzhen"));
        assertTrue(params.containsValue("ezshop/prod/"));
        assertTrue(params.containsValue("https://static.example.com"));
        assertTrue(params.containsValue("生产环境"));
    }

    @Test
    @DisplayName("必填字段拷贝到实体 受保护字段不进入更新")
    void shouldCopyRequiredFieldsAndSkipProtectedFields() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.update(any(SysOssConfigEntitySys.class), any())).thenReturn(1);

        service.updateOssConfig(updateDto());

        verify(dao).update(entityCaptor.capture(), wrapperCaptor.capture());
        SysOssConfigEntitySys entity = entityCaptor.getValue();
        assertEquals("阿里云-生产", entity.getConfigName());
        assertEquals("aliyun", entity.getProvider());
        assertEquals("https://oss-cn-shenzhen.aliyuncs.com", entity.getEndpoint());
        assertEquals("ezshop", entity.getBucketName());
        assertNull(entity.getConfigKey());
        assertNull(entity.getAccessKey());
        assertNull(entity.getSecretKey());
        assertNull(entity.getStatus());
    }

    @Test
    @DisplayName("更新行数为 0 抛出 OSS配置不存在")
    void shouldThrowWhenNoRowUpdated() {
        when(dao.selectById(1L)).thenReturn(config(1L));
        when(dao.update(any(SysOssConfigEntitySys.class), any())).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.updateOssConfig(updateDto()));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_NOT_EXIST.getMsg(), e.getMsg());
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntitySys config(Long id) {
        SysOssConfigEntitySys config = new SysOssConfigEntitySys();
        config.setId(id);
        config.setConfigName("阿里云-生产");
        config.setConfigKey("aliyun-prod");
        config.setProvider("aliyun");
        config.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        config.setBucketName("ezshop");
        config.setAccessKey("LTAI5tBr31XcMkcY");
        config.setSecretKey("sk-real-secret-value");
        config.setStatus(1);
        return config;
    }

    /**
     * 构造一条修改参数
     */
    private SysOssConfigUpdateDTO updateDto() {
        SysOssConfigUpdateDTO dto = new SysOssConfigUpdateDTO();
        dto.setId(1L);
        dto.setConfigName("阿里云-生产");
        dto.setProvider("aliyun");
        dto.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        dto.setBucketName("ezshop");
        return dto;
    }
}
