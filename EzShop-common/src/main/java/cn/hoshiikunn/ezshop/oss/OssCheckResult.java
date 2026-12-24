package cn.hoshiikunn.ezshop.oss;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * OSS 连通性探测结果
 *
 * @author Hoshiikunn
 * @date 2026-12-12
 */
@Data
@AllArgsConstructor
public class OssCheckResult {

    /**
     * 是否连通
     */
    private boolean success;

    /**
     * 失败原因
     * <p>
     * 成功时为 null
     */
    private String reason;
}
