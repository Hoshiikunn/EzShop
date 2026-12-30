package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.sys.dto.menu.SysMenuDTO;
import cn.hoshiikunn.ezshop.modules.sys.entity.SysMenuEntitySys;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuInfoVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuListVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuTreeVO;

import java.util.List;

/**
 * 菜单业务接口
 *
 * @author Hoshiikunn 2026-11-10
 */
public interface SysMenuService extends BaseService<SysMenuEntitySys> {

    /**
     * 获取全量菜单树
     *
     * @return 全量菜单树
     */
    List<SysMenuTreeVO> getMenuTree();

    /**
     * 获取菜单详情
     *
     * @param menuId 菜单ID
     * @return 菜单信息
     */
    SysMenuInfoVO getMenuInfo(Long menuId);

    /**
     * 获取菜单列表
     *
     * @return 菜单列表
     */
    List<SysMenuListVO> getMenuList();

    /**
     * 添加菜单
     *
     * @param dto 菜单参数
     */
    void addMenu(SysMenuDTO dto);

    /**
     * 修改菜单
     *
     * @param dto 菜单参数
     */
    void updateMenu(SysMenuDTO dto);

    /**
     * 删除菜单
     *
     * @param id 菜单ID
     */
    void deleteMenu(Long id);

    /**
     * 获取导航菜单
     *
     * @param userId     用户ID
     * @param superAdmin 是否超级管理员
     * @return 导航菜单树
     */
    List<SysMenuTreeVO> getNavMenus(Long userId, boolean superAdmin);
}
