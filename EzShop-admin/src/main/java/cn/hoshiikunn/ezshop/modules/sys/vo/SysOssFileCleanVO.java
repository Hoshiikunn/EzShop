package cn.hoshiikunn.ezshop.modules.sys.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * OSS文件手动对账清理结果
 *
 * @author Hoshiikunn
 * @date 2026-12-16
 */
@Data
@Schema(description = "OSS文件手动对账清理结果")
public class SysOssFileCleanVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "本次清理成功数")
    private Integer cleanedCount;

    @Schema(description = "清理失败待重试数")
    private Integer failedCount;
}
