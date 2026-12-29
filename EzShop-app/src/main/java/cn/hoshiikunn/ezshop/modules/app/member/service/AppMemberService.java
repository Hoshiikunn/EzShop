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

    /**
     * 落库会员头像对象键并登记新文件、标记旧文件
     *
     * @param memberId  会员ID
     * @param objectKey 新头像对象键
     * @param size      文件大小
     * @return 未登记的历史旧头像对象键
     */
    String updateAvatarKey(Long memberId, String objectKey, long size);
}
