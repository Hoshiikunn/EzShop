package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.application.vo.ImageCaptchaVO;
import cloud.tianai.captcha.common.constant.CaptchaTypeConstant;
import cloud.tianai.captcha.common.response.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 拼图验证码生成 测试
 *
 * @author Hoshiikunn 2026-12-31
 */
@DisplayName("拼图验证码生成")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysCaptchaGenerateTest {

    @Mock
    private ImageCaptchaApplication captchaApplication;

    @Mock
    private RedisUtils redisUtils;

    private SysCaptchaServiceImpl captchaService;

    @BeforeEach
    void setUp() {
        captchaService = new SysCaptchaServiceImpl(captchaApplication, redisUtils);
    }

    @Test
    @DisplayName("生成成功返回滑块验证码")
    void generateReturnsCaptcha() {
        ImageCaptchaVO captcha = new ImageCaptchaVO();
        when(captchaApplication.generateCaptcha(CaptchaTypeConstant.SLIDER)).thenReturn(ApiResponse.ofSuccess(captcha));

        assertEquals(captcha, captchaService.generate());
    }

    @Test
    @DisplayName("生成失败抛出验证码生成失败")
    void generateFailureThrows() {
        when(captchaApplication.generateCaptcha(CaptchaTypeConstant.SLIDER)).thenReturn(ApiResponse.ofError("生成失败"));

        BusinessException ex = assertThrows(BusinessException.class, () -> captchaService.generate());

        assertEquals(101007, ex.getCode());
        verifyNoInteractions(redisUtils);
    }
}
