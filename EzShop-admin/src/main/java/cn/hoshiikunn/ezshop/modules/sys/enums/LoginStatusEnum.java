package cn.hoshiikunn.ezshop.modules.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 登录状态枚举类
 *
 * @author Hoshiikunn
 * @date 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum LoginStatusEnum {

    /**
     * 失败
     */
    FAIL(0),
    /**
     * 成功
     */
    SUCCESS(1);

    private final Integer value;
}
