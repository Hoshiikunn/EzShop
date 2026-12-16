package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysOssFileDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOssFileEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.oss.OssConfigProvider;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hoshiikunn.ezshop.oss.client.OssStorageClientRegistry;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_FILE_NOT_FOUND;
import static cn.hoshiikunn.ezshop.modules.sys.enums.SysOssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.SysOssFileStatusEnum.USED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * OSS文件记录批量删除 测试
 */
@DisplayName("OSS文件记录批量删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssFileBatchDeleteTest {

    @Mock
    private SysUserService userService;

    @Mock
    private OssConfigProvider ossConfigProvider;

    @Mock
    private OssStorageClientRegistry storageClientRegistry;

    @Mock
    private OssUploadService ossUploadService;

    @Mock
    private SysOssFileDao dao;

    @Captor
    private ArgumentCaptor<Wrapper<SysOssFileEntity>> wrapperCaptor;

    private SysOssFileServiceImpl service;

    @BeforeEach
    void setUp() {
        // 构造真实实例后转 spy 便于对 listByIds 打桩
        service = spy(new SysOssFileServiceImpl(userService, ossConfigProvider, storageClientRegistry, ossUploadService));
        // baseMapper 由 MP 运行时注入，单测中手动塞 mock
        ReflectionTestUtils.setField(service, "baseMapper", dao);
        // lambdaQuery 会解析实体类，运行时依赖真实的 Mapper 代理，单测中直接指定
        ReflectionTestUtils.setField(service, "entityClass", SysOssFileEntity.class);
        // lambda wrapper 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                SysOssFileEntity.class);
    }

    @Test
    @DisplayName("null 集合 直接返回不查库")
    void shouldReturnWhenIdsNull() {
        service.batchDeleteFiles(null);

        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("空集合 直接返回不查库")
    void shouldReturnWhenIdsEmpty() {
        service.batchDeleteFiles(Collections.emptySet());

        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("部分文件不存在 整批拒绝")
    void shouldThrowWhenSomeFilesNotExist() {
        Set<Long> ids = ids(1L, 2L);
        doReturn(Collections.singletonList(file(1L, USED.getValue()))).when(service).listByIds(anyCollection());

        BusinessException e = assertThrows(BusinessException.class, () -> service.batchDeleteFiles(ids));

        assertEquals(OSS_FILE_NOT_FOUND.getCode(), e.getCode());
        assertEquals("部分文件不存在或已被清理，请刷新后重试", e.getMsg());
        verify(dao, never()).update(any(), any());
    }

    @Test
    @DisplayName("全部存在 按 id 标记待清理 仅 SET status 不写审计字段")
    void shouldMarkPendingCleanByIds() {
        Set<Long> ids = ids(1L, 2L);
        doReturn(Arrays.asList(file(1L, USED.getValue()), file(2L, USED.getValue())))
                .when(service).listByIds(anyCollection());

        service.batchDeleteFiles(ids);

        verify(dao).update(isNull(), wrapperCaptor.capture());
        LambdaUpdateWrapper<SysOssFileEntity> wrapper =
                (LambdaUpdateWrapper<SysOssFileEntity>) wrapperCaptor.getValue();
        assertNull(wrapper.getEntity(), "wrapper-only 更新不触发审计字段填充");
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("status"), sqlSet);
        assertFalse(sqlSet.contains("update_time"), sqlSet);
        assertFalse(sqlSet.contains("updater"), sqlSet);
        // WHERE 参数在 getSqlSegment 之后才登记 断言参数前先调用
        String sqlSegment = wrapper.getSqlSegment();
        assertTrue(sqlSegment.contains("id IN"), sqlSegment);
        assertTrue(sqlSegment.contains("status ="), sqlSegment);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(1L));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(2L));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(USED.getValue()));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(PENDING_CLEAN.getValue()));
    }

    @Test
    @DisplayName("更新未命中任何记录 仍正常返回")
    void shouldReturnWhenNothingUpdated() {
        Set<Long> ids = ids(1L);
        doReturn(Collections.singletonList(file(1L, PENDING_CLEAN.getValue())))
                .when(service).listByIds(anyCollection());
        when(dao.update(isNull(), any())).thenReturn(0);

        assertDoesNotThrow(() -> service.batchDeleteFiles(ids));

        verify(dao).update(isNull(), any());
    }

    /**
     * 构造文件ID集合
     */
    private static Set<Long> ids(Long... values) {
        return new HashSet<>(Arrays.asList(values));
    }

    /**
     * 构造一条文件记录
     */
    private SysOssFileEntity file(Long id, Integer status) {
        SysOssFileEntity file = new SysOssFileEntity();
        file.setId(id);
        file.setStatus(status);
        return file;
    }
}
