package cn.hoshiikunn.ezshop.modules.app.service;

import cn.hoshiikunn.ezshop.base.BaseService;
import cn.hoshiikunn.ezshop.modules.app.entity.AppMemberEntity;

/**
 * 会员数据业务层
 *
 * @author Hoshiikunn 2026-12-30
 */
public interface AppMemberService extends BaseService<AppMemberEntity> {

    /**
     * 按 openid 查会员
     *
     * @param openid 微信 openid
     * @return 会员实体 不存在返回 null
     */
    AppMemberEntity getByOpenid(String openid);

    /**
     * 落库会员头像对象键并登记新文件、标记旧文件
     *
     * @param memberId  会员ID
     * @param objectKey 新头像对象键
     * @param size      文件大小
     * @return 未登记的历史旧头像对象键 交调用方事务外直删 无则 null
     */
    String updateAvatarKey(Long memberId, String objectKey, long size);
}
