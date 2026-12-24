package cn.hoshiikunn.ezshop.oss;

import org.springframework.web.multipart.MultipartFile;

/**
 * OSS 上传业务接口
 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
public interface OssUploadService {

    /**
     * 按场景上传文件
     *
     * @param file  目标文件
     * @param scene 上传场景
     * @return 对象键与可即时预览的签名 URL
     */
    OssUploadResult upload(MultipartFile file, OssSceneEnum scene);

    /**
     * 按场景生成签名访问 URL
     *
     * @param scene     上传场景
     * @param objectKey 对象键
     * @return 签名访问 URL
     */
    String sign(OssSceneEnum scene, String objectKey);

    /**
     * 按配置键生成签名访问 URL
     *
     * @param configKey 配置键
     * @param objectKey 对象键
     * @return 签名访问 URL
     */
    String sign(String configKey, String objectKey);

    /**
     * 按场景删除对象
     *
     * @param scene     上传场景
     * @param objectKey 对象键
     */
    void delete(OssSceneEnum scene, String objectKey);
}