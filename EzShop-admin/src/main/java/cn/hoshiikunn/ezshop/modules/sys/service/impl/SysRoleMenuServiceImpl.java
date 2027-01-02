package cn.hoshiikunn.ezshop.modules.sys.service.impl;

import cn.hoshiikunn.ezshop.base.BaseServiceImpl;
import cn.hoshiikunn.ezshop.exception.BusinessException;
import cn.hoshiikunn.ezshop.modules.security.authz.AuthzCacheService;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.dao.SysRoleMenuDao;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysRoleMenuEntity;
import cn.hoshiikunn.ezshop.modules.sys.service.SysUserRoleService;
import cn.hoshiikunn.ezshop.modules.sys.service.SysRoleMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.MENU_ID_REQUIRED;
import static cn.hoshiikunn.ezshop.common.result.AdminResultCode.MENU_NOT_FOUND;

/**
 * 角色菜单关系 业务实现类
 *
 * @author Hoshiikunn 2026-11-10
 */
@Service
@RequiredArgsConstructor
public class SysRoleMenuServiceImpl extends BaseServiceImpl<SysRoleMenuDao, SysRoleMenuEntity> implements SysRoleMenuService {

    private final SysMenuDao menuDao;
    private final SysUserRoleService userRoleService;
    private final AuthzCacheService authzCacheService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveOrUpdate(Long roleId, Set<Long> menuIds) {
        // 空集合表示清空该角色的全部菜单绑定
        if (menuIds == null || menuIds.isEmpty()) {
            deleteByRoleId(roleId);
            return;
        }

        // 防止 menuIds 中包含 null
        if (menuIds.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException(MENU_ID_REQUIRED, "菜单ID不能为空");
        }

        // 检查菜单是否可绑定
        List<SysMenuEntitySys> menus = menuDao.selectByIds(menuIds);
        if (menus.size() != menuIds.size()) {
            throw new BusinessException(MENU_NOT_FOUND, "菜单不存在或不可绑定");
        }

        // 保存角色菜单关系
        List<SysRoleMenuEntity> insertList = new ArrayList<>();
        for (Long menuId : menuIds) {
            SysRoleMenuEntity entity = new SysRoleMenuEntity();
            entity.setRoleId(roleId);
            entity.setMenuId(menuId);
            insertList.add(entity);
        }

        // 先删后插
        deleteByRoleId(roleId);
        this.saveBatch(insertList);
        authzCacheService.evict(userRoleService.getUserIdsByRoleId(roleId));
    }

    @Override
    public void deleteByRoleId(Long roleId) {
        Set<Long> userIds = userRoleService.getUserIdsByRoleId(roleId);
        this.lambdaUpdate()
                .eq(SysRoleMenuEntity::getRoleId, roleId)
                .remove();
        authzCacheService.evict(userIds);
    }

    @Override
    public Set<Long> getMenuIdsByRoleId(Long roleId) {
        if (roleId == null) {
            return Collections.emptySet();
        }

        return this.lambdaQuery()
                .eq(SysRoleMenuEntity::getRoleId, roleId)
                .list()
                .stream()
                .map(SysRoleMenuEntity::getMenuId)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<Long> getUserIdsByMenuId(Long menuId) {
        if (menuId == null) {
            return Collections.emptySet();
        }

        return this.lambdaQuery()
                .eq(SysRoleMenuEntity::getMenuId, menuId)
                .list()
                .stream()
                .map(SysRoleMenuEntity::getRoleId)
                .map(userRoleService::getUserIdsByRoleId)
                .flatMap(Set::stream)
                .collect(Collectors.toSet());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByMenuId(Long menuId) {
        Set<Long> roleIds = this.lambdaQuery()
                .eq(SysRoleMenuEntity::getMenuId, menuId)
                .list()
                .stream()
                .map(SysRoleMenuEntity::getRoleId)
                .collect(Collectors.toSet());

        this.lambdaUpdate()
                .eq(SysRoleMenuEntity::getMenuId, menuId)
                .remove();

        Set<Long> userIds = roleIds.stream()
                .map(userRoleService::getUserIdsByRoleId)
                .flatMap(Set::stream)
                .collect(Collectors.toSet());
        authzCacheService.evict(userIds);
    }

    @Override
    public Set<Long> getMenuIdsByUserId(Long userId) {
        return menuDao.selectMenuIdsByUserId(userId);
    }
}
