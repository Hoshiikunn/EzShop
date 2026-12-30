package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigInfoVO;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.Arrays;
import java.util.Date;

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * OSS配置详情 测试
 *
 * @author Hoshiikunn 2026-12-02
 */
@DisplayName("OSS配置详情")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigDetailTest {

    /**
     * 状态
     */
    private static final int DISABLED = 0;
    private static final int ENABLED = 1;
    /**
     * 测试用 SecretKey 明文，加解密与掩码断言均基于它
     */
    private static final String RAW_SECRET = "sk-real-secret-value";

    /**
     * 加解密组件 用于构造 service
     */
    private final StringEncryptor stringEncryptor = TestStringEncryptors.stringEncryptor();

    @Mock
    private SysOssConfigDao dao;

    @Mock
    private OssStorageClientRegistry registry;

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
    @DisplayName("存在 可展示字段逐项回显，AK 与 SK 掩码展示")
    void shouldReturnDisplayFieldsWhenConfigExists() {
        Date createTime = new Date();
        Date updateTime = new Date();
        SysOssConfigEntitySys config = config(1L, "aliyun-prod", ENABLED);
        config.setRegion("cn-shenzhen");
        config.setPrefix("ezshop/prod/");
        config.setDomain("https://static.example.com");
        config.setRemark("生产环境");
        config.setCreateTime(createTime);
        config.setUpdateTime(updateTime);
        when(dao.selectById(1L)).thenReturn(config);

        SysOssConfigInfoVO vo = service.getOssConfigInfo(1L);

        assertAll(
                () -> assertEquals(1L, vo.getId()),
                () -> assertEquals("阿里云-生产", vo.getConfigName()),
                () -> assertEquals("aliyun-prod", vo.getConfigKey()),
                () -> assertEquals("ALIYUN", vo.getProvider()),
                () -> assertEquals("https://oss-cn-shenzhen.aliyuncs.com", vo.getEndpoint()),
                () -> assertEquals("cn-shenzhen", vo.getRegion()),
                () -> assertEquals("ezshop", vo.getBucketName()),
                () -> assertEquals("ezshop/prod/", vo.getPrefix()),
                () -> assertEquals("https://static.example.com", vo.getDomain()),
                () -> assertEquals("LTAI5t****MkcY", vo.getAccessKey()),
                () -> assertEquals("sk-rea****alue", vo.getSecretKey()),
                () -> assertEquals(ENABLED, vo.getStatus()),
                () -> assertEquals("生产环境", vo.getRemark()),
                () -> assertEquals(createTime, vo.getCreateTime()),
                () -> assertEquals(updateTime, vo.getUpdateTime())
        );
    }

    @Test
    @DisplayName("凭证 详情携带 AccessKey 与 SecretKey 掩码")
    void shouldCarryMaskedCredentialsWhenQueryingDetail() throws Exception {
        when(dao.selectById(1L)).thenReturn(config(1L, "aliyun-prod", ENABLED));

        SysOssConfigInfoVO vo = service.getOssConfigInfo(1L);

        assertTrue(Arrays.stream(SysOssConfigInfoVO.class.getDeclaredFields())
                .anyMatch(field -> "secretKey".equals(field.getName())), "VO 应声明 secretKey 字段");
        String json = new ObjectMapper().writeValueAsString(vo);
        assertTrue(json.contains("secretKey"), json);
        assertTrue(json.contains("LTAI5t****MkcY"), json);
        assertTrue(json.contains("sk-rea****alue"), json);
        assertFalse(json.contains(RAW_SECRET), json);
    }

    @Test
    @DisplayName("过短凭证 整体掩码")
    void shouldFullyMaskShortCredentialWhenQueryingDetail() {
        SysOssConfigEntitySys config = config(1L, "aliyun-prod", ENABLED);
        config.setAccessKey("AK12345");
        when(dao.selectById(1L)).thenReturn(config);

        SysOssConfigInfoVO vo = service.getOssConfigInfo(1L);

        assertEquals("****", vo.getAccessKey());
        assertEquals("sk-rea****alue", vo.getSecretKey());
    }

    @Test
    @DisplayName("不存在 抛出 OSS配置不存在")
    void shouldThrowWhenConfigDoesNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.getOssConfigInfo(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_NOT_EXIST.getMsg(), e.getMsg());
    }

    @Test
    @DisplayName("状态 禁用配置也可查看")
    void shouldReturnDisabledConfigWhenQueryingDetail() {
        when(dao.selectById(1L)).thenReturn(config(1L, "aliyun-prod", DISABLED));

        SysOssConfigInfoVO vo = service.getOssConfigInfo(1L);

        assertEquals(DISABLED, vo.getStatus());
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntitySys config(Long id, String configKey, int status) {
        SysOssConfigEntitySys config = new SysOssConfigEntitySys();
        config.setId(id);
        config.setConfigName("阿里云-生产");
        config.setConfigKey(configKey);
        config.setProvider("ALIYUN");
        config.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        config.setBucketName("ezshop");
        config.setAccessKey("LTAI5tBr31XcMkcY");
        // 库中 SK 为密文 详情解密后掩码
        config.setSecretKey(stringEncryptor.encrypt(RAW_SECRET));
        config.setStatus(status);
        return config;
    }
}
