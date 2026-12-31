package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysCaptchaCheckDTO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cloud.tianai.captcha.application.ImageCaptchaApplication;
import cloud.tianai.captcha.common.response.ApiResponse;
import cloud.tianai.captcha.validator.common.model.dto.ImageCaptchaTrack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 拼图验证码校验 测试
 *
 * @author Hoshiikunn 2026-12-31
 */
@DisplayName("拼图验证码校验")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysCaptchaVerifyTest {

    private static final String IP = "1.2.3.4";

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
    @DisplayName("校验成功发放一次性登录令牌")
    void verifySuccessIssuesToken() {
        ImageCaptchaTrack track = new ImageCaptchaTrack();
        SysCaptchaCheckDTO dto = new SysCaptchaCheckDTO();
        dto.setId("captcha-id");
        dto.setData(track);
        when(captchaApplication.matching("captcha-id", track)).thenReturn(ApiResponse.ofSuccess());

        String token = captchaService.verify(dto, IP).getToken();

        assertNotNull(token);
        verify(redisUtils).setString(startsWith("auth:admin:captcha:login:"), eq(IP), eq(Duration.ofMinutes(2)));
    }

    @Test
    @DisplayName("校验失败不发放登录令牌")
    void verifyFailureRejects() {
        ImageCaptchaTrack track = new ImageCaptchaTrack();
        SysCaptchaCheckDTO dto = new SysCaptchaCheckDTO();
        dto.setId("captcha-id");
        dto.setData(track);
        when(captchaApplication.matching("captcha-id", track)).thenReturn(ApiResponse.ofError("校验失败"));

        BusinessException ex = assertThrows(BusinessException.class, () -> captchaService.verify(dto, IP));

        assertEquals(101006, ex.getCode());
        verifyNoInteractions(redisUtils);
    }
}
