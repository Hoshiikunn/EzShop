package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.service.AppMemberQueryService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.oss.SysOssFileCleanVO;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClient;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import cn.hoshiikunn.ezshop.oss.dao.OssFileDao;
import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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

import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.result.ResultCode.INTERNAL_SERVER_ERROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * OSS文件手动对账清理 测试
 *
 * @author Hoshiikunn 2026-12-15
 */
@DisplayName("OSS文件手动对账清理")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssFileCleanManualTest {

    /**
     * 配置键
     */
    private static final String CONFIG_KEY = "internal";

    @Mock
    private SysUserService userService;

    @Mock
    private OssConfigProvider ossConfigProvider;

    @Mock
    private OssStorageClientRegistry storageClientRegistry;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private OssStorageClient storageClient;

    @Mock
    private AppMemberQueryService appMemberQueryService;

    @Mock
    private OssFileDao dao;

    private SysOssFileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SysOssFileServiceImpl(userService, ossConfigProvider, storageClientRegistry, ossUploadService, appMemberQueryService);
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", OssFileEntitySys.class);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                OssFileEntitySys.class);
    }

    @Test
    @DisplayName("没有待清理文件 返回 0/0")
    void shouldReturnZeroWhenNothingPending() {
        when(dao.selectPage(any(), any())).thenReturn(page());
        when(dao.selectCount(any())).thenReturn(0L);

        SysOssFileCleanVO vo = service.cleanManually();

        assertEquals(0, vo.getCleanedCount());
        assertEquals(0, vo.getFailedCount());
        verifyNoInteractions(ossConfigProvider, storageClientRegistry);
    }

    @Test
    @DisplayName("全部清理成功 失败数为 0")
    void shouldReportAllCleaned() {
        when(dao.selectPage(any(), any()))
                .thenReturn(page(file(1L, "admin/avatar/a.jpg"), file(2L, "admin/avatar/b.jpg")), page());
        stubStorage();
        when(dao.selectCount(any())).thenReturn(0L);

        SysOssFileCleanVO vo = service.cleanManually();

        assertEquals(2, vo.getCleanedCount());
        assertEquals(0, vo.getFailedCount());
        verify(dao).deleteById(1L);
        verify(dao).deleteById(2L);
    }

    @Test
    @DisplayName("部分清理失败 成功与失败分别计数")
    void shouldReportPartialFailure() {
        // 第一批两个文件 其中一个失败 第二批只剩失败的那个
        when(dao.selectPage(any(), any()))
                .thenReturn(page(file(1L, "admin/avatar/a.jpg"), file(2L, "admin/avatar/b.jpg")),
                        page(file(2L, "admin/avatar/b.jpg")));
        stubStorage();
        // 同一方法的调用必须都有匹配的预设 这里覆盖全部调用 只让指定的文件删除失败
        doAnswer(invocation -> {
            String objectKey = invocation.getArgument(1);
            if ("admin/avatar/b.jpg".equals(objectKey)) {
                throw new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试");
            }
            return null;
        }).when(storageClient).delete(any(OssClientConfig.class), anyString());
        // 失败的记录保留在表里 清理后剩余 1 条
        when(dao.selectCount(any())).thenReturn(1L);

        SysOssFileCleanVO vo = service.cleanManually();

        assertEquals(1, vo.getCleanedCount());
        assertEquals(1, vo.getFailedCount());
        verify(dao).deleteById(1L);
        verify(dao, never()).deleteById(2L);
    }

    @Test
    @DisplayName("整批清理失败 止损并全部计入失败")
    void shouldStopAndReportWhenWholeBatchFails() {
        when(dao.selectPage(any(), any()))
                .thenReturn(page(file(1L, "admin/avatar/a.jpg"), file(2L, "admin/avatar/b.jpg")));
        stubStorage();
        doThrow(new BusinessException(INTERNAL_SERVER_ERROR, "文件删除失败，请稍后重试"))
                .when(storageClient).delete(any(OssClientConfig.class), anyString());
        when(dao.selectCount(any())).thenReturn(2L);

        SysOssFileCleanVO vo = service.cleanManually();

        assertEquals(0, vo.getCleanedCount());
        assertEquals(2, vo.getFailedCount());
        // 只查询了一次 避免对同一批记录反复重试
        verify(dao, times(1)).selectPage(any(), any());
        verify(dao, never()).deleteById(anyLong());
    }

    /**
     * 构造客户端配置 并准备好配置提供者与存储客户端
     */
    private void stubStorage() {
        OssClientConfig config = new OssClientConfig();
        config.setProvider(OssProviderEnum.ALIYUN.getValue());
        config.setBucketName("ezshop");
        when(ossConfigProvider.getConfig(CONFIG_KEY)).thenReturn(config);
        when(storageClientRegistry.get(OssProviderEnum.ALIYUN)).thenReturn(storageClient);
    }

    /**
     * 构造一条待清理的文件记录
     */
    private OssFileEntitySys file(Long id, String objectKey) {
        OssFileEntitySys file = new OssFileEntitySys();
        file.setId(id);
        file.setConfigKey(CONFIG_KEY);
        file.setObjectKey(objectKey);
        file.setStatus(PENDING_CLEAN.getValue());
        return file;
    }

    /**
     * 构造一页查询结果
     */
    @SafeVarargs
    private static Page<OssFileEntitySys> page(OssFileEntitySys... files) {
        Page<OssFileEntitySys> page = new Page<>(1, 500, false);
        page.setRecords(Arrays.asList(files));
        return page;
    }
}
