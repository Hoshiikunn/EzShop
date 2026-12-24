package cn.hoshiikunn.ezshop.modules.sys.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * OSS配置状态参数
 *
 * @author Hoshiikunn
 * @date 2026-11-06
 */
@Data
@Schema(description = "OSS配置状态参数")
public class SysOssConfigStatusDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "配置ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "配置ID不能为空")
    private Long id;

    @Schema(description = "状态 0-禁用 1-启用", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "状态不能为空")
    @Range(min = 0, max = 1, message = "状态取值只能为 0(禁用) 1(启用)")
    private Integer status;
}
