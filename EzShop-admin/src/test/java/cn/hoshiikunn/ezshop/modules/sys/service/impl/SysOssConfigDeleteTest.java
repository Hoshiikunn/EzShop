package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntitySys;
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

import static cn.hoshiikunn.ezshop.oss.result.OssResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * OSS配置删除 测试
 *
 * @author Hoshiikunn 2026-12-07
 */
@DisplayName("OSS配置删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigDeleteTest {

    /**
     * 状态
     */
    private static final int DISABLED = 0;
    private static final int ENABLED = 1;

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
    @DisplayName("配置不存在 拒绝")
    void shouldThrowWhenConfigNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.deleteOssConfig(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("被删除的OSS配置不存在", e.getMsg());
        verify(dao, never()).deleteById(1L);
    }

    @Test
    @DisplayName("已禁用的配置 物理删除")
    void shouldDeleteDisabledConfig() {
        when(dao.selectById(1L)).thenReturn(config(1L, DISABLED));
        when(dao.deleteById(1L)).thenReturn(1);

        service.deleteOssConfig(1L);

        verify(dao).deleteById(1L);
    }

    @Test
    @DisplayName("启用中的配置 也可直接删除")
    void shouldDeleteEnabledConfigWithoutDisablingFirst() {
        when(dao.selectById(1L)).thenReturn(config(1L, ENABLED));
        when(dao.deleteById(1L)).thenReturn(1);

        service.deleteOssConfig(1L);

        verify(dao).deleteById(1L);
    }

    @Test
    @DisplayName("更新行数为 0 抛出 OSS配置不存在")
    void shouldThrowWhenNoRowDeleted() {
        when(dao.selectById(1L)).thenReturn(config(1L, ENABLED));
        when(dao.deleteById(1L)).thenReturn(0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.deleteOssConfig(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("被删除的OSS配置不存在", e.getMsg());
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntitySys config(Long id, int status) {
        SysOssConfigEntitySys config = new SysOssConfigEntitySys();
        config.setId(id);
        config.setConfigName("阿里云-生产");
        config.setConfigKey("aliyun-prod");
        config.setProvider("ALIYUN");
        config.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        config.setBucketName("ezshop");
        config.setAccessKey("LTAI5tBr31XcMkcY");
        config.setSecretKey("sk-real-secret-value");
        config.setStatus(status);
        return config;
    }
}
