package cn.hoshiikunn.ezshop.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 通用状态枚举类
 *
 * @author Hoshiikunn
 * @date 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum CommonStatusEnum {

    /**
     * 启用
     */
    ENABLE(1),
    /**
     * 禁用
     */
    DISABLE(0);

    private final Integer value;
}
