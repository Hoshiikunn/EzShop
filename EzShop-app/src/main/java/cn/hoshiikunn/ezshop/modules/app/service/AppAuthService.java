package cn.hoshiikunn.ezshop.modules.app.service;

import cn.hoshiikunn.ezshop.modules.app.vo.AppLoginVO;

import javax.servlet.http.HttpServletRequest;

/**
 * 认证业务层
 *
 * @author Hoshiikunn 2026-12-28
 */
public interface AppAuthService {

    /**
     * 微信登录
     * <p>
     * 不存在则注册
     *
     * @param code    wx.login 临时凭证
     * @param request HTTP 请求
     * @return 登录令牌信息
     */
    AppLoginVO login(String code, HttpServletRequest request);

    /**
     * 登出
     */
    void logout();
}
