package cn.hoshiikunn.ezshop.modules.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 菜单类型枚举类
 *
 * @author Hoshiikunn
 * @date 2026-11-16
 */
@Getter
@AllArgsConstructor
public enum MenuTypeEnum {

    /**
     * 目录
     */
    DIRECTORY("M"),

    /**
     * 菜单
     */
    MENU("C"),

    /**
     * 权限
     */
    PERMISSION("F");

    private final String value;
}
