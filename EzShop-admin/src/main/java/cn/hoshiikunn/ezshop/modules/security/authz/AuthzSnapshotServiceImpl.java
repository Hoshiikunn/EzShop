package cn.hoshiikunn.ezshop.modules.security.authz;

import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum;
import cn.hoshiikunn.ezshop.modules.sys.enums.UserStatusEnum;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static cn.hoshiikunn.ezshop.modules.sys.enums.UserStatusEnum.ENABLE;

/**
 * 用户授权快照业务实现类
 *
 * @author Hoshiikunn 2027-01-02
 */
@Service
@RequiredArgsConstructor
public class AuthzSnapshotServiceImpl implements AuthzSnapshotService {

    private final SysUserService userService;
    private final AuthzCacheService authzCacheService;

    @Override
    public AuthzSnapshot getOrLoad(Long userId) {
        AuthzSnapshot snapshot = authzCacheService.get(userId);
        if (snapshot != null) {
            return snapshot;
        }

        snapshot = load(userId);
        if (snapshot != null) {
            authzCacheService.put(snapshot);
        }
        return snapshot;
    }

    /**
     * 加载用户授权快照
     *
     * @param userId 用户ID
     * @return 授权快照；用户不存在或已禁用时返回 {@code null}
     */
    private AuthzSnapshot load(Long userId) {
        SysUserEntitySys user = userService.getById(userId);
        if (user == null || !ENABLE.getValue().equals(user.getStatus())) {
            return null;
        }

        boolean superAdmin = IsSuperAdminEnum.IS_SUPER_ADMIN.getValue().equals(user.getIsSuperAdmin());
        Set<String> roleKeys = userService.getRoleKeysByUserId(userId);
        Set<String> perms = superAdmin
                ? Collections.singleton("*")
                : userService.getPermsByUserId(userId);

        return new AuthzSnapshot(userId, true, superAdmin, normalize(roleKeys), normalize(perms));
    }

    /**
     * 规范化授权集合
     * <p>
     * 避免缓存空值引用
     *
     * @param values 原始集合
     * @return 非空集合
     */
    private Set<String> normalize(Set<String> values) {
        return values == null ? new HashSet<>() : new HashSet<>(values);
    }
}
