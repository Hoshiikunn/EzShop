package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * 日志批量删除 测试
 *
 * @author Hoshiikunn 2026-12-27
 */
@DisplayName("日志批量删除")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysLogBatchDeleteTest {

    private static final Set<Long> IDS = Collections.singleton(1L);

    @Mock
    private SysUserService userService;

    private SysLoginLogServiceImpl loginLogService;

    private SysOperLogServiceImpl operLogService;

    @BeforeEach
    void setUp() {
        loginLogService = spy(new SysLoginLogServiceImpl());
        operLogService = spy(new SysOperLogServiceImpl(userService));
    }

    @Test
    @DisplayName("登录日志空集合静默")
    void loginLogEmptySilent() {
        loginLogService.batchDeleteLoginLogs(Collections.emptySet());
        loginLogService.batchDeleteLoginLogs(null);

        verify(loginLogService, never()).removeByIds(anyCollection());
    }

    @Test
    @DisplayName("登录日志非空执行删除")
    void loginLogNonEmptyDeletes() {
        doReturn(true).when(loginLogService).removeByIds(anyCollection());

        loginLogService.batchDeleteLoginLogs(IDS);

        verify(loginLogService).removeByIds(IDS);
    }

    @Test
    @DisplayName("操作日志空集合静默")
    void operLogEmptySilent() {
        operLogService.batchDeleteOperLogs(Collections.emptySet());
        operLogService.batchDeleteOperLogs(null);

        verify(operLogService, never()).removeByIds(anyCollection());
    }

    @Test
    @DisplayName("操作日志非空执行删除")
    void operLogNonEmptyDeletes() {
        doReturn(true).when(operLogService).removeByIds(anyCollection());

        operLogService.batchDeleteOperLogs(IDS);

        verify(operLogService).removeByIds(IDS);
    }
}
