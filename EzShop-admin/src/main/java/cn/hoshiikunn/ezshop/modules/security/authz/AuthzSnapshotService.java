package cn.hoshiikunn.ezshop.modules.security.authz;

/**
 * 用户授权快照业务层
 *
 * @author Hoshiikunn 2027-01-02
 */
public interface AuthzSnapshotService {

    /**
     * 获取用户授权快照
     *
     * @param userId 用户ID
     * @return 授权快照；用户不存在或已禁用时返回 {@code null}
     */
    AuthzSnapshot getOrLoad(Long userId);
}
