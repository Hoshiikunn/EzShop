package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysUserDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserPageDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.user.SysUserStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRoleBriefVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserInitVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserPageVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.user.SysUserResetPasswordVO;
import cn.hoshiikunn.ezshop.oss.OssFileRecorder;
import cn.hoshiikunn.ezshop.oss.OssUploaderType;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.modules.sys.enums.DeleteFlagEnum.DELETED;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.NOT_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.modules.sys.enums.UserStatusEnum.DISABLE;
import static cn.hoshiikunn.ezshop.modules.sys.enums.UserStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.ADMIN_AVATAR;

/**
 * 系统用户业务实现类
 *
 * @author Hoshiikunn 2026-10-19
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl extends BaseServiceImpl<SysUserDao, SysUserEntitySys> implements SysUserService {

    private final TokenService tokenService;
    private final AuthzCacheService authzCacheService;
    private final SysUserRoleService userRoleService;
    private final OssUploadService ossUploadService;
    private final OssFileRecorder ossFileRecorder;

    /**
     * 重置密码长度
     */
    private static final int RESET_PASSWORD_LENGTH = 6;
    /**
     * 单次批量删除上限
     */
    private static final int MAX_BATCH_DELETE_SIZE = 100;

    @Override
    public SysUserEntitySys getUserEntityByUsername(String username) {
        return this.lambdaQuery()
                .eq(SysUserEntitySys::getUsername, username)
                .one();
    }

    @Override
    public void updateLastLoginInfo(String ip, Long userId) {
        this.lambdaUpdate()
                .eq(SysUserEntitySys::getId, userId)
                .set(SysUserEntitySys::getLastLoginIp, ip)
                .set(SysUserEntitySys::getLastLoginTime, new Date())
                .update();
    }

    @Override
    public Page<SysUserPageVO> pageUsers(SysUserPageDTO dto) {
        // 非超管无法查看超管账号
        SysUserEntitySys viewer = this.getById(SecurityUser.requireUserId());
        boolean viewerIsSuper = viewer != null
                && IS_SUPER_ADMIN.getValue().equals(viewer.getIsSuperAdmin());

        // 构建分页实体
        Page<SysUserEntitySys> page = new Page<>(dto.getCurrent(), dto.getSize());
        Page<SysUserEntitySys> result = this.page(page, this.lambdaQuery()
                .eq(dto.getId() != null, SysUserEntitySys::getId, dto.getId())
                .like(StrUtil.isNotBlank(dto.getUsername()), SysUserEntitySys::getUsername, dto.getUsername())
                .like(StrUtil.isNotBlank(dto.getRealName()), SysUserEntitySys::getRealName, dto.getRealName())
                .eq(StrUtil.isNotBlank(dto.getMobile()), SysUserEntitySys::getMobile, dto.getMobile())
                .eq(dto.getGender() != null, SysUserEntitySys::getGender, dto.getGender())
                .eq(dto.getStatus() != null, SysUserEntitySys::getStatus, dto.getStatus())
                .ne(!viewerIsSuper, SysUserEntitySys::getIsSuperAdmin, IS_SUPER_ADMIN.getValue())
                .ge(dto.getCreateTimeBegin() != null, SysUserEntitySys::getCreateTime, dto.getCreateTimeBegin())
                .le(dto.getCreateTimeEnd() != null, SysUserEntitySys::getCreateTime, dto.getCreateTimeEnd())
                .orderByDesc(SysUserEntitySys::getCreateTime)
                .getWrapper());

        return (Page<SysUserPageVO>) result.convert(user -> {
            SysUserPageVO vo = BeanUtil.toBean(user, SysUserPageVO.class);
            vo.setAvatarKey(signAvatar(user.getAvatarKey()));
            return vo;
        });
    }

    @Override
    public SysUserInfoVO getUserInfo(Long id) {
        SysUserEntitySys userEntity = this.getById(id);
        if (userEntity == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        // 非超管不可查看超管详情
        SysUserEntitySys viewer = this.getById(SecurityUser.requireUserId());
        boolean viewerIsSuper = viewer != null
                && IS_SUPER_ADMIN.getValue().equals(viewer.getIsSuperAdmin());
        if (!viewerIsSuper && IS_SUPER_ADMIN.getValue().equals(userEntity.getIsSuperAdmin())) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        SysUserInfoVO info = BeanUtil.toBean(userEntity, SysUserInfoVO.class);
        // 头像现签短期访问链接
        info.setAvatarKey(signAvatar(userEntity.getAvatarKey()));
        // 填充已绑定角色
        List<SysRoleEntitySys> roles = userRoleService.getRolesByUserId(id);
        info.setRoles(roles.stream()
                .map(role -> BeanUtil.toBean(role, SysRoleBriefVO.class))
                .collect(Collectors.toList()));

        return info;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUserInitVO addUser(SysUserDTO dto) {
        // 检查唯一性
        checkUnique(dto);
        // DTO转实体
        SysUserEntitySys userEntity = BeanUtil.toBean(dto, SysUserEntitySys.class);
        // 处理空串 统一为null
        userEntity.setMobile(StrUtil.blankToDefault(userEntity.getMobile(), null));
        userEntity.setEmail(StrUtil.blankToDefault(userEntity.getEmail(), null));
        // 填充字段与随机初始密码
        userEntity.setIsSuperAdmin(NOT_SUPER_ADMIN.getValue());
        userEntity.setStatus(ENABLE.getValue());
        String rawPassword = RandomUtil.randomString(6);
        userEntity.setPassword(BCrypt.hashpw(rawPassword));
        // 写库
        this.save(userEntity);
        // 保存角色
        userRoleService.saveOrUpdate(userEntity.getId(), dto.getRoleIds());

        // 响应初始用户信息
        SysUserInitVO vo = new SysUserInitVO();
        vo.setUsername(userEntity.getUsername());
        vo.setInitPassword(rawPassword);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(SysUserDTO dto) {
        // 检查被修改的用户是否存在
        SysUserEntitySys userEntity = this.getById(dto.getId());
        if (userEntity == null) {
            throw new BusinessException(USER_NOT_FOUND, "被修改的用户不存在");
        }

        // 非超管不可修改超管账号
        SysUserEntitySys operator = this.getById(SecurityUser.requireUserId());
        boolean operatorIsSuper = operator != null
                && IS_SUPER_ADMIN.getValue().equals(operator.getIsSuperAdmin());
        if (!operatorIsSuper && IS_SUPER_ADMIN.getValue().equals(userEntity.getIsSuperAdmin())) {
            throw new BusinessException(USER_SUPER_ADMIN_UPDATE_FORBIDDEN);
        }

        // 检查唯一性
        checkUnique(dto);

        // 组装修改内容
        SysUserEntitySys updateEntity = new SysUserEntitySys();
        updateEntity.setId(userEntity.getId());
        updateEntity.setVersion(userEntity.getVersion());
        updateEntity.setUsername(dto.getUsername());
        updateEntity.setRealName(dto.getRealName());
        updateEntity.setGender(dto.getGender());
        updateEntity.setMobile(StrUtil.blankToDefault(dto.getMobile(), null));
        updateEntity.setEmail(StrUtil.blankToDefault(dto.getEmail(), null));

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "被修改的用户不存在");
        }
        // 保存角色
        userRoleService.saveOrUpdate(userEntity.getId(), dto.getRoleIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteUsers(Set<Long> ids) {
        Long operatorId = SecurityUser.requireUserId();

        // 入参校验
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(USER_IDS_REQUIRED);
        }
        if (ids.size() > MAX_BATCH_DELETE_SIZE) {
            throw new BusinessException(USER_IDS_SIZE_EXCEEDED);
        }
        // 数量比对
        List<SysUserEntitySys> userEntityList = this.listByIds(ids);
        if (userEntityList.size() != ids.size()) {
            throw new BusinessException(USER_NOT_FOUND, "部分用户不存在或已被删除，请刷新后重试");
        }
        // 不能删除当前登录账号
        if (ids.contains(operatorId)) {
            throw new BusinessException(USER_SELF_DELETE_FORBIDDEN);
        }
        // 超管批次整体拒绝
        boolean containsSuper = userEntityList.stream()
                .anyMatch(user -> IS_SUPER_ADMIN.getValue().equals(user.getIsSuperAdmin()));
        if (containsSuper) {
            throw new BusinessException(USER_SUPER_ADMIN_DELETE_FORBIDDEN);
        }

        // 墓碑重命名，逻辑删，记录删除时间
        Date deleteTime = new Date();
        List<SysUserEntitySys> tombstones = userEntityList.stream()
                .map(user -> {
                    SysUserEntitySys item = new SysUserEntitySys();
                    item.setId(user.getId());
                    item.setUsername(buildTombstone(user.getUsername(), user.getId()));
                    item.setMobile(buildTombstone(user.getMobile(), user.getId()));
                    item.setEmail(buildTombstone(user.getEmail(), user.getId()));
                    item.setIsDeleted(DELETED.getValue());
                    item.setDeleteTime(deleteTime);
                    return item;
                })
                .collect(Collectors.toList());

        int updated = baseMapper.updateBatchTombstones(tombstones, operatorId);
        if (updated != tombstones.size()) {
            throw new BusinessException(USER_NOT_FOUND, "部分用户不存在或已被删除，请刷新后重试");
        }

        // 被删除用户的头像标记为待清理 由定时任务删除
        ossFileRecorder.markPendingClean(userEntityList.stream()
                .map(SysUserEntitySys::getAvatarKey)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toSet()));

        // 解除用户角色绑定关系
        userRoleService.deleteByUserIds(ids);
        // 立即失效被删用户的已签发令牌
        userEntityList.forEach(user -> tokenService.removeToken(user.getId()));
        // 失效授权快照
        authzCacheService.evict(ids);
    }

    @Override
    public void changeUserStatus(SysUserStatusDTO dto) {
        // 存在性检查
        SysUserEntitySys userEntity = this.getById(dto.getId());
        if (userEntity == null) {
            throw new BusinessException(USER_NOT_FOUND, "被变更的用户不存在");
        }

        // 已是目标状态就直接返回
        if (userEntity.getStatus().equals(dto.getStatus())) {
            return;
        }

        // 超管不可禁用
        boolean disabling = DISABLE.getValue().equals(dto.getStatus());
        if (disabling && IS_SUPER_ADMIN.getValue().equals(userEntity.getIsSuperAdmin())) {
            throw new BusinessException(USER_SUPER_ADMIN_DISABLE_FORBIDDEN);
        }

        // 不能禁用自己
        if (disabling && userEntity.getId().equals(SecurityUser.requireUserId())) {
            throw new BusinessException(USER_SELF_DISABLE_FORBIDDEN);
        }

        SysUserEntitySys updateEntity = new SysUserEntitySys();
        updateEntity.setId(userEntity.getId());
        updateEntity.setStatus(dto.getStatus());
        updateEntity.setVersion(userEntity.getVersion());

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "被修改的用户不存在");
        }

        // 失效授权快照
        authzCacheService.evict(dto.getId());
        // 只有禁用才踢令牌
        if (disabling) {
            tokenService.removeToken(dto.getId());
        }
    }

    @Override
    public Set<String> getRoleKeysByUserId(Long userId) {
        return baseMapper.selectRoleKeysByUserId(userId);
    }

    @Override
    public Set<String> getPermsByUserId(Long userId) {
        return baseMapper.selectPermsByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUserResetPasswordVO resetPassword(Long id) {
        Long operatorId = SecurityUser.requireUserId();

        // 不允许管理员通过重置密码接口绕过原密码校验修改自己
        if (id.equals(operatorId)) {
            throw new BusinessException(USER_SELF_RESET_PASSWORD_FORBIDDEN);
        }
        // 目标用户必须存在且未被逻辑删除
        SysUserEntitySys targetUser = this.getById(id);
        if (targetUser == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }
        // 超级管理员不可被重置
        if (IS_SUPER_ADMIN.getValue().equals(targetUser.getIsSuperAdmin())) {
            throw new BusinessException(USER_SUPER_ADMIN_RESET_PASSWORD_FORBIDDEN);
        }

        // 生成随机密码
        String rawPassword = RandomUtil.randomString(RESET_PASSWORD_LENGTH);
        // 构造更新的字段，触发乐观锁和审计字段填充
        SysUserEntitySys updateEntity = new SysUserEntitySys();
        updateEntity.setId(targetUser.getId());
        updateEntity.setPassword(BCrypt.hashpw(rawPassword));
        updateEntity.setVersion(targetUser.getVersion());
        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "密码重置失败，请刷新后重试");
        }

        // 重置成功后目标用户旧 Token 立即失效
        tokenService.removeToken(targetUser.getId());
        // 失效授权快照
        authzCacheService.evict(targetUser.getId());

        SysUserResetPasswordVO vo = new SysUserResetPasswordVO();
        vo.setUsername(targetUser.getUsername());
        vo.setResetPassword(rawPassword);
        return vo;
    }

    @Override
    public Map<Long, String> getUsernameMapByIds(Collection<Long> userIds) {
        // 空集合直接返回
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return this.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUserEntitySys::getId, SysUserEntitySys::getUsername));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String updateAvatarKey(Long userId, String objectKey, long size) {
        // 检查用户是否存在
        SysUserEntitySys user = this.getById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        SysUserEntitySys updateEntity = new SysUserEntitySys();
        updateEntity.setId(userId);
        updateEntity.setAvatarKey(objectKey);
        updateEntity.setVersion(user.getVersion());
        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "头像更换失败，请刷新后重试");
        }

        // 登记新头像
        ossFileRecorder.registerUsed(ADMIN_AVATAR, objectKey, size, OssUploaderType.ADMIN);

        // 旧头像标记待清理 未登记的历史头像交调用方事务外直删
        String oldObjectKey = user.getAvatarKey();
        if (StrUtil.isNotBlank(oldObjectKey) && !StrUtil.equals(oldObjectKey, objectKey)) {
            if (!ossFileRecorder.markPendingClean(oldObjectKey)) {
                return oldObjectKey;
            }
        }

        return null;
    }

    /**
     * 检查唯一性
     * <p>
     * username、mobile、email 唯一字段
     *
     * @param dto 用户参数
     * @throws BusinessException 任一唯一字段冲突时抛出
     */
    private void checkUnique(SysUserDTO dto) {
        boolean isUpdate = dto.getId() != null;

        boolean usernameExists = this.lambdaQuery()
                .eq(SysUserEntitySys::getUsername, dto.getUsername())
                .ne(isUpdate, SysUserEntitySys::getId, dto.getId())
                .exists();
        if (usernameExists) {
            throw new BusinessException(USER_USERNAME_EXISTS);
        }

        // mobile、email 是可选字段，传了才查重
        if (StrUtil.isNotBlank(dto.getMobile())) {
            boolean mobileExists = this.lambdaQuery()
                    .eq(SysUserEntitySys::getMobile, dto.getMobile())
                    .ne(isUpdate, SysUserEntitySys::getId, dto.getId())
                    .exists();
            if (mobileExists) {
                throw new BusinessException(USER_MOBILE_EXISTS);
            }
        }

        if (StrUtil.isNotBlank(dto.getEmail())) {
            boolean emailExists = this.lambdaQuery()
                    .eq(SysUserEntitySys::getEmail, dto.getEmail())
                    .ne(isUpdate, SysUserEntitySys::getId, dto.getId())
                    .exists();
            if (emailExists) {
                throw new BusinessException(USER_EMAIL_EXISTS);
            }
        }
    }

    /**
     * 构建墓碑值 {原值}-del-{id}
     * <p>
     * 可空字段未占用时返回 null，无需墓碑
     */
    private String buildTombstone(String value, Long id) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        return value + "-del-" + id;
    }

    /**
     * 头像对象键现签短期访问链接，空键或失败降级为 null
     *
     * @param avatarKey 头像对象键
     * @return 签名 URL；无头像或签名失败返回 null
     */
    private String signAvatar(String avatarKey) {
        if (StrUtil.isBlank(avatarKey)) {
            return null;
        }
        try {
            return ossUploadService.sign(ADMIN_AVATAR, avatarKey);
        } catch (Exception e) {
            log.warn("头像签名失败 已降级 objectKey={}", avatarKey, e);
            return null;
        }
    }
}
