package cn.hoshiikunn.ezshop.modules.security.authz;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * 用户授权快照
 *
 * @author Hoshiikunn 2027-01-02
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthzSnapshot {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 是否超级管理员
     */
    private Boolean superAdmin;

    /**
     * 角色键集合
     */
    private Set<String> roleKeys;

    /**
     * 权限标识集合
     */
    private Set<String> perms;
}
