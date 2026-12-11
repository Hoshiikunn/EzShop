package cn.hoshiikunn.ezshop.common.log;

import cn.hoshiikunn.ezshop.common.annotation.OperLog;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysOperLogEntity;
import cn.hoshiikunn.ezshop.modules.sys.enums.OperStatusEnum;
import cn.hoshiikunn.ezshop.modules.sys.service.SysOperLogService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.OSS_CONFIG_DISABLED;
import static cn.hoshiikunn.ezshop.modules.sys.enums.OperStatusEnum.FAIL;
import static cn.hoshiikunn.ezshop.modules.sys.enums.OperStatusEnum.SUCCESS;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 操作日志切面 测试
 */
@DisplayName("操作日志切面")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class OperLogAspectTest {

    @Mock
    private SysOperLogService operLogService;

    @Mock
    private SysUserService userService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    private OperLogAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new OperLogAspect(operLogService, userService);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/admin/profile/change/avatar");
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    /**
     * 构造操作日志注解 mock
     */
    private OperLog operLog() {
        OperLog operLog = mock(OperLog.class);
        when(operLog.module()).thenReturn("个人中心");
        when(operLog.operation()).thenReturn("更换头像");
        when(operLog.excludeParamNames()).thenReturn(new String[0]);
        return operLog;
    }

    @Test
    @DisplayName("成功 不记失败原因与根因")
    void shouldSaveSuccessWithoutErrorFields() throws Throwable {
        when(joinPoint.proceed()).thenReturn("ok");

        Object result = aspect.around(joinPoint, operLog());

        assertEquals("ok", result);
        ArgumentCaptor<SysOperLogEntity> captor = ArgumentCaptor.forClass(SysOperLogEntity.class);
        verify(operLogService).save(captor.capture());
        assertEquals(SUCCESS.getValue(), captor.getValue().getStatus());
        assertNull(captor.getValue().getErrorMsg());
        assertNull(captor.getValue().getRootCause());
    }

    @Test
    @DisplayName("业务异常带根因 双字段分别落库")
    void shouldSaveErrorMsgAndRootCauseWhenCauseAttached() throws Throwable {
        // 模拟转译点挂入根因
        BusinessException root = new BusinessException(OSS_CONFIG_DISABLED, "OSS配置已禁用");
        when(joinPoint.proceed())
                .thenThrow(new BusinessException(OSS_CONFIG_DISABLED, "更换头像失败，请联系管理员", root));

        assertThrows(BusinessException.class, () -> aspect.around(joinPoint, operLog()));

        ArgumentCaptor<SysOperLogEntity> captor = ArgumentCaptor.forClass(SysOperLogEntity.class);
        verify(operLogService).save(captor.capture());
        SysOperLogEntity entity = captor.getValue();
        assertEquals(FAIL.getValue(), entity.getStatus());
        assertEquals("更换头像失败，请联系管理员", entity.getErrorMsg());
        assertEquals("OSS配置已禁用", entity.getRootCause());
    }

    @Test
    @DisplayName("业务异常无根因 根因留空")
    void shouldLeaveRootCauseEmptyWithoutCause() throws Throwable {
        when(joinPoint.proceed()).thenThrow(new BusinessException(OSS_CONFIG_DISABLED, "OSS配置已禁用"));

        assertThrows(BusinessException.class, () -> aspect.around(joinPoint, operLog()));

        ArgumentCaptor<SysOperLogEntity> captor = ArgumentCaptor.forClass(SysOperLogEntity.class);
        verify(operLogService).save(captor.capture());
        assertEquals("OSS配置已禁用", captor.getValue().getErrorMsg());
        assertNull(captor.getValue().getRootCause());
    }

    @Test
    @DisplayName("非业务异常 记录类名与消息 根因留空")
    void shouldRecordClassNameForNonBusinessException() throws Throwable {
        when(joinPoint.proceed()).thenThrow(new RuntimeException("boom"));

        assertThrows(RuntimeException.class, () -> aspect.around(joinPoint, operLog()));

        ArgumentCaptor<SysOperLogEntity> captor = ArgumentCaptor.forClass(SysOperLogEntity.class);
        verify(operLogService).save(captor.capture());
        assertEquals("RuntimeException：boom", captor.getValue().getErrorMsg());
        assertNull(captor.getValue().getRootCause());
    }
}
