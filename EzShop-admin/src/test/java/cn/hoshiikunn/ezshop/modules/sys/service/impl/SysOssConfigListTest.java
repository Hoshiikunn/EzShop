package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS配置列表 测试
 */
@DisplayName("OSS配置列表")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigListTest {

    /**
     * 是否默认
     */
    private static final int NOT_DEFAULT = 0;
    private static final int DEFAULT = 1;
    /**
     * 状态
     */
    private static final int DISABLED = 0;
    private static final int ENABLED = 1;
    /**
     * 测试用 SecretKey 明文，用于断言
     */
    private static final String RAW_SECRET = "sk-real-secret-value";

    @Mock
    private SysOssConfigDao dao;

    @Captor
    private ArgumentCaptor<Wrapper<SysOssConfigEntity>> wrapperCaptor;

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
    @DisplayName("库中有配置 全量返回")
    void shouldReturnAllConfigsWhenDatabaseHasRecords() {
        when(dao.selectList(any())).thenReturn(Arrays.asList(
                config(1L, "aliyun-prod", DEFAULT, ENABLED),
                config(2L, "aliyun-dev", NOT_DEFAULT, ENABLED),
                config(3L, "tencent-prod", NOT_DEFAULT, DISABLED)));

        List<SysOssConfigVO> result = service.getOssConfigList();

        assertEquals(3, result.size());
        assertEquals(new HashSet<>(Arrays.asList(1L, 2L, 3L)),
                result.stream().map(SysOssConfigVO::getId).collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("库为空 返回空列表")
    void shouldReturnEmptyListWhenDatabaseIsEmpty() {
        when(dao.selectList(any())).thenReturn(Collections.emptyList());

        List<SysOssConfigVO> result = service.getOssConfigList();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("字段映射 可展示字段逐项一致，AccessKey ID 原样回显")
    void shouldMapDisplayFieldsWhenListingConfigs() {
        Date createTime = new Date();
        Date updateTime = new Date();
        SysOssConfigEntity config = config(1L, "aliyun-prod", DEFAULT, ENABLED);
        config.setRegion("cn-shenzhen");
        config.setPrefix("ezshop/prod/");
        config.setDomain("https://static.example.com");
        config.setRemark("生产环境");
        config.setCreateTime(createTime);
        config.setUpdateTime(updateTime);
        when(dao.selectList(any())).thenReturn(Collections.singletonList(config));

        List<SysOssConfigVO> result = service.getOssConfigList();

        assertEquals(1, result.size());
        SysOssConfigVO vo = result.get(0);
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
                () -> assertEquals("LTAI5tBr31XcMkcY", vo.getAccessKey()),
                () -> assertEquals(DEFAULT, vo.getIsDefault()),
                () -> assertEquals(ENABLED, vo.getStatus()),
                () -> assertEquals("生产环境", vo.getRemark()),
                () -> assertEquals(createTime, vo.getCreateTime()),
                () -> assertEquals(updateTime, vo.getUpdateTime())
        );
    }

    @Test
    @DisplayName("排序 默认优先，启用优先，最近更新优先")
    void shouldSortByDefaultStatusAndUpdateTimeWhenListingConfigs() {
        when(dao.selectList(any())).thenReturn(Collections.emptyList());

        service.getOssConfigList();

        verify(dao).selectList(wrapperCaptor.capture());
        String sqlSegment = wrapperCaptor.getValue().getSqlSegment()
                .replaceAll("\\s+", " ").trim();
        assertEquals("ORDER BY is_default DESC,status DESC,update_time DESC", sqlSegment);
    }

    @Test
    @DisplayName("密钥 列表不携带 SecretKey")
    void shouldHideSecretKeyWhenListingConfigs() throws Exception {
        when(dao.selectList(any())).thenReturn(Collections.singletonList(
                config(1L, "aliyun-prod", DEFAULT, ENABLED)));

        List<SysOssConfigVO> result = service.getOssConfigList();

        SysOssConfigVO vo = result.get(0);
        assertFalse(Arrays.stream(SysOssConfigVO.class.getDeclaredFields())
                .anyMatch(field -> "secretKey".equals(field.getName())), "VO 不得声明 secretKey 字段");
        String json = new ObjectMapper().writeValueAsString(vo);
        assertFalse(json.contains("secretKey"), json);
        assertFalse(json.contains(RAW_SECRET), json);
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntity config(Long id, String configKey, int isDefault, int status) {
        SysOssConfigEntity config = new SysOssConfigEntity();
        config.setId(id);
        config.setConfigName("阿里云-生产");
        config.setConfigKey(configKey);
        config.setProvider("ALIYUN");
        config.setEndpoint("https://oss-cn-shenzhen.aliyuncs.com");
        config.setBucketName("ezshop");
        config.setAccessKey("LTAI5tBr31XcMkcY");
        config.setSecretKey(RAW_SECRET);
        config.setIsDefault(isDefault);
        config.setStatus(status);
        return config;
    }
}
