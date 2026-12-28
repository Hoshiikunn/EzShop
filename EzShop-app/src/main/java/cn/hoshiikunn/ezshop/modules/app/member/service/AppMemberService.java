package cn.hoshiikunn.ezshop.modules.app.member.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.app.member.entity.AppMemberEntity;
import cn.hoshiikunn.ezshop.modules.app.member.vo.AppLoginVO;

import javax.servlet.http.HttpServletRequest;

/**
 * 前台会员业务层
 *
 * @author Hoshiikunn 2026-12-28
 */
public interface AppMemberService extends BaseService<AppMemberEntity> {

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
