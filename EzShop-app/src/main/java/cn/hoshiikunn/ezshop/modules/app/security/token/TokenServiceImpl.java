package cn.hoshiikunn.ezshop.modules.app.security.token;

import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.jwt.JWT;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

/**
 * 会员令牌业务实现类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final TokenProperties properties;
    private final RedisUtils redisUtils;

    /**
     * 令牌键前缀
     */
    private static final String TOKEN_KEY_PREFIX = "auth:app:token:";
    private static final String CLAIM_UID = "uid";
    private static final String CLAIM_JTI = "jti";

    @Override
    public AppLoginVO issueToken(Long memberId) {
        String jti = IdUtil.fastSimpleUUID();
        Duration ttl = properties.getExpire();
        Date expiresAt = new Date(System.currentTimeMillis() + ttl.toMillis());

        String token = JWT.create()
                .setPayload(CLAIM_UID, memberId)
                .setJWTId(jti)
                .setKey(secretBytes())
                .setExpiresAt(expiresAt)
                .sign();

        redisUtils.setString(TOKEN_KEY_PREFIX + memberId, jti, properties.getExpire());

        AppLoginVO vo = new AppLoginVO();
        vo.setToken(token);
        vo.setExpiresAt(expiresAt);
        return vo;
    }

    @Override
    public Long verifyToken(String token) {
        try {
            JWT jwt = JWT.of(token).setKey(secretBytes());
            if (!jwt.validate(0)) {
                log.debug("会员令牌验签或时间校验失败");
                return null;
            }

            Long memberId = readMemberId(jwt.getPayload(CLAIM_UID));
            String jti = readJti(jwt.getPayload(CLAIM_JTI));
            if (memberId == null || StrUtil.isBlank(jti)) {
                log.debug("会员令牌缺少有效身份声明");
                return null;
            }

            String activeJti = redisUtils.getString(TOKEN_KEY_PREFIX + memberId);
            if (activeJti == null || !activeJti.equals(jti)) {
                log.debug("会员令牌不在活跃白名单 | memberId={}", memberId);
                return null;
            }

            return memberId;
        } catch (Exception e) {
            log.debug("会员令牌校验失败 | reason={}", e.getMessage());
            return null;
        }
    }

    @Override
    public void removeToken(Long memberId) {
        redisUtils.deleteString(TOKEN_KEY_PREFIX + memberId);
    }

    private byte[] secretBytes() {
        return properties.getSecret().getBytes(StandardCharsets.UTF_8);
    }

    private String readJti(Object payload) {
        return payload instanceof String ? (String) payload : null;
    }

    private Long readMemberId(Object payload) {
        if (payload instanceof Number) {
            return ((Number) payload).longValue();
        }
        if (payload instanceof String) {
            try {
                return Long.parseLong((String) payload);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
