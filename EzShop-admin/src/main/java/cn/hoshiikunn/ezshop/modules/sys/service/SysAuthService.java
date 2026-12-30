package cn.hoshiikunn.ezshop.modules.sys.service;

import cn.hoshiikunn.ezshop.modules.sys.dto.profile.SysLoginDTO;
import cn.hoshiikunn.ezshop.modules.sys.vo.profile.LoginTokenVO;
import cn.hoshiikunn.ezshop.modules.sys.vo.menu.SysMenuTreeVO;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 认证业务接口
 *
 * @author Hoshiikunn 2026-10-22
 */
public interface SysAuthService {

    /**
     * 登录
     *
     * @param request Servlet 请求
     * @param dto     账号密码登录参数
     * @return 登录令牌
     */
    LoginTokenVO login(HttpServletRequest request, SysLoginDTO dto);

    /**
     * 登出
     */
    void logout();

    /**
     * 获取导航菜单
     *
     * @return 导航菜单树
     */
    List<SysMenuTreeVO> getNavMenus();
}
