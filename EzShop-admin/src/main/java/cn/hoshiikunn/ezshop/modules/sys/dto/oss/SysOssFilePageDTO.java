package cn.hoshiikunn.ezshop.modules.sys.dto.oss;

import cn.hoshiikunn.ezshop.base.BasePageDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Length;
import org.hibernate.validator.constraints.Range;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * OSS文件记录分页条件查询参数
 *
 * @author Hoshiikunn 2026-12-13
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "OSS文件记录分页条件查询参数")
public class SysOssFilePageDTO extends BasePageDTO {

    @Schema(description = "上传场景")
    @Length(max = 32, message = "上传场景长度不可超过 32 字符")
    private String scene;

    @Schema(description = "上传人类型 1-后台用户 2-前台会员")
    @Range(min = 1, max = 2, message = "上传人类型只能为 1(后台用户) 2(前台会员)")
    private Integer uploaderType;

    @Schema(description = "状态 1-已使用 2-待清理")
    @Range(min = 1, max = 2, message = "状态取值只能为 1(已使用) 2(待清理)")
    private Integer status;

    @Schema(description = "上传人ID")
    private Long creator;

    @Schema(description = "对象键")
    @Length(max = 255, message = "对象键长度不可超过 255 字符")
    private String objectKey;

    @Schema(description = "上传时间起")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTimeBegin;

    @Schema(description = "上传时间止")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTimeEnd;
}
