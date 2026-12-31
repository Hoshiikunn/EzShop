package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cloud.tianai.captcha.application.ImageCaptchaApplication;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 拼图验证码令牌消费 测试
 *
 * @author Hoshiikunn 2026-12-31
 */
@DisplayName("拼图验证码令牌消费")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class SysCaptchaConsumeTest {

    private static final String IP = "1.2.3.4";

    private static final String TOKEN = "captcha-token";

    private static final String KEY = "auth:admin:captcha:login:" + TOKEN;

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
    @DisplayName("缺少令牌拒绝登录")
    void missingTokenRejected() {
        BusinessException ex = assertThrows(BusinessException.class, () -> captchaService.consumeLoginToken(null, IP));

        assertEquals(101005, ex.getCode());
        verifyNoInteractions(redisUtils);
    }

    @Test
    @DisplayName("令牌IP不匹配拒绝登录并删除令牌")
    void mismatchedIpRejected() {
        when(redisUtils.getString(KEY)).thenReturn("5.6.7.8");

        BusinessException ex = assertThrows(BusinessException.class, () -> captchaService.consumeLoginToken(TOKEN, IP));

        assertEquals(101006, ex.getCode());
        verify(redisUtils).deleteString(KEY);
    }

    @Test
    @DisplayName("令牌匹配消费成功")
    void matchedTokenConsumed() {
        when(redisUtils.getString(KEY)).thenReturn(IP);

        assertDoesNotThrow(() -> captchaService.consumeLoginToken(TOKEN, IP));

        verify(redisUtils).deleteString(KEY);
    }
}
