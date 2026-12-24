package cn.hoshiikunn.ezshop.modules.sys.task;

import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import com.xxl.job.core.context.XxlJobContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS待清理文件清理任务 测试
 *
 * @author Hoshiikunn
 * @date 2026-12-15
 */
@DisplayName("OSS待清理文件清理任务")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysOssFileCleanTaskTest {

    @Mock
    private SysOssFileService ossFileService;

    private SysOssFileCleanTask task;

    @BeforeEach
    void setUp() {
        task = new SysOssFileCleanTask(ossFileService);
        // XxlJobHelper 依赖线程上下文；日志文件名留空，appendLog 会直接跳过
        XxlJobContext.setXxlJobContext(new XxlJobContext(1L, "", null, 0, 1));
    }

    @AfterEach
    void tearDown() {
        XxlJobContext.setXxlJobContext(null);
    }

    @Test
    @DisplayName("调用清理 上报成功")
    void shouldCleanAndReportSuccess() {
        when(ossFileService.cleanPendingFiles()).thenReturn(3);

        task.clean();

        verify(ossFileService).cleanPendingFiles();
        assertEquals(XxlJobContext.HANDLE_CODE_SUCCESS,
                XxlJobContext.getXxlJobContext().getHandleCode());
    }

    @Test
    @DisplayName("清理出现异常 上报失败 不向外抛出")
    void shouldReportFailOnException() {
        when(ossFileService.cleanPendingFiles()).thenThrow(new IllegalStateException("数据库不可用"));

        assertDoesNotThrow(() -> task.clean());

        assertEquals(XxlJobContext.HANDLE_CODE_FAIL,
                XxlJobContext.getXxlJobContext().getHandleCode());
    }
}
