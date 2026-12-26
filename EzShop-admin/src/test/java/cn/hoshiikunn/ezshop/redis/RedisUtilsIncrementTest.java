package cn.hoshiikunn.ezshop.redis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RedisUtils 固定窗口自增 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("RedisUtils 固定窗口自增")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class RedisUtilsIncrementTest {

    private static final String KEY = "auth:admin:login:fail:1.2.3.4";

    private static final Duration WINDOW = Duration.ofMinutes(1);

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisUtils redisUtils;

    @BeforeEach
    void setUp() {
        redisUtils = new RedisUtils(redisTemplate, stringRedisTemplate);
    }

    @Test
    @DisplayName("首次自增设置过期时间")
    void firstIncrementSetsExpire() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(1L);

        assertEquals(1L, redisUtils.increment(KEY, WINDOW));
        verify(stringRedisTemplate).expire(KEY, WINDOW);
    }

    @Test
    @DisplayName("非首次自增不重置过期时间")
    void laterIncrementKeepsExpire() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(2L);

        assertEquals(2L, redisUtils.increment(KEY, WINDOW));
        verify(stringRedisTemplate, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Redis 返回 null 时计 0 放行且不设过期")
    void nullResultFailsOpen() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(null);

        assertEquals(0L, redisUtils.increment(KEY, WINDOW));
        verify(stringRedisTemplate, never()).expire(anyString(), any(Duration.class));
    }
}
