package cn.hoshiikunn.ezshop.modules.app.member.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会员状态枚举类
 *
 * @author Hoshiikunn 2026-12-28
 */
@Getter
@AllArgsConstructor
public enum MemberStatusEnum {

    /**
     * 禁用
     */
    DISABLE(0),

    /**
     * 启用
     */
    ENABLE(1);

    private final Integer value;
}
