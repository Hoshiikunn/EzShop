package cn.hoshiikunn.ezshop.modules.security.authz;

import cn.hoshiikunn.ezshop.redis.RedisUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 授权缓存服务
 *
 * @author Hoshiikunn 2027-01-02
 */
@Component
@RequiredArgsConstructor
public class AuthzCacheService {

    /**
     * 授权缓存键前缀
     */
    private static final String CACHE_KEY_PREFIX = "auth:admin:authz:";

    private final RedisUtils redisUtils;
    private final AuthzCacheProperties properties;

    /**
     * 获取用户授权快照
     *
     * @param userId 用户ID
     * @return 授权快照；未命中或类型异常时返回 {@code null}
     */
    public AuthzSnapshot get(Long userId) {
        Object cached = redisUtils.get(cacheKey(userId));
        return cached instanceof AuthzSnapshot ? (AuthzSnapshot) cached : null;
    }

    /**
     * 写入用户授权快照
     *
     * @param snapshot 授权快照
     */
    public void put(AuthzSnapshot snapshot) {
        redisUtils.set(cacheKey(snapshot.getUserId()), snapshot, properties.getExpire());
    }

    /**
     * 失效单个用户授权快照
     *
     * @param userId 用户ID
     */
    public void evict(Long userId) {
        redisUtils.delete(cacheKey(userId));
    }

    /**
     * 批量失效用户授权快照
     *
     * @param userIds 用户ID集合
     */
    public void evict(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        Set<String> keys = userIds.stream()
                .map(this::cacheKey)
                .collect(Collectors.toCollection(HashSet::new));
        redisUtils.delete(keys);
    }

    /**
     * 失效全部授权快照
     */
    public void evictAll() {
        Set<String> keys = redisUtils.scan(CACHE_KEY_PREFIX + "*");
        if (!keys.isEmpty()) {
            redisUtils.delete(keys);
        }
    }

    /**
     * 构建授权缓存键
     *
     * @param userId 用户ID
     * @return 授权缓存键
     */
    private String cacheKey(Long userId) {
        return CACHE_KEY_PREFIX + userId;
    }
}
