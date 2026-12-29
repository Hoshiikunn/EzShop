package cn.hoshiikunn.ezshop.oss;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * OSS文件上传者类型 枚举类
 *
 * @author Hoshiikunn 2026-12-29
 */
@Getter
@AllArgsConstructor
public enum OssUploaderType {

    /**
     * 后台用户
     */
    ADMIN(1),

    /**
     * 前台会员
     */
    MEMBER(2);

    private final Integer value;
}
