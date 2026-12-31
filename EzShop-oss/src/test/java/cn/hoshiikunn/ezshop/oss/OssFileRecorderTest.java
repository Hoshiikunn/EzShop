package cn.hoshiikunn.ezshop.oss;

import cn.hoshiikunn.ezshop.oss.dao.OssFileDao;
import cn.hoshiikunn.ezshop.oss.entity.OssFileEntitySys;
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

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;

import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.PENDING_CLEAN;
import static cn.hoshiikunn.ezshop.oss.OssFileStatusEnum.USED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * OSS文件登记 测试
 *
 * @author Hoshiikunn 2026-12-15
 */
@DisplayName("OSS文件登记")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OssFileRecorderTest {

    /**
     * 对象键
     */
    private static final String OBJECT_KEY = "ezshop/admin/avatar/2026/12/15/0123456789abcdef.jpg";

    @Mock
    private OssFileDao ossFileDao;

    @Captor
    private ArgumentCaptor<Wrapper<OssFileEntitySys>> wrapperCaptor;

    private OssFileRecorder recorder;

    @BeforeEach
    void setUp() {
        recorder = new OssFileRecorder(ossFileDao);
        // lambdaQuery 依赖 MP 实体元数据，纯单测没有启动流程时需手动注册
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                OssFileEntitySys.class);
    }

    @Test
    @DisplayName("登记 状态为已使用 并写入场景与后台上传者类型")
    void shouldRegisterAsUsedWithSceneInfo() {
        recorder.registerUsed(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY, 2048L, OssUploaderType.ADMIN);

        ArgumentCaptor<OssFileEntitySys> entityCaptor = ArgumentCaptor.forClass(OssFileEntitySys.class);
        verify(ossFileDao).insert(entityCaptor.capture());
        OssFileEntitySys entity = entityCaptor.getValue();
        assertEquals(OssSceneEnum.ADMIN_AVATAR.getConfigKey(), entity.getConfigKey());
        assertEquals(OssSceneEnum.ADMIN_AVATAR.name(), entity.getScene());
        assertEquals(OBJECT_KEY, entity.getObjectKey());
        assertEquals(OssSceneEnum.ADMIN_AVATAR.getMediaType().name(), entity.getMediaType());
        // 扩展名取自对象键
        assertEquals("jpg", entity.getExtension());
        assertEquals(Long.valueOf(2048L), entity.getSize());
        assertEquals(USED.getValue(), entity.getStatus());
        assertEquals(OssUploaderType.ADMIN.getValue(), entity.getUploaderType());
    }

    @Test
    @DisplayName("登记 会员上传者类型为前台会员")
    void shouldRegisterWithMemberUploaderType() {
        recorder.registerUsed(OssSceneEnum.ADMIN_AVATAR, OBJECT_KEY, 2048L, OssUploaderType.MEMBER);

        ArgumentCaptor<OssFileEntitySys> entityCaptor = ArgumentCaptor.forClass(OssFileEntitySys.class);
        verify(ossFileDao).insert(entityCaptor.capture());
        assertEquals(OssUploaderType.MEMBER.getValue(), entityCaptor.getValue().getUploaderType());
    }

    @Test
    @DisplayName("单个标记 命中已使用的记录")
    void shouldMarkSingleRecordPendingClean() {
        when(ossFileDao.update(isNull(), any())).thenReturn(1);

        assertTrue(recorder.markPendingClean(OBJECT_KEY));

        verify(ossFileDao).update(isNull(), wrapperCaptor.capture());
        LambdaUpdateWrapper<OssFileEntitySys> wrapper =
                (LambdaUpdateWrapper<OssFileEntitySys>) wrapperCaptor.getValue();
        // 只更新状态列
        assertTrue(wrapper.getSqlSet().contains("status"), wrapper.getSqlSet());
        assertFalse(wrapper.getSqlSet().contains("update_time"), wrapper.getSqlSet());
        // 生成条件片段后 条件中的参数才会登记
        String where = wrapper.getSqlSegment();
        assertTrue(where.contains("object_key"), where);
        assertTrue(where.contains("status"), where);
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertTrue(params.containsValue(OBJECT_KEY));
        assertTrue(params.containsValue(USED.getValue()));
        assertTrue(params.containsValue(PENDING_CLEAN.getValue()));
    }

    @Test
    @DisplayName("单个标记 未命中记录")
    void shouldReturnFalseWhenNoRecordMatched() {
        when(ossFileDao.update(isNull(), any())).thenReturn(0);

        assertFalse(recorder.markPendingClean(OBJECT_KEY));
    }

    @Test
    @DisplayName("批量标记 空集合不执行更新")
    void shouldSkipBatchWhenNoObjectKeys() {
        recorder.markPendingClean(Collections.emptySet());

        verify(ossFileDao, never()).update(any(), any());
    }

    @Test
    @DisplayName("批量标记 按对象键集合把已使用的记录改为待清理")
    void shouldMarkBatchPendingClean() {
        recorder.markPendingClean(new HashSet<>(Arrays.asList("admin/avatar/a.jpg", "admin/avatar/b.jpg")));

        verify(ossFileDao).update(isNull(), wrapperCaptor.capture());
        LambdaUpdateWrapper<OssFileEntitySys> wrapper =
                (LambdaUpdateWrapper<OssFileEntitySys>) wrapperCaptor.getValue();
        // 生成条件片段后 条件中的参数才会登记
        assertTrue(wrapper.getSqlSegment().contains("object_key"), wrapper.getSqlSegment());
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertTrue(params.containsValue("admin/avatar/a.jpg"));
        assertTrue(params.containsValue("admin/avatar/b.jpg"));
        assertTrue(params.containsValue(USED.getValue()));
        assertTrue(params.containsValue(PENDING_CLEAN.getValue()));
    }
}
