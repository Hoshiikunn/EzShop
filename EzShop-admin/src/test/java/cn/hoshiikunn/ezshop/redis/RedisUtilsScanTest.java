package cn.hoshiikunn.ezshop.redis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.HashSet;
import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * RedisUtils 游标扫描 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("RedisUtils 游标扫描")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class RedisUtilsScanTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private Cursor<String> cursor;

    private RedisUtils redisUtils;

    @BeforeEach
    void setUp() {
        redisUtils = new RedisUtils(redisTemplate, stringRedisTemplate);
    }

    @Test
    @DisplayName("扫描收集全部匹配键")
    void scanCollectsKeys() {
        when(stringRedisTemplate.scan(any(ScanOptions.class))).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(true, true, false);
        when(cursor.next()).thenReturn("auth:admin:token:1", "auth:admin:token:2");

        Set<String> keys = redisUtils.scan("auth:admin:token:*");

        assertEquals(new HashSet<>(Arrays.asList("auth:admin:token:1", "auth:admin:token:2")), keys);
    }

    @Test
    @DisplayName("无匹配键返回空集合")
    void scanEmptyReturnsEmptySet() {
        when(stringRedisTemplate.scan(any(ScanOptions.class))).thenReturn(cursor);
        when(cursor.hasNext()).thenReturn(false);

        assertEquals(0, redisUtils.scan("auth:admin:token:*").size());
    }
}
