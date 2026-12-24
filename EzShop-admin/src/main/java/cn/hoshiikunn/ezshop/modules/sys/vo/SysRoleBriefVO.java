package cn.hoshiikunn.ezshop.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色简要信息
 *
 * @author Hoshiikunn
 * @date 2026-11-14
 */
@Data
@Schema(description = "角色简要信息")
public class SysRoleBriefVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID")
    private Long id;

    @Schema(description = "角色名称")
    private String roleName;

}
