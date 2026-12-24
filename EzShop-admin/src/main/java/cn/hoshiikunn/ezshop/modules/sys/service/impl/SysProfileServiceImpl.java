package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.token.TokenService;
import cn.hoshiikunn.ezshop.modules.security.user.SecurityUser;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysProfilePasswordDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.SysProfileUsernameDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysUserEntity;
import cn.hoshiikunn.ezshop.modules.sys.oss.SysOssFileRecorder;
import cn.hoshiikunn.ezshop.modules.sys.service.SysProfileService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserService;
import cn.hoshiikunn.ezshop.modules.sys.vo.SysProfileVO;
import cn.hoshiikunn.ezshop.oss.OssUploadResult;
import cn.hoshiikunn.ezshop.oss.OssUploadService;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.modules.sys.enums.IsSuperAdminEnum.IS_SUPER_ADMIN;
import static cn.hoshiikunn.ezshop.oss.OssSceneEnum.AVATAR;

/**
 * 个人资料业务实现类
 *
 * @author Hoshiikunn
 * @date 2026-11-23
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysProfileServiceImpl implements SysProfileService {

    private final SysUserService userService;
    private final SysUserRoleService userRoleService;
    private final TokenService tokenService;
    private final OssUploadService ossUploadService;
    private final SysOssFileRecorder ossFileRecorder;

    @Override
    public SysProfileVO getProfile() {
        SysUserEntity user = userService.getById(SecurityUser.requireUserId());
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        SysProfileVO vo = BeanUtil.toBean(user, SysProfileVO.class);
        // 头像存 objectKey 组装 VO 时现签短期访问链接 失败降级为默认展示
        try {
            if (StrUtil.isNotBlank(user.getAvatarKey())) {
                vo.setAvatarKey(ossUploadService.sign(AVATAR, user.getAvatarKey()));
            }
        } catch (Exception e) {
            log.warn("头像签名失败 已降级返回 userId={} objectKey={}", user.getId(), user.getAvatarKey(), e);
            vo.setAvatarKey(null);
        }

        return vo;
    }

    @Override
    public List<String> getRoles() {
        Long userId = SecurityUser.requireUserId();

        return userRoleService.getEnabledRoleNamesByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(SysProfilePasswordDTO dto) {
        Long userId = SecurityUser.requireUserId();

        SysUserEntity user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        // 校验原密码
        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(USER_OLD_PASSWORD_ERROR);
        }

        // 新密码不能与旧密码相同
        if (StrUtil.equals(dto.getOldPassword(), dto.getNewPassword())) {
            throw new BusinessException(USER_PASSWORD_SAME);
        }

        SysUserEntity updateEntity = new SysUserEntity();
        updateEntity.setId(user.getId());
        updateEntity.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        updateEntity.setVersion(user.getVersion());

        boolean updated = userService.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "密码修改失败，请刷新后重试");
        }

        // 修改成功后删除当前活跃令牌，强制重新登录
        tokenService.removeToken(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeUsername(SysProfileUsernameDTO dto) {
        Long userId = SecurityUser.requireUserId();

        SysUserEntity user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        // 用户名未变化时直接返回
        if (StrUtil.equals(user.getUsername(), dto.getNewUsername())) {
            return;
        }

        // 新用户名查重，排除自己
        boolean exists = userService.lambdaQuery()
                .eq(SysUserEntity::getUsername, dto.getNewUsername())
                .ne(SysUserEntity::getId, userId)
                .exists();
        if (exists) {
            throw new BusinessException(USER_USERNAME_EXISTS);
        }

        // 只更新 username，并携带旧 version，触发乐观锁和审计字段填充
        SysUserEntity updateEntity = new SysUserEntity();
        updateEntity.setId(user.getId());
        updateEntity.setUsername(dto.getNewUsername());
        updateEntity.setVersion(user.getVersion());

        boolean updated = userService.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(USER_NOT_FOUND, "用户名修改失败，请刷新后重试");
        }
    }

    @Override
    public List<String> getPermissions() {
        // 取当前登录的用户实体
        Long userId = SecurityUser.requireUserId();
        SysUserEntity user = userService.getById(userId);
        if (user == null) {
            throw new BusinessException(USER_NOT_FOUND);
        }

        // 超级管理员返回全量权限标识
        if (IS_SUPER_ADMIN.getValue().equals(user.getIsSuperAdmin())) {
            return Collections.singletonList("*");
        }

        // 普通用户返回启用角色绑定的权限标识，去空并排序
        return userService.getPermsByUserId(userId).stream()
                .filter(StrUtil::isNotBlank)
                .sorted()
                .collect(Collectors.toList());
    }

    @Override
    public OssUploadResult changeAvatar(MultipartFile file) {
        // 上传新头像 配置禁用时按管理端语境转译
        OssUploadResult result;
        try {
            result = ossUploadService.upload(file, AVATAR);
        } catch (BusinessException e) {
            if (OSS_CONFIG_DISABLED.getCode().equals(e.getCode())) {
                throw new BusinessException(OSS_CONFIG_DISABLED, "更换头像失败，请联系管理员", e);
            }
            throw e;
        }

        // 落库新对象键 携带旧 version 触发乐观锁与审计字段
        Long userId = SecurityUser.requireUserId();
        SysUserEntity user = userService.getById(userId);
        if (user == null) {
            // 刚上传的文件没有被使用 回收
            deleteQuietly(result.getObjectKey());
            throw new BusinessException(USER_NOT_FOUND);
        }
        SysUserEntity updateEntity = new SysUserEntity();
        updateEntity.setId(user.getId());
        updateEntity.setAvatarKey(result.getObjectKey());
        updateEntity.setVersion(user.getVersion());
        boolean updated = userService.updateById(updateEntity);
        if (!updated) {
            // 刚上传的文件没有被使用 回收后返回
            deleteQuietly(result.getObjectKey());
            throw new BusinessException(USER_NOT_FOUND, "头像更换失败，请刷新后重试");
        }

        // 登记新头像
        ossFileRecorder.registerUsed(AVATAR, result.getObjectKey(), file.getSize());

        // 旧头像标记为待清理 由定时任务删除 没有登记记录的历史头像仍直接删除
        String oldObjectKey = user.getAvatarKey();
        if (StrUtil.isNotBlank(oldObjectKey) && !StrUtil.equals(oldObjectKey, result.getObjectKey())) {
            if (!ossFileRecorder.markPendingClean(oldObjectKey)) {
                deleteQuietly(oldObjectKey);
            }
        }

        return result;
    }

    /**
     * 尽力删除对象 失败仅记录
     */
    private void deleteQuietly(String objectKey) {
        try {
            ossUploadService.delete(AVATAR, objectKey);
        } catch (Exception e) {
            log.warn("OSS 对象删除失败 objectKey={}", objectKey, e);
        }
    }
}
