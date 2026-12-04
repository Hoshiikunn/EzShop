package cn.hoshiikunn.ezshop.modules.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 默认标记枚举类
 */
@Getter
@AllArgsConstructor
public enum DefaultFlagEnum {

    /**
     * 默认
     */
    DEFAULT(1),

    /**
     * 不是默认
     */
    NOT_DEFAULT(0);

    private final Integer value;
}
