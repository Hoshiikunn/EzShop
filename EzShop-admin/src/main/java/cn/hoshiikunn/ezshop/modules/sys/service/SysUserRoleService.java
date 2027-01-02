package cn.hoshiikunn.ezshop.modules.sys.service;


import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserRoleEntity;

import java.util.List;
import java.util.Set;

/**
 * 用户角色关系 业务接口
 *
 * @author Hoshiikunn 2026-11-12
 */
public interface SysUserRoleService extends BaseService<SysUserRoleEntity> {

    /**
     * 查询绑定该角色的用户数量
     *
     * @param id 角色ID
     * @return 绑定的用户数量
     */
    long countByRoleId(Long id);

    /**
     * 根据角色ID删除该角色与用户们的绑定
     *
     * @param id 角色ID
     */
    void deleteByRoleId(Long id);

    /**
     * 保存或更新用户角色关系
     *
     * @param userId  用户ID
     * @param roleIds 角色ID列表
     */
    void saveOrUpdate(Long userId, Set<Long> roleIds);

    /**
     * 根据用户ID删除该用户绑定的角色
     *
     * @param id 用户ID
     */
    void deleteByUserId(Long id);

    /**
     * 获取用户所属的角色列表
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    List<SysRoleEntitySys> getRolesByUserId(Long userId);

    /**
     * 获取用户绑定的启用角色名称
     *
     * @param userId 用户ID
     * @return 启用角色名称列表
     */
    List<String> getEnabledRoleNamesByUserId(Long userId);

    /**
     * 根据用户ID集合批量删除用户角色绑定
     *
     * @param userIds 用户ID集合
     */
    void deleteByUserIds(Set<Long> userIds);

    /**
     * 查询绑定指定角色的用户ID集合
     *
     * @param roleId 角色ID
     * @return 用户ID集合
     */
    Set<Long> getUserIdsByRoleId(Long roleId);
}
