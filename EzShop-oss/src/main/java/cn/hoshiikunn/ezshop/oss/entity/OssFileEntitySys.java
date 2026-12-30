package cn.hoshiikunn.ezshop.oss.entity;

import cn.hoshiikunn.ezshop.base.SysBaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * OSS文件记录 实体类
 *
 * @author Hoshiikunn 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_oss_file")
public class OssFileEntitySys extends SysBaseEntity {

    /**
     * 配置键
     */
    private String configKey;

    /**
     * 上传场景
     */
    private String scene;

    /**
     * 对象键
     */
    private String objectKey;

    /**
     * 介质类型
     */
    private String mediaType;

    /**
     * 扩展名
     */
    private String extension;

    /**
     * 文件大小
     */
    private Long size;

    /**
     * 状态 1-已使用 2-待清理
     */
    private Integer status;

    /**
     * 上传者类型 1-后台用户 2-前台会员
     */
    private Integer uploaderType;
}
