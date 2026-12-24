package cn.hoshiikunn.ezshop.modules.sys.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * OSS文件状态 枚举类
 *
 * @author Hoshiikunn
 * @date 2026-11-03
 */
@Getter
@AllArgsConstructor
public enum SysOssFileStatusEnum {

    /**
     * 已使用
     */
    USED(1),

    /**
     * 待清理
     */
    PENDING_CLEAN(2);

    private final Integer value;
}
