package cn.hoshiikunn.ezshop.oss;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * OSS 介质类型枚举类
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Getter
@AllArgsConstructor
public enum OssMediaTypeEnum {

    /**
     * 图片
     */
    IMAGE("图片"),

    /**
     * 音频
     */
    AUDIO("音频"),

    /**
     * 视频
     */
    VIDEO("视频");

    private final String desc;
}