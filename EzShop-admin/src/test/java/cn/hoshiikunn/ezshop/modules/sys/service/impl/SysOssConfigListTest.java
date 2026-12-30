package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssConfigListVO;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS配置列表 测试
 *
 * @author Hoshiikunn 2026-12-02
 */
@DisplayName("OSS配置列表")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigListTest {

    /**
     * 状态
     */
    private static final int DISABLED = 0;
    private static final int ENABLED = 1;
    /**
     * 测试用 SecretKey 明文，用于断言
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
    @DisplayName("库中有配置 全量返回")
    void shouldReturnAllConfigsWhenDatabaseHasRecords() {
        when(dao.selectList(any())).thenReturn(Arrays.asList(
                config(1L, "aliyun-prod", ENABLED),
                config(2L, "aliyun-dev", ENABLED),
                config(3L, "tencent-prod", DISABLED)));

        List<SysOssConfigListVO> result = service.getOssConfigList();

        assertEquals(3, result.size());
        assertEquals(new HashSet<>(Arrays.asList(1L, 2L, 3L)),
                result.stream().map(SysOssConfigListVO::getId).collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("库为空 返回空列表")
    void shouldReturnEmptyListWhenDatabaseIsEmpty() {
        when(dao.selectList(any())).thenReturn(Collections.emptyList());

        List<SysOssConfigListVO> result = service.getOssConfigList();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("字段映射 可展示字段逐项一致")
    void shouldMapDisplayFieldsWhenListingConfigs() {
        Date createTime = new Date();
        Date updateTime = new Date();
        SysOssConfigEntitySys config = config(1L, "aliyun-prod", ENABLED);
        config.setRegion("cn-shenzhen");
        config.setPrefix("ezshop/prod/");
        config.setDomain("https://static.example.com");
        config.setRemark("生产环境");
        config.setCreateTime(createTime);
        config.setUpdateTime(updateTime);
        when(dao.selectList(any())).thenReturn(Collections.singletonList(config));

        List<SysOssConfigListVO> result = service.getOssConfigList();

        assertEquals(1, result.size());
        SysOssConfigListVO vo = result.get(0);
        assertAll(
                () -> assertEquals(1L, vo.getId()),
                () -> assertEquals("阿里云-生产", vo.getConfigName()),
                () -> assertEquals("aliyun-prod", vo.getConfigKey()),
                () -> assertEquals("ALIYUN", vo.getProvider()),
                () -> assertEquals("https://oss-cn-shenzhen.aliyuncs.com", vo.getEndpoint()),
                () -> assertEquals("ezshop", vo.getBucketName()),
                () -> assertEquals(ENABLED, vo.getStatus()),
                () -> assertEquals(updateTime, vo.getUpdateTime())
        );
    }

    @Test
    @DisplayName("排序 启用优先，最近更新优先")
    void shouldSortByStatusAndUpdateTimeWhenListingConfigs() {
        when(dao.selectList(any())).thenReturn(Collections.emptyList());

        service.getOssConfigList();

        verify(dao).selectList(wrapperCaptor.capture());
        String sqlSegment = wrapperCaptor.getValue().getSqlSegment()
                .replaceAll("\\s+", " ").trim();
        assertEquals("ORDER BY status DESC,update_time DESC", sqlSegment);
    }

    @Test
    @DisplayName("凭证 列表不携带 AccessKey 与 SecretKey")
    void shouldHideCredentialsWhenListingConfigs() throws Exception {
        when(dao.selectList(any())).thenReturn(Collections.singletonList(
                config(1L, "aliyun-prod", ENABLED)));

        List<SysOssConfigListVO> result = service.getOssConfigList();

        SysOssConfigListVO vo = result.get(0);
        assertFalse(Arrays.stream(SysOssConfigListVO.class.getDeclaredFields())
                .anyMatch(field -> "accessKey".equals(field.getName())
                        || "secretKey".equals(field.getName())), "VO 不得声明凭证字段");
        String json = new ObjectMapper().writeValueAsString(vo);
        assertFalse(json.contains("accessKey"), json);
        assertFalse(json.contains("secretKey"), json);
        assertFalse(json.contains("LTAI5tBr31XcMkcY"), json);
        assertFalse(json.contains(RAW_SECRET), json);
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
        config.setSecretKey(RAW_SECRET);
        config.setStatus(status);
        return config;
    }
}
