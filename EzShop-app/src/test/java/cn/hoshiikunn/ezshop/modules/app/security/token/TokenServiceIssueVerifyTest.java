package cn.hoshiikunn.ezshop.modules.app.security.token;

import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hutool.jwt.JWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员令牌签发与校验 测试
 *
 * @author Hoshiikunn 2026-12-28
 */
@DisplayName("会员令牌签发与校验")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class TokenServiceIssueVerifyTest {

    private static final Long MEMBER_ID = 1L;

    private static final String TOKEN_KEY = "auth:app:token:1";

    @Mock
    private RedisUtils redisUtils;

    private TokenProperties properties;

    private TokenServiceImpl tokenService;

    @BeforeEach
    void setUp() {
        properties = new TokenProperties();
        properties.setSecret("unit-test-app-secret-0123456789abcdef");
        tokenService = new TokenServiceImpl(properties, redisUtils);
    }

    @Test
    @DisplayName("签发写入jti白名单并返回令牌")
    void issueWritesWhitelist() {
        AppLoginVO vo = tokenService.issueToken(MEMBER_ID);

        assertNotNull(vo.getToken());
        assertTrue(vo.getExpiresAt().after(new Date()));
        ArgumentCaptor<String> jtiCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisUtils).setString(eq(TOKEN_KEY), jtiCaptor.capture(), eq(Duration.ofHours(8)));
        assertNotNull(jtiCaptor.getValue());
    }

    @Test
    @DisplayName("白名单jti一致 校验通过")
    void verifyMatchesWhitelist() {
        AppLoginVO vo = tokenService.issueToken(MEMBER_ID);
        ArgumentCaptor<String> jtiCaptor = ArgumentCaptor.forClass(String.class);
        verify(redisUtils).setString(eq(TOKEN_KEY), jtiCaptor.capture(), eq(Duration.ofHours(8)));
        when(redisUtils.getString(TOKEN_KEY)).thenReturn(jtiCaptor.getValue());

        assertEquals(MEMBER_ID, tokenService.verifyToken(vo.getToken()));
    }

    @Test
    @DisplayName("jti被覆盖 校验失败")
    void verifyRejectsOverriddenJti() {
        AppLoginVO vo = tokenService.issueToken(MEMBER_ID);
        when(redisUtils.getString(TOKEN_KEY)).thenReturn("another-jti");

        assertNull(tokenService.verifyToken(vo.getToken()));
    }

    @Test
    @DisplayName("白名单不存在 校验失败")
    void verifyRejectsMissingWhitelist() {
        AppLoginVO vo = tokenService.issueToken(MEMBER_ID);
        when(redisUtils.getString(TOKEN_KEY)).thenReturn(null);

        assertNull(tokenService.verifyToken(vo.getToken()));
    }

    @Test
    @DisplayName("令牌被篡改 校验失败")
    void verifyRejectsTamperedToken() {
        assertNull(tokenService.verifyToken("tampered.token.value"));
    }

    @Test
    @DisplayName("令牌过期 校验失败")
    void verifyRejectsExpiredToken() {
        properties.setExpire(Duration.ofSeconds(-1));
        AppLoginVO vo = tokenService.issueToken(MEMBER_ID);

        assertNull(tokenService.verifyToken(vo.getToken()));
    }

    @Test
    @DisplayName("缺少uid声明 校验失败")
    void verifyRejectsMissingUid() {
        String token = JWT.create()
                .setJWTId("some-jti")
                .setKey(properties.getSecret().getBytes(StandardCharsets.UTF_8))
                .setExpiresAt(new Date(System.currentTimeMillis() + 3600_000L))
                .sign();

        assertNull(tokenService.verifyToken(token));
    }
}
