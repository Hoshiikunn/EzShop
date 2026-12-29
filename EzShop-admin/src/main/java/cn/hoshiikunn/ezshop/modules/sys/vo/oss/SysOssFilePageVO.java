package cn.hoshiikunn.ezshop.modules.sys.vo.oss;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * OSS文件分页信息
 *
 * @author Hoshiikunn 2026-12-13
 */
@Data
@Schema(description = "OSS文件分页信息")
public class SysOssFilePageVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "文件ID")
    private Long id;

    @Schema(description = "配置键")
    private String configKey;

    @Schema(description = "上传场景")
    private String scene;

    @Schema(description = "对象键")
    private String objectKey;

    @Schema(description = "介质类型")
    private String mediaType;

    @Schema(description = "扩展名")
    private String extension;

    @Schema(description = "文件大小")
    private Long size;

    @Schema(description = "状态 1-已使用 2-待清理")
    private Integer status;

    @Schema(description = "上传者类型 1-后台用户 2-前台会员")
    private Integer uploaderType;

    @Schema(description = "上传人")
    private String creatorName;

    @Schema(description = "上传时间")
    private Date createTime;
}
