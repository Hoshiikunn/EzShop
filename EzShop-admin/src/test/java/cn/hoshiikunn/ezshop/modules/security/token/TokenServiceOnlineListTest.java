package cn.hoshiikunn.ezshop.modules.security.token;

import cn.hoshiikunn.ezshop.redis.RedisUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * 在线用户ID集合 测试
 *
 * @author Hoshiikunn 2026-12-26
 */
@DisplayName("在线用户ID集合")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
public class TokenServiceOnlineListTest {

    @Mock
    private RedisUtils redisUtils;

    private TokenServiceImpl tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenServiceImpl(new TokenProperties(), redisUtils);
    }

    @Test
    @DisplayName("扫描令牌键解析用户ID")
    void parsesUserIdsFromKeys() {
        when(redisUtils.scan("auth:admin:token:*"))
                .thenReturn(new HashSet<>(Arrays.asList("auth:admin:token:1", "auth:admin:token:2")));

        Set<Long> userIds = tokenService.listOnlineUserIds();

        assertEquals(new HashSet<>(Arrays.asList(1L, 2L)), userIds);
    }

    @Test
    @DisplayName("无令牌键返回空集合")
    void emptyKeysReturnEmptySet() {
        when(redisUtils.scan("auth:admin:token:*")).thenReturn(Collections.emptySet());

        assertEquals(0, tokenService.listOnlineUserIds().size());
    }
}
