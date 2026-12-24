package cn.hoshiikunn.ezshop.oss.client;

import cn.hoshiikunn.ezshop.oss.OssCheckResult;
import cn.hoshiikunn.ezshop.oss.OssClientConfig;
import cn.hoshiikunn.ezshop.oss.OssProviderEnum;

import java.io.InputStream;
import java.time.Duration;

/**
 * OSS 存储客户端策略

 *
 * @author Hoshiikunn
 * @date 2026-12-10
 */
public interface OssStorageClient {

    /**
     * 本策略支持的运营商
     *
     * @return 运营商
     */
    OssProviderEnum provider();

    /**
     * 上传对象
     *
     * @param config      OSS 客户端配置
     * @param objectKey   对象键
     * @param in          文件输入流
     * @param size        文件大小
     * @param contentType 介质类型
     */
    void upload(OssClientConfig config, String objectKey, InputStream in, long size, String contentType);

    /**
     * 生成签名访问 URL
     *
     * @param config     OSS 客户端配置
     * @param objectKey  对象键
     * @param expiration 有效期
     * @return 签名访问 URL
     */
    String sign(OssClientConfig config, String objectKey, Duration expiration);

    /**
     * 删除对象
     *
     * @param config    OSS 客户端配置
     * @param objectKey 对象键
     */
    void delete(OssClientConfig config, String objectKey);

    /**
     * 连通性探测
     * <p>
     * 上传并删除一个零字节探针对象 一次探测同时验证凭证与桶的读写可用性
     *
     * @param config OSS 客户端配置
     * @return 探测结果 成功时无失败原因
     */
    OssCheckResult check(OssClientConfig config);
}
