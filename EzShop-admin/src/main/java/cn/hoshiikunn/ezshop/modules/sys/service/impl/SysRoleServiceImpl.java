package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRolePageDTO;
import cn.hoshiikunn.ezshop.modules.sys.dto.role.SysRoleStatusDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRoleInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRoleListVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.role.SysRolePageVO;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.enums.CommonStatusEnum.ENABLE;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;

/**
 * 角色业务实现类
 *
 * @author Hoshiikunn 2026-11-08
 */
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl extends BaseServiceImpl<SysRoleDao, SysRoleEntitySys> implements SysRoleService {

    private final SysRoleMenuService roleMenuService;
    private final SysUserRoleService userRoleService;
    private final AuthzCacheService authzCacheService;

    @Override
    public Page<SysRolePageVO> pageRole(SysRolePageDTO dto) {

        // 构建分页实体
        Page<SysRoleEntitySys> page = new Page<>(dto.getCurrent(), dto.getSize());

        // 分页查询并转换 VO
        Page<SysRoleEntitySys> result = this.page(page, this.lambdaQuery()
                .like(StrUtil.isNotBlank(dto.getRoleName()), SysRoleEntitySys::getRoleName, dto.getRoleName())
                .like(StrUtil.isNotBlank(dto.getRoleKey()), SysRoleEntitySys::getRoleKey, dto.getRoleKey())
                .eq(dto.getStatus() != null, SysRoleEntitySys::getStatus, dto.getStatus())
                .ge(dto.getCreateTimeBegin() != null, SysRoleEntitySys::getCreateTime, dto.getCreateTimeBegin())
                .le(dto.getCreateTimeEnd() != null, SysRoleEntitySys::getCreateTime, dto.getCreateTimeEnd())
                .orderByAsc(SysRoleEntitySys::getSort)
                .orderByDesc(SysRoleEntitySys::getCreateTime)
                .orderByDesc(SysRoleEntitySys::getId)
                .getWrapper());
        return (Page<SysRolePageVO>) result.convert(role -> BeanUtil.toBean(role, SysRolePageVO.class));
    }

    @Override
    public SysRoleInfoVO getRoleInfo(Long id) {
        SysRoleEntitySys roleEntity = this.getById(id);
        if (roleEntity == null) {
            throw new BusinessException(ROLE_NOT_FOUND);
        }

        // 实体转换VO后 获取权限列表并填充
        SysRoleInfoVO info = BeanUtil.toBean(roleEntity, SysRoleInfoVO.class);
        info.setMenuIds(roleMenuService.getMenuIdsByRoleId(id));

        return info;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addRole(SysRoleDTO dto) {
        // 检查权限字符唯一性
        if (this.lambdaQuery()
                .eq(SysRoleEntitySys::getRoleKey, dto.getRoleKey())
                .exists()) {
            throw new BusinessException(ROLE_KEY_EXISTS);
        }

        // 补充字段并写库
        SysRoleEntitySys addEntity = BeanUtil.toBean(dto, SysRoleEntitySys.class);
        addEntity.setId(null);
        addEntity.setStatus(ENABLE.getValue());
        try {
            this.save(addEntity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ROLE_KEY_EXISTS);
        }

        // 保存角色菜单关系
        roleMenuService.saveOrUpdate(addEntity.getId(), dto.getMenuIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(SysRoleDTO dto) {
        // 检查角色存在性
        SysRoleEntitySys roleEntity = this.getById(dto.getId());
        if (roleEntity == null) {
            throw new BusinessException(ROLE_NOT_FOUND, "被修改的角色不存在");
        }

        // 权限字符不可修改
        if (dto.getRoleKey() != null) {
            throw new BusinessException(ROLE_KEY_NOT_MODIFIABLE);
        }

        // 更新角色基础信息
        SysRoleEntitySys updateEntity = new SysRoleEntitySys();
        updateEntity.setId(roleEntity.getId());
        updateEntity.setRoleName(dto.getRoleName());
        updateEntity.setSort(dto.getSort());
        updateEntity.setRemark(StrUtil.blankToDefault(dto.getRemark(), null));

        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(ROLE_NOT_FOUND, "被修改的角色不存在");
        }

        // 全量替换角色菜单绑定
        roleMenuService.saveOrUpdate(roleEntity.getId(), dto.getMenuIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id, boolean force) {
        // 检查角色存在性
        SysRoleEntitySys roleEntity = this.getById(id);
        if (roleEntity == null) {
            throw new BusinessException(ROLE_NOT_FOUND, "被删除的角色不存在");
        }

        // 查询仍绑定该角色的用户数量
        long userCount = userRoleService.countByRoleId(id);
        // 有用户绑定且未强制删除时，拒绝删除
        if (userCount > 0 && !force) {
            throw new BusinessException(
                    ROLE_HAS_USERS,
                    "角色已绑定 " + userCount + " 个用户，请确认后强制删除"
            );
        }

        // 如果强制删除，先解除用户角色绑定
        if (userCount > 0) {
            userRoleService.deleteByRoleId(id);
        }
        // 清理角色菜单绑定
        roleMenuService.deleteByRoleId(id);
        // 删除角色本身
        this.removeById(id);
    }

    @Override
    public void changeRoleStatus(SysRoleStatusDTO dto) {
        // 存在性检查
        SysRoleEntitySys roleEntity = this.getById(dto.getId());
        if (roleEntity == null) {
            throw new BusinessException(ROLE_NOT_FOUND, "被变更的角色不存在");
        }

        // 已是目标状态就直接返回
        if (roleEntity.getStatus().equals(dto.getStatus())) {
            return;
        }

        // 更新角色状态
        this.lambdaUpdate()
                .eq(SysRoleEntitySys::getId, dto.getId())
                .set(SysRoleEntitySys::getStatus, dto.getStatus())
                .update();

        // 失效该角色用户的授权快照
        authzCacheService.evict(userRoleService.getUserIdsByRoleId(dto.getId()));
    }

    @Override
    public List<SysRoleListVO> getRoleList() {
        // 查询全量角色
        List<SysRoleEntitySys> roles = this.lambdaQuery()
                .orderByAsc(SysRoleEntitySys::getSort)
                .orderByAsc(SysRoleEntitySys::getId)
                .list();

        // 实体转换 VO
        return roles.stream()
                .map(role -> BeanUtil.toBean(role, SysRoleListVO.class))
                .collect(Collectors.toList());
    }
}
