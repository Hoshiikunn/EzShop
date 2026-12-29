package cn.hoshiikunn.ezshop.modules.sys.entity;

import cn.hoshiikunn.ezshop.base.AppBaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 前台会员只读投影 实体类
 *
 * @author Hoshiikunn 2026-12-29
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("app_member")
public class AppMemberReadEntity extends AppBaseEntity {

    /**
     * 昵称
     */
    private String nickname;
}
