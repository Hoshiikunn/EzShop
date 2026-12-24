package cn.hoshiikunn.ezshop.oss;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * OSS 上传结果
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
@Data
@AllArgsConstructor
public class OssUploadResult {

    /**
     * 对象键
     */
    private String objectKey;

    /**
     * 签名访问 URL
     */
    private String url;
}