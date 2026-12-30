package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserPageDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserInitVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserPageVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserResetPasswordVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * 系统用户业务接口
 *
 * @author Hoshiikunn 2026-10-19
 */
public interface SysUserService extends BaseService<SysUserEntitySys> {

    /**
     * 根据用户名获取用户实体
     *
     * @param username 用户名
     * @return 系统用户实体
     */
    SysUserEntitySys getUserEntityByUsername(String username);

    /**
     * 更新最后登录时间
     *
     * @param ip     登录IP
     * @param userId 用户ID
     */
    void updateLastLoginInfo(String ip, Long userId);

    /**
     * 用户分页查询
     *
     * @param dto 系统用户分页条件查询参数
     * @return 查询的分页对象
     */
    Page<SysUserPageVO> pageUsers(SysUserPageDTO dto);

    /**
     * 获取指定用户详情
     *
     * @param id 目标用户ID
     * @return 用户信息
     */
    SysUserInfoVO getUserInfo(Long id);

    /**
     * 添加用户
     *
     * @param dto 用户参数
     * @return 用户初始化值 (用户名与初始密码)
     */
    SysUserInitVO addUser(SysUserDTO dto);

    /**
     * 修改用户
     *
     * @param dto 用户参数
     */
    void updateUser(SysUserDTO dto);

    /**
     * 批量删除用户
     *
     * @param ids 用户ID列表
     */
    void batchDeleteUsers(Set<Long> ids);

    /**
     * 更改用户状态
     *
     * @param dto 用户状态参数
     */
    void changeUserStatus(SysUserStatusDTO dto);

    /**
     * 查询用户持有的角色键集合
     *
     * @param userId 用户ID
     * @return 角色键集合
     */
    Set<String> getRoleKeysByUserId(Long userId);

    /**
     * 查询用户持有的权限标识集合
     *
     * @param userId 用户ID
     * @return perms 集合
     */
    Set<String> getPermsByUserId(Long userId);

    /**
     * 管理员重置用户密码
     *
     * @param id 目标用户ID
     * @return 用户名与一次性重置密码
     */
    SysUserResetPasswordVO resetPassword(Long id);

    /**
     * 批量获取用户当前用户名
     *
     * @param userIds 用户ID集合
     * @return 用户ID与当前用户名映射
     */
    Map<Long, String> getUsernameMapByIds(Collection<Long> userIds);

    /**
     * 更换头像对象键
     *
     * @param userId    用户ID
     * @param objectKey 新头像对象键
     * @param size      文件大小
     * @return 未登记需直删的旧头像对象键 无则 null
     */
    String updateAvatarKey(Long userId, String objectKey, long size);
}
