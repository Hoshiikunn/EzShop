package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.dto.menu.SysMenuDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.service.SysMenuService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import cn.hoshiikunn.ezshop.modules.sys.validator.MenuValidator;
import cn.hoshiikunn.ezshop.modules.sys.validator.MenuValidatorRegistry;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuListVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuTreeVO;
import cn.hoshiikunn.ezshop.redis.RedisUtils;
import cn.hoshiikunn.ezshop.tree.TreeUtils;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.*;
import static cn.hoshiikunn.ezshop.modules.sys.enums.MenuTypeEnum.*;

/**
 * 菜单业务实现类
 *
 * @author Hoshiikunn 2026-11-10
 */
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl extends BaseServiceImpl<SysMenuDao, SysMenuEntitySys> implements SysMenuService {

    private final MenuValidatorRegistry validatorRegistry;
    private final SysRoleMenuService roleMenuService;
    private final RedisUtils redisUtils;
    private final AuthzCacheService authzCacheService;

    /**
     * 菜单缓存键
     */
    private static final String MENU_CACHE_KEY = "sys:menu:all";

    @Override
    public List<SysMenuTreeVO> getMenuTree() {
        // 查全量菜单
        List<SysMenuEntitySys> menus = listAllMenus();

        // 组装全量菜单树
        return TreeUtils.buildTree(BeanUtil.copyToList(menus, SysMenuTreeVO.class));
    }

    @Override
    public SysMenuInfoVO getMenuInfo(Long menuId) {
        SysMenuEntitySys menuEntity = this.getById(menuId);
        if (menuEntity == null) {
            throw new BusinessException(MENU_NOT_FOUND);
        }

        return BeanUtil.toBean(menuEntity, SysMenuInfoVO.class);
    }

    @Override
    public List<SysMenuListVO> getMenuList() {
        // 查全量菜单
        List<SysMenuEntitySys> menus = listAllMenus();

        // 实体转换 VO
        return BeanUtil.copyToList(menus, SysMenuListVO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMenu(SysMenuDTO dto) {
        // 根菜单校验，根节点允许目录(M)与菜单(C)，权限(F)不可挂根
        if (dto.getPid() == 0L) {
            if (PERMISSION.getValue().equals(dto.getMenuType())) {
                throw new BusinessException(MENU_TYPE_MISMATCH);
            }
            // 字段约束校验
            validatorRegistry.getValidator(dto.getMenuType()).validateFields(dto);
        } else {
            // 子菜单，父菜单必须存在
            SysMenuEntitySys parent = this.getById(dto.getPid());
            if (parent == null) {
                throw new BusinessException(MENU_NOT_FOUND);
            }

            // 父子类型约束，目录下挂菜单、菜单下挂权限、权限不可挂载子节点
            validateParentChildRelation(parent.getMenuType(), dto.getMenuType());

            // 字段约束校验 + 新增场景校验
            MenuValidator validator = validatorRegistry.getValidator(dto.getMenuType());
            validator.validateFields(dto);
            validator.validateOnCreate(dto, parent);
        }

        // 同级名称唯一
        checkSameLevelMenuName(dto);

        // 填充字段并写库
        SysMenuEntitySys entity = BeanUtil.toBean(dto, SysMenuEntitySys.class);
        entity.setId(null);
        this.save(entity);

        // 删除全量菜单缓存
        redisUtils.delete(MENU_CACHE_KEY);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMenu(SysMenuDTO dto) {
        // 菜单存在性
        SysMenuEntitySys oldEntity = this.getById(dto.getId());
        if (oldEntity == null) {
            throw new BusinessException(MENU_NOT_FOUND, "被修改的菜单不存在");
        }

        // 菜单类型不可变更
        if (!oldEntity.getMenuType().equals(dto.getMenuType())) {
            throw new BusinessException(MENU_TYPE_NOT_MODIFIABLE);
        }

        // 更换父菜单，根节点允许目录(M)与菜单(C)，权限(F)不可挂根
        SysMenuEntitySys newParent = null;
        if (dto.getPid() == 0L) {
            if (PERMISSION.getValue().equals(dto.getMenuType())) {
                throw new BusinessException(MENU_TYPE_MISMATCH);
            }
        } else if (!oldEntity.getPid().equals(dto.getPid())) {
            newParent = this.getById(dto.getPid());
            if (newParent == null) {
                throw new BusinessException(MENU_NOT_FOUND, "父菜单不存在");
            }
            validateParentChildRelation(newParent.getMenuType(), dto.getMenuType());
        }

        // 类型字段约束 + 修改场景校验
        MenuValidator validator = validatorRegistry.getValidator(dto.getMenuType());
        validator.validateFields(dto);
        validator.validateOnUpdate(dto, oldEntity, newParent);

        // 防环，新父不能是自身或自身后代
        if (newParent != null && checkParentCycle(dto.getId(), dto.getPid())) {
            throw new BusinessException(MENU_PARENT_CYCLE);
        }

        // 同级名称唯一
        checkSameLevelMenuName(dto);

        // 归一化后 写库
        SysMenuEntitySys updateEntity = BeanUtil.toBean(dto, SysMenuEntitySys.class);
        boolean updated = this.updateById(updateEntity);
        if (!updated) {
            throw new BusinessException(MENU_NOT_FOUND, "被修改的菜单不存在");
        }

        // 删除全量菜单缓存
        redisUtils.delete(MENU_CACHE_KEY);

        // 仅权限标识变化会影响授权快照
        boolean permsChanged = !StrUtil.equals(
                StrUtil.blankToDefault(oldEntity.getPerms(), null),
                StrUtil.blankToDefault(dto.getPerms(), null)
        );
        if (permsChanged) {
            authzCacheService.evict(roleMenuService.getUserIdsByMenuId(dto.getId()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMenu(Long id) {
        // 菜单存在性
        SysMenuEntitySys entity = this.getById(id);
        if (entity == null) {
            throw new BusinessException(MENU_NOT_FOUND, "被删除的菜单不存在");
        }

        // 存在子菜单不允许删除
        boolean childExists = this.lambdaQuery()
                .eq(SysMenuEntitySys::getPid, id)
                .exists();
        if (childExists) {
            throw new BusinessException(MENU_HAS_CHILDREN);
        }

        // 删除菜单
        this.removeById(id);

        // 同步删除角色绑定以及删除全量菜单缓存
        roleMenuService.deleteByMenuId(id);
        redisUtils.delete(MENU_CACHE_KEY);
    }

    @Override
    public List<SysMenuTreeVO> getNavMenus(Long userId, boolean superAdmin) {
        // 查全量菜单并保留目录类和菜单类
        List<SysMenuEntitySys> navMenus = listAllMenus().stream()
                .filter(menu -> !PERMISSION.getValue().equals(menu.getMenuType()))
                .collect(Collectors.toList());

        // 超管返回全量导航
        if (superAdmin) {
            return TreeUtils.buildTree(
                    BeanUtil.copyToList(navMenus, SysMenuTreeVO.class),
                    Comparator.comparing(SysMenuTreeVO::getSort)
                            .thenComparing(SysMenuTreeVO::getId)
            );
        }

        // 查询当前用户启用角色绑定的菜单ID
        Set<Long> roleMenuIds = roleMenuService.getMenuIdsByUserId(userId);
        if (roleMenuIds.isEmpty()) {
            // 无绑定菜单直接返回空导航
            return Collections.emptyList();
        }

        // 按授权菜单过滤并转换VO
        List<SysMenuTreeVO> nodes = navMenus.stream()
                .filter(menu -> roleMenuIds.contains(menu.getId()))
                .map(menu -> BeanUtil.toBean(menu, SysMenuTreeVO.class))
                .collect(Collectors.toList());

        // 组装导航菜单树
        return TreeUtils.buildTree(
                nodes,
                Comparator.comparing(SysMenuTreeVO::getSort)
                        .thenComparing(SysMenuTreeVO::getId)
        );
    }

    /**
     * 防环，沿新父的祖先链上溯，命中自身即成环
     */
    private boolean checkParentCycle(Long menuId, Long newPid) {
        Long currentId = newPid;
        Set<Long> visited = new HashSet<>();
        while (currentId != null && currentId != 0L && visited.add(currentId)) {
            if (menuId.equals(currentId)) {
                return true;
            }
            SysMenuEntitySys ancestor = this.getById(currentId);
            currentId = ancestor == null ? null : ancestor.getPid();
        }
        return false;
    }

    /**
     * 校验父子类型约束
     *
     * @param parentType 父菜单类型
     * @param childType  子菜单类型
     */
    private void validateParentChildRelation(String parentType, String childType) {
        // 目录下只能挂菜单
        if (DIRECTORY.getValue().equals(parentType) && !MENU.getValue().equals(childType)) {
            throw new BusinessException(MENU_TYPE_MISMATCH);
        }
        // 菜单下只能挂权限
        if (MENU.getValue().equals(parentType) && !PERMISSION.getValue().equals(childType)) {
            throw new BusinessException(MENU_TYPE_MISMATCH);
        }
        // 权限不可挂载子节点
        if (PERMISSION.getValue().equals(parentType)) {
            throw new BusinessException(MENU_TYPE_MISMATCH);
        }
    }

    /**
     * 检查同级菜单名称是否重复
     *
     * @param dto 菜单参数
     */
    private void checkSameLevelMenuName(SysMenuDTO dto) {
        boolean nameExists = this.lambdaQuery()
                .eq(SysMenuEntitySys::getPid, dto.getPid())
                .eq(SysMenuEntitySys::getMenuName, dto.getMenuName())
                // 修改场景
                .ne(dto.getId() != null, SysMenuEntitySys::getId, dto.getId())
                .exists();
        if (nameExists) {
            throw new BusinessException(MENU_NAME_EXISTS);
        }
    }

    /**
     * 列出所有菜单
     *
     * @return 所有菜单
     */
    private List<SysMenuEntitySys> listAllMenus() {
        // 查缓存 命中则返回
        List<SysMenuEntitySys> cachedMenus = redisUtils.getList(MENU_CACHE_KEY, SysMenuEntitySys.class);
        if (cachedMenus != null) {
            return cachedMenus;
        }

        // 未命中 查数据库
        List<SysMenuEntitySys> menus = this.lambdaQuery()
                .orderByAsc(SysMenuEntitySys::getSort)
                .orderByAsc(SysMenuEntitySys::getId)
                .list();

        // 写入缓存并返回
        redisUtils.set(MENU_CACHE_KEY, menus, Duration.ofHours(1));
        return menus;
    }
}
