package cn.hoshiikunn.ezshop.modules.app.member.entity;

import cn.hoshiikunn.ezshop.base.AppBaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 前台会员实体类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_member")
public class AppMemberEntity extends AppBaseEntity {

    /**
     * 微信openid
     */
    private String openid;

    /**
     * 微信unionid
     */
    private String unionid;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像对象键
     */
    private String avatarKey;

    /**
     * 状态 0-禁用 1-启用
     */
    private Integer status;

    /**
     * 最后登录IP地址
     */
    private String lastLoginIp;

    /**
     * 最后登录时间
     */
    private Date lastLoginTime;
}
