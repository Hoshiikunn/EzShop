package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssConfigEntity;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysOssConfigVO;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * OSS配置详情 测试
 */
@DisplayName("OSS配置详情")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigDetailTest {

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

    /**
     * Given 库中存在 1 条配置，可展示字段全部有值：
     *       id、配置名称、配置键、服务商、接入域名、地域、存储桶、对象键前缀、访问域名、
     *       AccessKey ID、是否默认、状态、备注、创建时间、更新时间
     * When  按 ID 调用 getOssConfigInfo() 查询详情
     * Then  返回该条配置，可展示字段逐项回显，AccessKey ID 原样返回，供修改表单回填
     */
    @Test
    @DisplayName("存在 可展示字段逐项回显，AccessKey ID 原样")
    void shouldReturnDisplayFieldsWhenConfigExists() {
        // given
        Date createTime = new Date();
        Date updateTime = new Date();
        SysOssConfigEntity config = config(1L, "aliyun-prod", DEFAULT, ENABLED);
        config.setRegion("cn-shenzhen");
        config.setPrefix("ezshop/prod/");
        config.setDomain("https://static.example.com");
        config.setRemark("生产环境");
        config.setCreateTime(createTime);
        config.setUpdateTime(updateTime);
        when(dao.selectById(1L)).thenReturn(config);

        // when
        SysOssConfigVO vo = service.getOssConfigInfo(1L);

        // then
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

    /**
     * Given 库中存在 1 条配置，SecretKey 有值
     * When  按 ID 调用 getOssConfigInfo() 查询详情
     * Then  返回的记录不包含 secretKey 字段，序列化后的响应中也不含 SecretKey 明文
     */
    @Test
    @DisplayName("密钥 详情不携带 SecretKey")
    void shouldHideSecretKeyWhenQueryingDetail() throws Exception {
        // given
        when(dao.selectById(1L)).thenReturn(config(1L, "aliyun-prod", DEFAULT, ENABLED));

        // when
        SysOssConfigVO vo = service.getOssConfigInfo(1L);

        // then
        assertFalse(Arrays.stream(SysOssConfigVO.class.getDeclaredFields())
                .anyMatch(field -> "secretKey".equals(field.getName())), "VO 不得声明 secretKey 字段");
        String json = new ObjectMapper().writeValueAsString(vo);
        assertFalse(json.contains("secretKey"), json);
        assertFalse(json.contains(RAW_SECRET), json);
    }

    /**
     * Given 按 ID 查询的配置在库中不存在
     * When  调用 getOssConfigInfo() 查询详情
     * Then  抛出『OSS配置不存在』业务异常
     */
    @Test
    @DisplayName("不存在 抛出 OSS配置不存在")
    void shouldThrowWhenConfigDoesNotExist() {
        // given
        when(dao.selectById(1L)).thenReturn(null);

        // when + then
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.getOssConfigInfo(1L));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals(OSS_CONFIG_NOT_EXIST.getMsg(), e.getMsg());
    }

    /**
     * Given 库中存在 1 条禁用状态的配置
     * When  按 ID 调用 getOssConfigInfo() 查询详情
     * Then  正常返回该条配置，详情查询不按状态过滤
     */
    @Test
    @DisplayName("状态 禁用配置也可查看")
    void shouldReturnDisabledConfigWhenQueryingDetail() {
        // given
        when(dao.selectById(1L)).thenReturn(config(1L, "aliyun-prod", NOT_DEFAULT, DISABLED));

        // when
        SysOssConfigVO vo = service.getOssConfigInfo(1L);

        // then
        assertEquals(DISABLED, vo.getStatus());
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
