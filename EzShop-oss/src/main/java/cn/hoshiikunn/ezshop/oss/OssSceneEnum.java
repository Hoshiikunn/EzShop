package cn.hoshiikunn.ezshop.oss;

import lombok.Getter;
import org.springframework.util.unit.DataSize;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * OSS 上传场景枚举类
 *
 * @author Hoshiikunn 2026-12-10
 */
@Getter
public enum OssSceneEnum {

    /**
     * 系统用户头像
     */
    ADMIN_AVATAR(OssMediaTypeEnum.IMAGE, "internal", "admin/user/avatar",
            DataSize.ofMegabytes(2), "系统用户头像", "jpg", "jpeg", "png"),
    /**
     * 前台会员头像
     */
    MEMBER_AVATAR(OssMediaTypeEnum.IMAGE, "internal", "app/member/avatar",
            DataSize.ofMegabytes(2), "会员头像", "jpg", "jpeg", "png");

    /**
     * 介质类型
     */
    private final OssMediaTypeEnum mediaType;

    /**
     * 配置键
     */
    private final String configKey;

    /**
     * 桶内目录
     */
    private final String path;

    /**
     * 精确大小限制
     */
    private final DataSize maxSize;

    /**
     * 场景描述
     * <p>
     * 用于错误提示，如 "头像大小不能超过 2MB"
     */
    private final String desc;

    /**
     * 精确扩展名白名单
     */
    private final List<String> allowedTypes;

    /**
     * 构造场景
     *
     * @param mediaType    介质类型
     * @param configKey    配置键
     * @param path         桶内目录
     * @param maxSize      精确大小限制
     * @param desc         场景描述
     * @param allowedTypes 扩展名白名单 (可变参数)
     */
    OssSceneEnum(OssMediaTypeEnum mediaType, String configKey, String path, DataSize maxSize,
                 String desc, String... allowedTypes) {
        this.mediaType = mediaType;
        this.configKey = configKey;
        this.path = path;
        this.maxSize = maxSize;
        this.desc = desc;
        this.allowedTypes = Collections.unmodifiableList(Arrays.asList(allowedTypes));
    }
}
