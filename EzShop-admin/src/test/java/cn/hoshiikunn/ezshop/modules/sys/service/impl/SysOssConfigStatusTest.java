package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssConfigDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysOssConfigStatusDTO;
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
import org.springframework.test.util.ReflectionTestUtils;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_NOT_EXIST;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS配置状态 测试
 */
@DisplayName("OSS配置状态")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssConfigStatusTest {

    /**
     * 状态
     */
    private static final int DISABLED = 0;
    private static final int ENABLED = 1;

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
    @DisplayName("配置不存在 拒绝")
    void shouldThrowWhenConfigNotExist() {
        when(dao.selectById(1L)).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changeOssConfigStatus(statusDto(ENABLED)));

        assertEquals(OSS_CONFIG_NOT_EXIST.getCode(), e.getCode());
        assertEquals("被变更的OSS配置不存在", e.getMsg());
        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("已是目标状态 直接返回不写库")
    void shouldReturnDirectlyWhenStatusUnchanged() {
        when(dao.selectById(1L)).thenReturn(config(1L, ENABLED));

        service.changeOssConfigStatus(statusDto(ENABLED));

        verify(dao, never()).updateById(any(SysOssConfigEntity.class));
    }

    @Test
    @DisplayName("启用改禁用 仅更新 id 与状态")
    void shouldChangeStatusFromEnabledToDisabled() {
        when(dao.selectById(1L)).thenReturn(config(1L, ENABLED));

        service.changeOssConfigStatus(statusDto(DISABLED));

        verify(dao).updateById(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals(1L, entity.getId());
        assertEquals(DISABLED, entity.getStatus());
        assertNull(entity.getConfigName());
        assertNull(entity.getAccessKey());
        assertNull(entity.getSecretKey());
        assertNull(entity.getRegion());
    }

    @Test
    @DisplayName("禁用改启用 仅更新 id 与状态")
    void shouldChangeStatusFromDisabledToEnabled() {
        when(dao.selectById(1L)).thenReturn(config(1L, DISABLED));

        service.changeOssConfigStatus(statusDto(ENABLED));

        verify(dao).updateById(entityCaptor.capture());
        SysOssConfigEntity entity = entityCaptor.getValue();
        assertEquals(1L, entity.getId());
        assertEquals(ENABLED, entity.getStatus());
    }

    /**
     * 构造一条配置实体
     */
    private SysOssConfigEntity config(Long id, int status) {
        SysOssConfigEntity config = new SysOssConfigEntity();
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

    /**
     * 构造一条状态参数
     */
    private SysOssConfigStatusDTO statusDto(int status) {
        SysOssConfigStatusDTO dto = new SysOssConfigStatusDTO();
        dto.setId(1L);
        dto.setStatus(status);
        return dto;
    }
}
