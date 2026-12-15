package cn.hoshiikunn.ezshop.modules.sys.task;

import cn.hoshiikunn.ezshop.modules.sys.service.SysOssFileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS待清理文件清理任务 测试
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
    }

    @Test
    @DisplayName("调用清理")
    void shouldCleanPendingFiles() {
        when(ossFileService.cleanPendingFiles()).thenReturn(3);

        task.clean();

        verify(ossFileService).cleanPendingFiles();
    }

    @Test
    @DisplayName("清理出现异常 不向外抛出")
    void shouldSwallowException() {
        when(ossFileService.cleanPendingFiles()).thenThrow(new IllegalStateException("数据库不可用"));

        assertDoesNotThrow(() -> task.clean());
    }
}
